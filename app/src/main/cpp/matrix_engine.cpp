#include "matrix_engine.h"
#include "think_parser.h"

#include <algorithm>
#include <atomic>
#include <cerrno>
#include <chrono>
#include <cinttypes>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <dirent.h>
#include <dlfcn.h>
#include <fcntl.h>
#include <sys/resource.h>
#include <sys/stat.h>
#include <sys/statvfs.h>
#include <sys/syscall.h>
#include <sys/wait.h>
#include <unistd.h>
#include <vector>

#ifdef __ANDROID__
#include <android/log.h>
#define MLOGI(...) __android_log_print(ANDROID_LOG_INFO, "MatrixEngine", __VA_ARGS__)
#define MLOGE(...) __android_log_print(ANDROID_LOG_ERROR, "MatrixEngine", __VA_ARGS__)
#else
#define MLOGI(...) ((void)0)
#define MLOGE(...) ((void)0)
#endif

#ifdef MATRIX_WITH_LLAMA
#include "llama.h"
#include "ggml-backend.h"
#include "ggml-cpu.h"
#endif

namespace matrix {

#ifdef MATRIX_WITH_LLAMA
namespace {

std::string g_active_cpu_tag = "cpu_default";
std::atomic<uint64_t> g_repack_load_gen{0};
std::vector<std::string> g_active_mrpk_paths; // protegido por MatrixEngine::mutex_

bool isInterestingLlamaInfo(const char* text) {
    if (!text) return false;
    static const char* const kKeys[] = {
        "CPU_REPACK",
        "CPU_Mapped",
        "Vulkan",
        "repack",
        "lazy",
        "buffer size",
        "load_tensors",
        "KV buffer",
        "compute buffer",
        "offloaded",
    };
    for (const char* k : kKeys) {
        if (std::strstr(text, k) != nullptr) return true;
    }
    return false;
}

struct ProcUsage {
    int64_t utime_ms = 0;
    int64_t stime_ms = 0;
    int64_t majflt = 0;
    int64_t minflt = 0;
    bool ok = false;
};

ProcUsage readProcessUsage() {
    ProcUsage u;
    struct rusage ru{};
    if (::getrusage(RUSAGE_SELF, &ru) == 0) {
        u.utime_ms = static_cast<int64_t>(ru.ru_utime.tv_sec) * 1000LL +
                     static_cast<int64_t>(ru.ru_utime.tv_usec) / 1000LL;
        u.stime_ms = static_cast<int64_t>(ru.ru_stime.tv_sec) * 1000LL +
                     static_cast<int64_t>(ru.ru_stime.tv_usec) / 1000LL;
        u.majflt = static_cast<int64_t>(ru.ru_majflt);
        u.minflt = static_cast<int64_t>(ru.ru_minflt);
        u.ok = true;
    }
    return u;
}

struct ProcMemMb {
    int64_t total_mb = 0;
    int64_t avail_mb = 0;
};

ProcMemMb readProcMemMb() {
    ProcMemMb m;
    FILE* f = std::fopen("/proc/meminfo", "r");
    if (!f) return m;
    char line[128];
    while (std::fgets(line, sizeof(line), f)) {
        long long kb = 0;
        if (std::sscanf(line, "MemTotal: %lld kB", &kb) == 1) {
            m.total_mb = static_cast<int64_t>(kb / 1024LL);
        } else if (std::sscanf(line, "MemAvailable: %lld kB", &kb) == 1) {
            m.avail_mb = static_cast<int64_t>(kb / 1024LL);
        }
        if (m.total_mb > 0 && m.avail_mb > 0) break;
    }
    std::fclose(f);
    return m;
}

struct BatchParams {
    int32_t n_batch = 512;
    int32_t n_ubatch = 512;
};

// Evita que presets antiguos o valores conservadores (ubatch=64/128) multipliquen
// lecturas de pesos en prefill. Garantiza siempre n_ubatch <= n_batch <= n_ctx.
BatchParams effectiveBatchParams(const EngineConfig& cfg) {
    const ProcMemMb mem = readProcMemMb();
    const int32_t ctx_cap = std::max(64, cfg.n_ctx);
    const int32_t min_ubatch = (mem.total_mb >= 6000) ? 512 : 256;
    const int32_t ubatch_cap = std::min(512, ctx_cap);
    const int32_t ubatch = std::clamp(std::max(cfg.n_ubatch, min_ubatch), 64, ubatch_cap);
    const int32_t batch_cap = std::min(1024, ctx_cap);
    const int32_t batch = std::clamp(std::max(cfg.n_batch, ubatch), ubatch, batch_cap);
    return BatchParams{batch, ubatch};
}

std::string sanitizeTag(const std::string& raw) {
    std::string out;
    out.reserve(raw.size());
    for (char c : raw) {
        if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
            (c >= '0' && c <= '9') || c == '_' || c == '-') {
            out.push_back(c);
        } else {
            out.push_back('_');
        }
    }
    return out.empty() ? "cpu" : out;
}

std::string resolveRepackCacheDir() {
    if (const char* env_dir = std::getenv("MATRIX_REPACK_CACHE_DIR")) {
        if (env_dir[0] != '\0') {
            ::mkdir(env_dir, 0755);
            if (::access(env_dir, W_OK | X_OK) == 0) {
                return std::string(env_dir);
            }
        }
    }
#ifdef __ANDROID__
    char pkg[128] = {0};
    if (FILE* f = std::fopen("/proc/self/cmdline", "rb")) {
        const size_t n = std::fread(pkg, 1, sizeof(pkg) - 1, f);
        std::fclose(f);
        if (n > 0) {
            pkg[n] = '\0';
            const std::string pkg_s(pkg);
            const std::string candidates[2] = {
                "/data/user/0/" + pkg_s + "/cache/matrix_repack",
                "/data/data/" + pkg_s + "/cache/matrix_repack",
            };
            for (const auto& dir : candidates) {
                ::mkdir(dir.c_str(), 0755);
                if (::access(dir.c_str(), W_OK | X_OK) == 0) {
                    return dir;
                }
            }
        }
    }
#endif
    return "";
}

uint64_t fnv1aUpdate(uint64_t h, const uint8_t* data, size_t n) {
    for (size_t i = 0; i < n; ++i) {
        h ^= static_cast<uint64_t>(data[i]);
        h *= 1099511628211ULL;
    }
    return h;
}

// Clave estandar para cualquier GGUF sin inspeccionar tensores ni metadatos por modelo.
std::string buildRepackCacheKey(int fd, uint64_t data_offset, uint64_t data_size) {
    uint64_t h = 14695981039346656037ULL;
    h = fnv1aUpdate(h, reinterpret_cast<const uint8_t*>(&data_size), sizeof(data_size));

    constexpr size_t kSample = 65536;
    std::vector<uint8_t> buf(kSample);

    const size_t head_n = static_cast<size_t>(std::min<uint64_t>(kSample, data_size));
    if (head_n > 0) {
        const ssize_t r = ::pread(fd, buf.data(), head_n, static_cast<off_t>(data_offset));
        if (r > 0) {
            h = fnv1aUpdate(h, buf.data(), static_cast<size_t>(r));
        }
    }
    if (data_size > kSample) {
        const uint64_t tail_off = data_offset + data_size - kSample;
        const ssize_t r = ::pread(fd, buf.data(), kSample, static_cast<off_t>(tail_off));
        if (r > 0) {
            h = fnv1aUpdate(h, buf.data(), static_cast<size_t>(r));
        }
    }

    char out[256];
    std::snprintf(out, sizeof(out), "v1_%s_%" PRIu64 "_%016" PRIx64,
                  g_active_cpu_tag.c_str(), data_size, h);
    return std::string(out);
}

uint64_t readFreeDiskBytes(const std::string& dir) {
    struct statvfs sv{};
    if (::statvfs(dir.c_str(), &sv) != 0) return 0;
    return static_cast<uint64_t>(sv.f_bavail) * static_cast<uint64_t>(sv.f_frsize);
}

bool endsWith(const std::string& s, const char* suffix) {
    const size_t n = std::strlen(suffix);
    return s.size() >= n && s.compare(s.size() - n, n, suffix) == 0;
}

bool hasValidMrpkFiles(const std::string& dir, const std::string& key) {
    DIR* d = ::opendir(dir.c_str());
    if (!d) return false;
    const std::string prefix = key + "_";
    bool found_non_empty = false;
    while (struct dirent* ent = ::readdir(d)) {
        const std::string name = ent->d_name;
        if (name.rfind(prefix, 0) != 0 || !endsWith(name, ".mrpk")) continue;
        const std::string full = dir + "/" + name;
        struct stat st{};
        if (::stat(full.c_str(), &st) == 0 && st.st_size > 0) {
            found_non_empty = true;
            break;
        }
    }
    ::closedir(d);
    return found_non_empty;
}

void logRepackDiagFile(const std::string& dir) {
    if (dir.empty()) return;
    const std::string diag_path = dir + "/last_repack.txt";
    FILE* f = std::fopen(diag_path.c_str(), "r");
    if (!f) return;
    char line[256];
    while (std::fgets(line, sizeof(line), f)) {
        size_t len = std::strlen(line);
        while (len > 0 && (line[len - 1] == '\n' || line[len - 1] == '\r')) {
            line[--len] = '\0';
        }
        if (len > 0) {
            MLOGI("RepackDiag: %s", line);
        }
    }
    std::fclose(f);
}

void cleanupRepackTmpFiles(const std::string& dir, const std::string& key) {
    DIR* d = ::opendir(dir.c_str());
    if (!d) return;
    const std::string prefix = key + "_";
    while (struct dirent* ent = ::readdir(d)) {
        const std::string name = ent->d_name;
        if (name.rfind(prefix, 0) == 0 && endsWith(name, ".mrpk.tmp")) {
            const std::string full = dir + "/" + name;
            ::unlink(full.c_str());
        }
    }
    ::closedir(d);
}

std::vector<std::string> commitAndListMrpk(const std::string& dir, const std::string& key, bool write_ok) {
    std::vector<std::string> active;
    DIR* d = ::opendir(dir.c_str());
    if (!d) return active;

    const std::string prefix = key + "_";
    std::vector<std::string> tmps;
    std::vector<std::string> finals;
    while (struct dirent* ent = ::readdir(d)) {
        const std::string name = ent->d_name;
        if (name.rfind(prefix, 0) != 0) continue;
        if (endsWith(name, ".mrpk.tmp")) {
            tmps.push_back(dir + "/" + name);
        } else if (endsWith(name, ".mrpk")) {
            finals.push_back(dir + "/" + name);
        }
    }
    ::closedir(d);

    if (write_ok) {
        for (const auto& tmp : tmps) {
            const std::string fin = tmp.substr(0, tmp.size() - 4);
            int fd = ::open(tmp.c_str(), O_RDONLY);
            if (fd >= 0) {
                ::fsync(fd);
                ::close(fd);
            }
            if (::rename(tmp.c_str(), fin.c_str()) == 0) {
                finals.push_back(fin);
            } else {
                ::unlink(tmp.c_str());
            }
        }
        if (!finals.empty()) {
            const std::string ok_tmp = dir + "/" + key + ".ok.tmp";
            const std::string ok_fin = dir + "/" + key + ".ok";
            int fd = ::open(ok_tmp.c_str(), O_WRONLY | O_CREAT | O_TRUNC, 0644);
            if (fd >= 0) {
                const char marker[] = "OK\n";
                (void)::write(fd, marker, sizeof(marker) - 1);
                ::fsync(fd);
                ::close(fd);
                ::rename(ok_tmp.c_str(), ok_fin.c_str());
            }
        }
    } else {
        for (const auto& tmp : tmps) {
            ::unlink(tmp.c_str());
        }
    }

    active = std::move(finals);
    return active;
}

void adviseDontNeedFiles(const std::vector<std::string>& paths) {
#ifdef POSIX_FADV_DONTNEED
    for (const auto& path : paths) {
        int fd = ::open(path.c_str(), O_RDONLY);
        if (fd < 0) continue;
        struct stat st{};
        if (::fstat(fd, &st) == 0 && st.st_size > 0) {
            ::posix_fadvise(fd, 0, st.st_size, POSIX_FADV_DONTNEED);
        }
        ::close(fd);
    }
#else
    (void)paths;
#endif
}

// Prueba aislada en subproceso hijo (fork) con timeout de 4s para verificar si el driver Vulkan
// de este dispositivo es estable. Si el driver (ej. Mali con bug) hace SIGSEGV o se cuelga,
// solo muere el subproceso hijo y la app Android NUNCA se cierra ni se congela.
bool probeVulkanSafeFork(const std::string& vk_path, std::string* out_reason) {
    if (::access(vk_path.c_str(), R_OK) != 0) {
        if (out_reason) *out_reason = "libggml-vulkan.so no disponible";
        return false;
    }
    pid_t pid = ::fork();
    if (pid < 0) {
        if (out_reason) *out_reason = "No se pudo aislar prueba GPU";
        return false;
    }
    if (pid == 0) {
        ::alarm(4);
        auto* reg = ggml_backend_load(vk_path.c_str());
        if (!reg) ::_exit(2);
        bool found_gpu = false;
        const size_t n = ggml_backend_dev_count();
        for (size_t i = 0; i < n; ++i) {
            auto* dev = ggml_backend_dev_get(i);
            if (!dev) continue;
            const auto t = ggml_backend_dev_type(dev);
            if (t == GGML_BACKEND_DEVICE_TYPE_GPU || t == GGML_BACKEND_DEVICE_TYPE_IGPU) {
                found_gpu = true;
                break;
            }
        }
        ::_exit(found_gpu ? 0 : 3);
    }

    int status = 0;
    const auto t0 = std::chrono::steady_clock::now();
    while (true) {
        pid_t r = ::waitpid(pid, &status, WNOHANG);
        if (r == pid) break;
        if (r < 0) {
            if (out_reason) *out_reason = "Error esperando prueba GPU";
            return false;
        }
        const auto ms = std::chrono::duration_cast<std::chrono::milliseconds>(
            std::chrono::steady_clock::now() - t0).count();
        if (ms > 4500) {
            ::kill(pid, SIGKILL);
            ::waitpid(pid, &status, 0);
            if (out_reason) *out_reason = "GPU Vulkan no respondió (timeout aislado 4s)";
            return false;
        }
        ::usleep(20000);
    }

    if (WIFEXITED(status) && WEXITSTATUS(status) == 0) {
        if (out_reason) *out_reason = "GPU Vulkan verificada OK";
        return true;
    }
    if (WIFSIGNALED(status)) {
        if (out_reason) {
            *out_reason = "Driver GPU incompatible en este dispositivo (señal " +
                          std::to_string(WTERMSIG(status)) + " aislada sin crash)";
        }
        return false;
    }
    if (out_reason) *out_reason = "Sin GPU Vulkan compatible detectada";
    return false;
}

bool g_llama_abort_cb(void* data) {
    auto* flag = static_cast<std::atomic<bool>*>(data);
    return flag != nullptr && flag->load(std::memory_order_acquire);
}

struct LoadProgressBridge {
    const LoadProgressCallback* cb = nullptr;
    std::atomic<bool>* cancel_flag = nullptr;
    float last_reported = -1.0f;
};

bool g_llama_progress_cb(float progress, void* user_data) {
    auto* b = static_cast<LoadProgressBridge*>(user_data);
    if (!b) return true;
    if (b->cancel_flag && b->cancel_flag->load(std::memory_order_acquire)) {
        return false;
    }
    if (b->cb && *b->cb && (progress - b->last_reported >= 0.02f || progress >= 0.99f)) {
        b->last_reported = progress;
        const float scaled = 0.12f + std::clamp(progress, 0.0f, 1.0f) * 0.76f;
        char msg[64];
        std::snprintf(msg, sizeof(msg), "Mapeando tensores %d%%...", static_cast<int>(progress * 100.0f));
        (*b->cb)(scaled, msg);
    }
    return true;
}

ggml_type parseKvType(const std::string& s) {
    if (s == "q8_0") return GGML_TYPE_Q8_0;
    if (s == "f16")  return GGML_TYPE_F16;
    return GGML_TYPE_Q4_0;
}

std::string formatConversationPrompt(
        const llama_model* model,
        const EngineConfig& cfg,
        const std::vector<std::pair<std::string, std::string>>& history) {
    const char* tmpl = llama_model_chat_template(model, nullptr);
    std::string sys_text = cfg.system_prompt;
    if (!cfg.enable_thinking) {
        sys_text += " Responde directamente sin mostrar razonamiento interno ni etiquetas <think>. /no_think";
    }

    if (!tmpl || !tmpl[0]) {
        std::string plain = "System: " + sys_text + "\n";
        for (const auto& [role, text] : history) {
            plain += role + ": " + text + "\n";
        }
        plain += "assistant: ";
        return plain;
    }

    std::vector<llama_chat_message> msgs;
    msgs.reserve(history.size() + 1);
    msgs.push_back({"system", sys_text.c_str()});
    for (const auto& [role, text] : history) {
        msgs.push_back({role.c_str(), text.c_str()});
    }

    int32_t needed = llama_chat_apply_template(
        tmpl, msgs.data(), msgs.size(), true, nullptr, 0);
    if (needed <= 0) {
        return history.empty() ? "" : history.back().second;
    }
    std::string out(static_cast<size_t>(needed) + 1, '\0');
    int32_t written = llama_chat_apply_template(
        tmpl, msgs.data(), msgs.size(), true, out.data(), static_cast<int32_t>(out.size()));
    if (written <= 0) {
        return history.empty() ? "" : history.back().second;
    }
    out.resize(static_cast<size_t>(written));
    return out;
}

} // namespace
#endif

MatrixEngine::MatrixEngine() : topology_(detectCpuTopology()) {
    accelerators_summary_ = "CPU: " + topology_.summary;
}

MatrixEngine::~MatrixEngine() {
    unloadCold();
}

void MatrixEngine::initBackends(const std::string& backend_dir, bool allow_gpu) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!backend_dir.empty()) backend_dir_ = backend_dir;
    if (backends_loaded_) {
        if (allow_gpu && !gpu_plugin_loaded_ && !gpu_probe_attempted_) {
#ifdef MATRIX_WITH_LLAMA
            gpu_probe_attempted_ = true;
            if (!backend_dir_.empty()) {
                const std::string vk_path = backend_dir_ + "/libggml-vulkan.so";
                std::string reason;
                if (probeVulkanSafeFork(vk_path, &reason)) {
                    if (ggml_backend_load(vk_path.c_str()) != nullptr) {
                        gpu_plugin_loaded_ = true;
                        gpu_probe_passed_ = true;
                        refreshAcceleratorsLocked();
                    }
                }
                std::lock_guard<std::mutex> il(info_mutex_);
                gpu_probe_status_ = reason;
                MLOGI("Sondeo GPU aislado: %s", reason.c_str());
            }
#endif
        }
        return;
    }
    backends_loaded_ = true;

#ifdef MATRIX_WITH_LLAMA
#ifdef __ANDROID__
    llama_log_set([](enum ggml_log_level level, const char* text, void*) {
        if (!text || !text[0]) return;
        if (level >= GGML_LOG_LEVEL_WARN) {
            __android_log_print(ANDROID_LOG_WARN, "MatrixLlama", "%s", text);
        } else if (level == GGML_LOG_LEVEL_INFO && isInterestingLlamaInfo(text)) {
            __android_log_print(ANDROID_LOG_INFO, "MatrixLlama", "%s", text);
        }
    }, nullptr);
#endif
    bool loaded_cpu = false;
    if (!backend_dir_.empty()) {
        int best_score = 0;
        std::string best_path;
        std::string best_name;
        if (DIR* d = ::opendir(backend_dir_.c_str())) {
            while (struct dirent* ent = ::readdir(d)) {
                const std::string name = ent->d_name;
                if (name.rfind("libggml-cpu", 0) == 0 &&
                    name.size() > 3 && name.compare(name.size() - 3, 3, ".so") == 0) {
                    const std::string full = backend_dir_ + "/" + name;
                    void* h = ::dlopen(full.c_str(), RTLD_NOW | RTLD_LOCAL);
                    if (h) {
                        using ScoreFn = int (*)();
                        auto fn = reinterpret_cast<ScoreFn>(::dlsym(h, "ggml_backend_score"));
                        int s = fn ? fn() : 1;
                        if (s > best_score) {
                            best_score = s;
                            best_path = full;
                            best_name = name;
                        }
                        ::dlclose(h);
                    }
                }
            }
            ::closedir(d);
        }
        if (!best_path.empty()) {
            if (ggml_backend_load(best_path.c_str()) != nullptr) {
                loaded_cpu = true;
                const std::string stem = endsWith(best_name, ".so")
                    ? best_name.substr(0, best_name.size() - 3)
                    : best_name;
                g_active_cpu_tag = sanitizeTag(stem);
                MLOGI("Mejor backend CPU cargado (score=%d): %s", best_score, best_path.c_str());
            }
        }
        if (allow_gpu && !gpu_probe_attempted_) {
            gpu_probe_attempted_ = true;
            const std::string vk_path = backend_dir_ + "/libggml-vulkan.so";
            std::string reason;
            if (probeVulkanSafeFork(vk_path, &reason)) {
                if (ggml_backend_load(vk_path.c_str()) != nullptr) {
                    gpu_plugin_loaded_ = true;
                    gpu_probe_passed_ = true;
                    MLOGI("Backend Vulkan GPU verificado y cargado");
                }
            } else {
                MLOGE("GPU Vulkan descartada de forma segura: %s", reason.c_str());
            }
            std::lock_guard<std::mutex> il(info_mutex_);
            gpu_probe_status_ = reason;
        }
    }
    if (!loaded_cpu) {
        ggml_backend_load_all();
    }
    llama_backend_init();
    refreshAcceleratorsLocked();
    MLOGI("Aceleradores activos: %s", accelerators_summary_.c_str());
#else
    (void)allow_gpu;
#endif
}

bool MatrixEngine::enableGpuBackend() {
    initBackends(backend_dir_, true);
    return has_gpu_backend_;
}

#ifdef MATRIX_WITH_LLAMA
void MatrixEngine::refreshAcceleratorsLocked() {
    has_gpu_backend_ = false;
    std::string gpus;
    std::string cpus;
    const size_t n = ggml_backend_dev_count();
    for (size_t i = 0; i < n; ++i) {
        ggml_backend_dev_t dev = ggml_backend_dev_get(i);
        if (!dev) continue;
        const auto type = ggml_backend_dev_type(dev);
        const char* desc = ggml_backend_dev_description(dev);
        const char* name = ggml_backend_dev_name(dev);
        std::string item = (desc && desc[0]) ? desc : (name ? name : "dev");
        if (type == GGML_BACKEND_DEVICE_TYPE_GPU || type == GGML_BACKEND_DEVICE_TYPE_IGPU) {
            has_gpu_backend_ = true;
            if (!gpus.empty()) gpus += ", ";
            gpus += item;
        } else if (type == GGML_BACKEND_DEVICE_TYPE_CPU) {
            if (!cpus.empty()) cpus += ", ";
            cpus += item;
        }
    }
    std::string summary;
    if (!gpus.empty()) {
        summary = "GPU: " + gpus + " | CPU: " + topology_.summary;
    } else {
        summary = "CPU (" + (cpus.empty() ? "ARM64 NEON" : cpus) + ") | " + topology_.summary;
    }
    std::lock_guard<std::mutex> il(info_mutex_);
    accelerators_summary_ = std::move(summary);
}

std::string MatrixEngine::acceleratorsSummary() const {
    std::lock_guard<std::mutex> il(info_mutex_);
    return accelerators_summary_;
}

std::string MatrixEngine::gpuProbeStatus() const {
    std::lock_guard<std::mutex> il(info_mutex_);
    return gpu_probe_status_;
}

void MatrixEngine::freeContextLocked() {
    kv_tokens_.clear();
    if (ctx_ != nullptr) {
        llama_detach_threadpool(ctx_);
        llama_free(ctx_);
        ctx_ = nullptr;
    }
    if (threadpool_free_fn_ != nullptr) {
        if (threadpool_gen_ != nullptr) {
            threadpool_free_fn_(threadpool_gen_);
            threadpool_gen_ = nullptr;
        }
        if (threadpool_batch_ != nullptr) {
            threadpool_free_fn_(threadpool_batch_);
            threadpool_batch_ = nullptr;
        }
    } else {
        threadpool_gen_ = nullptr;
        threadpool_batch_ = nullptr;
    }
}

void MatrixEngine::freeModelLocked() {
    freeContextLocked();
    history_.clear();
    g_active_mrpk_paths.clear();
    if (model_ != nullptr) {
        llama_model_free(model_);
        model_ = nullptr;
    }
    if (model_fp_ != nullptr) {
        std::fclose(model_fp_);
        model_fp_ = nullptr;
    }
}

bool MatrixEngine::ensureContextLocked(std::string* out_err) {
    if (ctx_ != nullptr) return true;
    if (model_ == nullptr) {
        if (out_err) *out_err = "Modelo no cargado";
        return false;
    }

    const int32_t gen_t = config_.threads_override > 0
        ? std::min(config_.threads_override, topology_.total_cores)
        : topology_.recommended_gen_threads;
    const int32_t batch_t = std::max(gen_t, topology_.recommended_batch_threads);
    BatchParams bp = effectiveBatchParams(config_);

    auto initWith = [&](ggml_type kv_t, llama_flash_attn_type fa_t, BatchParams cur_bp) -> llama_context* {
        llama_context_params cparams = llama_context_default_params();
        cparams.n_ctx = static_cast<uint32_t>(config_.n_ctx);
        cparams.n_batch = static_cast<uint32_t>(cur_bp.n_batch);
        cparams.n_ubatch = static_cast<uint32_t>(cur_bp.n_ubatch);
        cparams.n_seq_max = 1;
        cparams.n_threads = gen_t;
        cparams.n_threads_batch = batch_t;
        cparams.flash_attn_type = fa_t;
        cparams.type_k = kv_t;
        cparams.type_v = kv_t;
        cparams.abort_callback = g_llama_abort_cb;
        cparams.abort_callback_data = &cancel_flag_;
        cparams.no_perf = true;
        cparams.kv_unified = true;
        cparams.offload_kqv = (active_gpu_layers_ >= 99);
        return llama_init_from_model(model_, cparams);
    };

    const ggml_type req_kv = parseKvType(config_.kv_type);
    const llama_flash_attn_type req_fa = config_.flash_attn
        ? LLAMA_FLASH_ATTN_TYPE_ENABLED
        : LLAMA_FLASH_ATTN_TYPE_DISABLED;

    const char* active_kv_label = config_.kv_type.c_str();
    int active_fa_flag = config_.flash_attn ? 1 : 0;

    ctx_ = initWith(req_kv, req_fa, bp);
    if (ctx_ == nullptr && (bp.n_batch > 512 || bp.n_ubatch > 256)) {
        const BatchParams safe_bp{std::min(512, std::max(64, config_.n_ctx)),
                                  std::min(256, std::max(64, config_.n_ctx))};
        MLOGE("Contexto con batch=%d ubatch=%d fallo; reintentando con batch=%d ubatch=%d...",
              bp.n_batch, bp.n_ubatch, safe_bp.n_batch, safe_bp.n_ubatch);
        ctx_ = initWith(req_kv, req_fa, safe_bp);
        if (ctx_ != nullptr) bp = safe_bp;
    }
    if (ctx_ == nullptr && (req_kv != GGML_TYPE_F16 || req_fa != LLAMA_FLASH_ATTN_TYPE_AUTO)) {
        MLOGE("Contexto con KV %s fallo; reintentando con KV F16 + flash_attn AUTO...", config_.kv_type.c_str());
        ctx_ = initWith(GGML_TYPE_F16, LLAMA_FLASH_ATTN_TYPE_AUTO, bp);
        active_kv_label = "f16(fallback)";
        active_fa_flag = 2; // auto
    }
    if (ctx_ == nullptr) {
        if (out_err) *out_err = "llama_init_from_model fallo (RAM insuficiente para este contexto)";
        return false;
    }

    if (auto* cpu_dev = ggml_backend_dev_by_type(GGML_BACKEND_DEVICE_TYPE_CPU)) {
        auto* reg = ggml_backend_dev_backend_reg(cpu_dev);
        auto* new_fn = reinterpret_cast<ggml_threadpool* (*)(ggml_threadpool_params*)>(
            ggml_backend_reg_get_proc_address(reg, "ggml_threadpool_new"));
        threadpool_free_fn_ = reinterpret_cast<void (*)(ggml_threadpool*)>(
            ggml_backend_reg_get_proc_address(reg, "ggml_threadpool_free"));
        if (new_fn && threadpool_free_fn_) {
            auto tp_gen = ggml_threadpool_params_default(gen_t);
            tp_gen.poll = 0;
            tp_gen.paused = true;
            if (config_.threads_override == 0 && topology_.gen_cpu_mask != 0) {
                for (int i = 0; i < 64 && i < GGML_MAX_N_THREADS; ++i) {
                    tp_gen.cpumask[i] = ((topology_.gen_cpu_mask >> i) & 1ULL) != 0;
                }
            }
            // Spin-wait mas activo en prefill (TTFT) para reducir latencia de barreras entre capas.
            auto tp_batch = ggml_threadpool_params_default(batch_t);
            tp_batch.poll = 100;
            if (config_.threads_override == 0 && topology_.batch_cpu_mask != 0) {
                for (int i = 0; i < 64 && i < GGML_MAX_N_THREADS; ++i) {
                    tp_batch.cpumask[i] = ((topology_.batch_cpu_mask >> i) & 1ULL) != 0;
                }
            }
            threadpool_batch_ = new_fn(&tp_batch);
            threadpool_gen_ = new_fn(&tp_gen);
            if (threadpool_gen_ && threadpool_batch_) {
                llama_attach_threadpool(ctx_, threadpool_gen_, threadpool_batch_);
            }
        }
    }
    kv_tokens_.clear();
    MLOGI("Contexto listo: ctx=%d train_ctx=%d batch=%d ubatch=%d gen_t=%d batch_t=%d poll_b=100 repack=%d kv=%s fa=%d max_tok=%d",
          config_.n_ctx, model_train_ctx_, bp.n_batch, bp.n_ubatch, gen_t, batch_t,
          config_.repack_weights ? 1 : 0, active_kv_label, active_fa_flag, config_.max_tokens);
    return true;
}
#endif

bool MatrixEngine::loadFromFd(
        int fd,
        bool take_ownership,
        const EngineConfig& cfg,
        const LoadProgressCallback& on_progress,
        std::string* out_err) {
    if (!backends_loaded_) {
        initBackends("", cfg.gpu_layers > 0);
    } else if (cfg.gpu_layers > 0 && !gpu_plugin_loaded_) {
        enableGpuBackend();
    }

    std::lock_guard<std::mutex> lock(mutex_);
    cancel_flag_.store(false, std::memory_order_release);

    if (on_progress) on_progress(0.05f, "Inspeccionando cabecera GGUF / Asset Pack...");

#ifdef MATRIX_WITH_LLAMA
    freeModelLocked();
    state_.store(EngineState::ColdUnloaded, std::memory_order_release);

    ModelProbeResult p = probeModelFd(fd);
    if (!p.ok) {
        if (out_err) *out_err = p.error;
        if (take_ownership && fd >= 0) ::close(fd);
        return false;
    }

    if (on_progress) on_progress(0.10f, "Preparando streaming zero-copy...");

    int use_fd = take_ownership ? fd : ::dup(fd);
    if (use_fd < 0) {
        if (out_err) *out_err = "No se pudo duplicar el descriptor de archivo";
        return false;
    }

    FILE* fp = ::fdopen(use_fd, "rb");
    if (!fp) {
        ::close(use_fd);
        if (out_err) *out_err = "fdopen fallo sobre el descriptor del modelo";
        return false;
    }

    const ProcMemMb mem = readProcMemMb();
    const int64_t model_mb = static_cast<int64_t>(p.data_size / (1024ULL * 1024ULL));
    const bool disk_stream_risk = (mem.avail_mb > 0 && model_mb >= (mem.avail_mb * 85) / 100);

    // Configurar cache file-backed de CPU_REPACK (CPU estilo Asset) de forma estandar para cualquier GGUF.
    std::string repack_dir;
    std::string repack_key;
    bool repack_cache_active = false;
    bool repack_cache_hit = false;
    if (cfg.repack_weights) {
        repack_dir = resolveRepackCacheDir();
        if (!repack_dir.empty()) {
            repack_key = buildRepackCacheKey(use_fd, p.data_offset, p.data_size);
            const std::string ok_path = repack_dir + "/" + repack_key + ".ok";
            struct stat st_ok{};
            const bool ok_exists = (::stat(ok_path.c_str(), &st_ok) == 0);
            if (ok_exists && hasValidMrpkFiles(repack_dir, repack_key)) {
                repack_cache_hit = true;
            } else if (ok_exists) {
                // Marcador .ok huerfano o archivos .mrpk vacios: invalida para re-hornear en vez de caer a malloc.
                ::unlink(ok_path.c_str());
                MLOGE("RepackCache .ok invalido/huerfano para key=%s; se re-horneara", repack_key.c_str());
            }

            const uint64_t free_bytes = readFreeDiskBytes(repack_dir);
            const uint64_t need_bytes = p.data_size + (512ULL * 1024ULL * 1024ULL);
            const bool can_bake = repack_cache_hit || (free_bytes >= need_bytes);

            if (can_bake) {
                if (!repack_cache_hit) {
                    cleanupRepackTmpFiles(repack_dir, repack_key);
                }
                const uint64_t gen = g_repack_load_gen.fetch_add(1, std::memory_order_relaxed) + 1;
                char gen_buf[32];
                std::snprintf(gen_buf, sizeof(gen_buf), "%" PRIu64, gen);
                ::setenv("MATRIX_REPACK_CACHE_DIR", repack_dir.c_str(), 1);
                ::setenv("MATRIX_REPACK_CACHE_KEY", repack_key.c_str(), 1);
                ::setenv("MATRIX_REPACK_LOAD_GEN", gen_buf, 1);
                ::setenv("MATRIX_REPACK_ALLOW_BAKE", repack_cache_hit ? "0" : "1", 1);
                repack_cache_active = true;
                MLOGI("RepackCache %s key=%s free=%" PRIu64 "MB need=%" PRIu64 "MB",
                      repack_cache_hit ? "HIT" : "MISS(bake)",
                      repack_key.c_str(),
                      free_bytes / (1024ULL * 1024ULL),
                      need_bytes / (1024ULL * 1024ULL));
            } else {
                ::unsetenv("MATRIX_REPACK_CACHE_KEY");
                ::unsetenv("MATRIX_REPACK_ALLOW_BAKE");
                MLOGI("RepackCache omitido por espacio libre (%" PRIu64 "MB < %" PRIu64 "MB)",
                      free_bytes / (1024ULL * 1024ULL),
                      need_bytes / (1024ULL * 1024ULL));
            }
        }
    } else {
        ::unsetenv("MATRIX_REPACK_CACHE_KEY");
        ::unsetenv("MATRIX_REPACK_ALLOW_BAKE");
    }

    MLOGI("Carga modelo=%" PRId64 "MB offset=%" PRIu64 " MemTotal=%" PRId64 "MB MemAvail=%" PRId64 "MB repack=%d modo=%s",
          model_mb, static_cast<uint64_t>(p.data_offset),
          mem.total_mb, mem.avail_mb, cfg.repack_weights ? 1 : 0,
          disk_stream_risk ? "DISK-STREAM" : "RAM");

#ifdef POSIX_FADV_SEQUENTIAL
    ::posix_fadvise(use_fd, static_cast<off_t>(p.data_offset), static_cast<off_t>(p.data_size), POSIX_FADV_SEQUENTIAL);
#endif
#ifdef POSIX_FADV_WILLNEED
    if (!repack_cache_hit) {
        const uint64_t warm_bytes = std::min<uint64_t>(64ULL * 1024ULL * 1024ULL, p.data_size);
        if (warm_bytes > 0) {
            ::posix_fadvise(use_fd, static_cast<off_t>(p.data_offset), static_cast<off_t>(warm_bytes), POSIX_FADV_WILLNEED);
        }
    }
#endif

    ggml_backend_dev_t cpu_only_devs[2] = {
        ggml_backend_dev_by_type(GGML_BACKEND_DEVICE_TYPE_CPU),
        nullptr
    };

    LoadProgressBridge prog_bridge{&on_progress, &cancel_flag_, -1.0f};
    const int32_t req_gpu_layers = (cfg.gpu_layers > 0 && has_gpu_backend_) ? cfg.gpu_layers : 0;

    auto tryLoad = [&](int32_t n_gpu_layers) -> llama_model* {
        if (::fseeko(fp, static_cast<off_t>(p.data_offset), SEEK_SET) != 0) {
            return nullptr;
        }
        llama_model_params mparams = llama_model_default_params();
        mparams.devices = (n_gpu_layers > 0) ? nullptr : (cpu_only_devs[0] ? cpu_only_devs : nullptr);
        mparams.n_gpu_layers = n_gpu_layers;
        mparams.load_mode = LLAMA_LOAD_MODE_MMAP;
        mparams.lazy_mode = LLAMA_LAZY_MODE_ON;
        mparams.check_tensors = false;
        mparams.use_extra_bufts = cfg.repack_weights;
        mparams.progress_callback = g_llama_progress_cb;
        mparams.progress_callback_user_data = &prog_bridge;
        return llama_model_load_from_file_ptr(fp, mparams);
    };

    const ProcUsage u_load0 = readProcessUsage();
    const auto t_load0 = std::chrono::steady_clock::now();

    int32_t chosen_gpu = req_gpu_layers;
    llama_model* m = tryLoad(req_gpu_layers);
    if (!m && req_gpu_layers > 0 && !cancel_flag_.load(std::memory_order_acquire)) {
        MLOGE("Carga en GPU Vulkan (%d capas) fallo; reintentando en CPU...", req_gpu_layers);
        chosen_gpu = 0;
        prog_bridge.last_reported = -1.0f;
        if (repack_cache_active && !repack_cache_hit) {
            cleanupRepackTmpFiles(repack_dir, repack_key);
        }
        m = tryLoad(0);
    }

    const double load_ms = std::chrono::duration<double, std::milli>(
        std::chrono::steady_clock::now() - t_load0).count();
    const ProcUsage u_load1 = readProcessUsage();

    if (repack_cache_active) {
        g_active_mrpk_paths = commitAndListMrpk(repack_dir, repack_key, m != nullptr);
        MLOGI("RepackCache %s buffers=%zu",
              m != nullptr ? (repack_cache_hit ? "HIT-OK" : "BAKE-OK") : "ABORTED",
              g_active_mrpk_paths.size());
        logRepackDiagFile(repack_dir);
#ifdef POSIX_FADV_DONTNEED
        // Tras hornear .mrpk, libera el .pak fuente del PageCache para evitar doble cache.
        if (m != nullptr && !repack_cache_hit && !g_active_mrpk_paths.empty()) {
            ::posix_fadvise(use_fd, static_cast<off_t>(p.data_offset), static_cast<off_t>(p.data_size), POSIX_FADV_DONTNEED);
        }
#endif
    }

    if (u_load0.ok && u_load1.ok) {
        MLOGI("Load done: wall=%.0fms majflt=%" PRId64 " minflt=%" PRId64 " cpu=%" PRId64 "ms sys=%" PRId64 "ms gpu_layers=%d",
              load_ms,
              u_load1.majflt - u_load0.majflt,
              u_load1.minflt - u_load0.minflt,
              u_load1.utime_ms - u_load0.utime_ms,
              u_load1.stime_ms - u_load0.stime_ms,
              chosen_gpu);
    }

    if (!m) {
        std::fclose(fp);
        if (cancel_flag_.load(std::memory_order_acquire)) {
            if (out_err) *out_err = "Carga cancelada por el usuario";
        } else {
            if (out_err) *out_err = "No se pudo cargar este GGUF (arquitectura no soportada o RAM insuficiente)";
        }
        return false;
    }

    model_fp_ = fp;
    model_ = m;
    probe_ = std::move(p);
    config_ = cfg;
    active_gpu_layers_ = chosen_gpu;
    model_train_ctx_ = llama_model_n_ctx_train(m);
    if (model_train_ctx_ <= 0) model_train_ctx_ = 8192;
    if (config_.n_ctx > model_train_ctx_) {
        config_.n_ctx = model_train_ctx_;
    }

    if (on_progress) on_progress(0.92f, "Inicializando KV-cache y threadpool big.LITTLE...");
    if (!ensureContextLocked(out_err)) {
        freeModelLocked();
        return false;
    }

    if (on_progress) on_progress(1.0f, "Modelo listo");
    cancel_flag_.store(false, std::memory_order_release);
    state_.store(EngineState::ReadyActive, std::memory_order_release);
    return true;
#else
    mapped_.unmap();
    state_.store(EngineState::ColdUnloaded, std::memory_order_release);

    ModelProbeResult p;
    if (!mapped_.mapFromFd(fd, take_ownership, &p)) {
        if (out_err) *out_err = p.error;
        return false;
    }
    probe_ = std::move(p);
    config_ = cfg;
    history_.clear();
    if (on_progress) on_progress(1.0f, "Modelo listo");
    cancel_flag_.store(false, std::memory_order_release);
    state_.store(EngineState::ReadyActive, std::memory_order_release);
    return true;
#endif
}

void MatrixEngine::updateRuntimeConfig(
        float temperature,
        float top_p,
        int32_t top_k,
        float repeat_penalty,
        int32_t max_tokens,
        bool enable_thinking,
        const std::string& system_prompt) {
    std::unique_lock<std::mutex> lock(mutex_, std::try_to_lock);
    if (!lock.owns_lock()) return;
    config_.temperature = temperature;
    config_.top_p = top_p;
    config_.top_k = top_k;
    config_.repeat_penalty = repeat_penalty;
    config_.max_tokens = max_tokens;
    config_.enable_thinking = enable_thinking;
    if (!system_prompt.empty()) {
        config_.system_prompt = system_prompt;
    }
}

void MatrixEngine::clearHistory() {
    std::lock_guard<std::mutex> lock(mutex_);
    history_.clear();
#ifdef MATRIX_WITH_LLAMA
    kv_tokens_.clear();
    if (ctx_ != nullptr) {
        llama_memory_clear(llama_get_memory(ctx_), true);
    }
#endif
}

void MatrixEngine::setHistory(const std::vector<std::pair<std::string, std::string>>& hist) {
    std::lock_guard<std::mutex> lock(mutex_);
    history_ = hist;
#ifdef MATRIX_WITH_LLAMA
    kv_tokens_.clear();
    if (ctx_ != nullptr) {
        llama_memory_clear(llama_get_memory(ctx_), true);
    }
#endif
}

bool MatrixEngine::generateStream(const std::string& prompt, const StreamCallbacks& cb) {
    // Prioridad normal durante prefill para acelerar el ramp-up del governor EAS (mejor TTFT).
#ifdef __ANDROID__
    ::setpriority(PRIO_PROCESS, static_cast<id_t>(::gettid()), 0);
#endif
    std::lock_guard<std::mutex> lock(mutex_);

    cancel_flag_.store(false, std::memory_order_release);

    const auto t0 = std::chrono::steady_clock::now();
    bool got_first = false;
    double ttft_ms = 0.0;
    int32_t prompt_tokens = 0;
    int32_t cached_tokens = 0;
    int32_t gen_tokens = 0;
    bool have_decode_t0 = false;
    auto t_decode_start = t0;
    std::string assistant_content;

    ThinkStreamParser parser(
        [&](const std::string& t) {
            if (!got_first) {
                got_first = true;
                ttft_ms = std::chrono::duration<double, std::milli>(
                    std::chrono::steady_clock::now() - t0).count();
            }
            if (config_.enable_thinking && cb.on_thinking) {
                cb.on_thinking(t);
            }
        },
        [&](const std::string& c) {
            if (!got_first) {
                got_first = true;
                ttft_ms = std::chrono::duration<double, std::milli>(
                    std::chrono::steady_clock::now() - t0).count();
            }
            assistant_content += c;
            if (cb.on_content) cb.on_content(c);
        }
    );

#ifdef MATRIX_WITH_LLAMA
    if (model_ == nullptr) {
        if (cb.on_error) cb.on_error("Ningun modelo montado en memoria");
        return false;
    }
    std::string ctx_err;
    if (!ensureContextLocked(&ctx_err)) {
        if (cb.on_error) cb.on_error(ctx_err);
        return false;
    }

    state_.store(EngineState::Generating, std::memory_order_release);
    history_.push_back({"user", prompt});

    const llama_vocab* vocab = llama_model_get_vocab(model_);
    const bool add_bos = llama_vocab_get_add_bos(vocab);

    std::vector<llama_token> tokens;
    while (true) {
        const std::string formatted = formatConversationPrompt(model_, config_, history_);
        int32_t n_tok = -llama_tokenize(
            vocab, formatted.c_str(), static_cast<int32_t>(formatted.size()),
            nullptr, 0, add_bos, true);
        if (n_tok <= 0) {
            history_.pop_back();
            state_.store(EngineState::ReadyActive, std::memory_order_release);
            if (cb.on_error) cb.on_error("Error tokenizando el prompt");
            return false;
        }
        // Reserva espacio para respuesta + <think> antes de truncar turnos antiguos del historial.
        const int32_t gen_reserve = std::clamp(
            config_.max_tokens, 256, std::max(256, config_.n_ctx / 2));
        const int32_t prompt_cap = std::max(
            config_.n_ctx / 2, config_.n_ctx - gen_reserve - 16);
        if (n_tok > prompt_cap && history_.size() > 2) {
            history_.erase(history_.begin(), history_.begin() + 2);
            continue;
        }
        tokens.resize(static_cast<size_t>(n_tok));
        if (llama_tokenize(vocab, formatted.c_str(), static_cast<int32_t>(formatted.size()),
                           tokens.data(), n_tok, add_bos, true) < 0) {
            history_.pop_back();
            state_.store(EngineState::ReadyActive, std::memory_order_release);
            if (cb.on_error) cb.on_error("Error en llama_tokenize");
            return false;
        }
        break;
    }

    const int32_t n_tok = static_cast<int32_t>(tokens.size());
    prompt_tokens = n_tok;

    size_t common = 0;
    const size_t min_len = std::min(kv_tokens_.size(), tokens.size());
    while (common < min_len && kv_tokens_[common] == tokens[common]) {
        ++common;
    }
    if (common == tokens.size() && common > 0) {
        --common;
    }

    if (common < kv_tokens_.size()) {
        if (!llama_memory_seq_rm(llama_get_memory(ctx_), 0, static_cast<llama_pos>(common), -1)) {
            llama_memory_clear(llama_get_memory(ctx_), true);
            common = 0;
        }
        kv_tokens_.resize(common);
    }
    cached_tokens = static_cast<int32_t>(common);

    const BatchParams bp = effectiveBatchParams(config_);
    const int32_t chunk_sz = std::max(1, std::min(bp.n_batch, static_cast<int32_t>(llama_n_batch(ctx_))));
    bool decode_ok = true;
    int prefill_rc = 0;
    const ProcUsage u_prefill0 = readProcessUsage();
    const auto t_prefill = std::chrono::steady_clock::now();
    if (cb.on_progress) {
        cb.on_progress(0, cached_tokens, n_tok, 0.0);
    }
    for (int32_t i = cached_tokens; i < n_tok; i += chunk_sz) {
        if (cancel_flag_.load(std::memory_order_acquire)) {
            decode_ok = false;
            break;
        }
        const int32_t n_cur = std::min(chunk_sz, n_tok - i);
        llama_batch batch = llama_batch_get_one(tokens.data() + i, n_cur);
        const int rc = llama_decode(ctx_, batch);
        if (rc != 0) {
            prefill_rc = rc;
            decode_ok = false;
            MLOGE("PREFILL ERROR: rc=%d pos=%d/%d n_cur=%d chunk=%d n_ctx=%d",
                  rc, i, n_tok, n_cur, chunk_sz, config_.n_ctx);
            break;
        }
        kv_tokens_.insert(kv_tokens_.end(), tokens.begin() + i, tokens.begin() + i + n_cur);
        if (cb.on_progress) {
            const int32_t done_p = i + n_cur;
            const double p_ms = std::max(1.0, std::chrono::duration<double, std::milli>(
                std::chrono::steady_clock::now() - t_prefill).count());
            const double p_tps = (done_p - cached_tokens) * 1000.0 / p_ms;
            cb.on_progress(0, done_p, n_tok, p_tps);
        }
    }

    const double prefill_ms = std::max(1.0, std::chrono::duration<double, std::milli>(
        std::chrono::steady_clock::now() - t_prefill).count());
    const ProcUsage u_prefill1 = readProcessUsage();
    if (u_prefill0.ok && u_prefill1.ok) {
        const int64_t du = u_prefill1.utime_ms - u_prefill0.utime_ms;
        const int64_t ds = u_prefill1.stime_ms - u_prefill0.stime_ms;
        const double cores_avg = static_cast<double>(du + ds) / prefill_ms;
        const int32_t new_p = std::max(0, n_tok - cached_tokens);
        MLOGI("PREFILL: %d tok (cache=%d) wall=%.0fms tps=%.2f majflt=%" PRId64 " minflt=%" PRId64 " cpu=%" PRId64 "ms sys=%" PRId64 "ms cores_avg=%.2f ubatch=%d repack=%d",
              new_p, cached_tokens, prefill_ms, new_p * 1000.0 / prefill_ms,
              u_prefill1.majflt - u_prefill0.majflt,
              u_prefill1.minflt - u_prefill0.minflt,
              du, ds, cores_avg, bp.n_ubatch, config_.repack_weights ? 1 : 0);
    }

    // Baja prioridad durante decode largo para mantener fluida la UI Android.
#ifdef __ANDROID__
    ::setpriority(PRIO_PROCESS, static_cast<id_t>(::gettid()), 5);
#endif

    ProcUsage u_gen0;
    const char* stop_reason = prefill_rc != 0 ? "prefill_err" : "cancelled";
    int decode_rc = prefill_rc;
    int32_t max_gen_used = 0;
    if (decode_ok && !cancel_flag_.load(std::memory_order_acquire)) {
        auto sparams = llama_sampler_chain_default_params();
        llama_sampler* smpl = llama_sampler_chain_init(sparams);
        if (config_.repeat_penalty > 1.01f) {
            llama_sampler_chain_add(
                smpl,
                llama_sampler_init_penalties(
                    llama_vocab_n_tokens(vocab), 64, config_.repeat_penalty, 0.0f, 0.0f));
        }
        llama_sampler_chain_add(smpl, llama_sampler_init_top_k(std::max(1, config_.top_k)));
        llama_sampler_chain_add(smpl, llama_sampler_init_top_p(std::clamp(config_.top_p, 0.05f, 1.0f), 1));
        if (config_.temperature <= 0.01f) {
            llama_sampler_chain_add(smpl, llama_sampler_init_greedy());
        } else {
            llama_sampler_chain_add(smpl, llama_sampler_init_temp(config_.temperature));
            llama_sampler_chain_add(smpl, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
        }

        char piece_buf[256];
        const int32_t ctx_room = std::max(1, config_.n_ctx - static_cast<int32_t>(kv_tokens_.size()) - 4);
        const int32_t cfg_max = std::max(1, config_.max_tokens);
        const int32_t max_gen = std::min(cfg_max, ctx_room);
        max_gen_used = max_gen;
        stop_reason = (ctx_room < cfg_max) ? "ctx_limit" : "max_tokens";

        for (int32_t step = 0; step < max_gen; ++step) {
            if (cancel_flag_.load(std::memory_order_acquire)) {
                stop_reason = "cancel";
                break;
            }
            const llama_token tok = llama_sampler_sample(smpl, ctx_, -1);
            if (llama_vocab_is_eog(vocab, tok)) {
                stop_reason = "eog";
                break;
            }

            int32_t n_ch = llama_token_to_piece(vocab, tok, piece_buf, sizeof(piece_buf), 0, true);
            if (n_ch > 0) {
                parser.feedContent(std::string(piece_buf, static_cast<size_t>(n_ch)));
            }
            ++gen_tokens;
            if (!have_decode_t0) {
                t_decode_start = std::chrono::steady_clock::now();
                u_gen0 = readProcessUsage();
                have_decode_t0 = true;
            } else if (cb.on_progress && (gen_tokens == 2 || (gen_tokens % 4) == 0)) {
                const double dec_ms = std::max(1.0, std::chrono::duration<double, std::milli>(
                    std::chrono::steady_clock::now() - t_decode_start).count());
                cb.on_progress(1, gen_tokens, max_gen, (gen_tokens - 1) * 1000.0 / dec_ms);
            }

            llama_token next = tok;
            llama_batch next_batch = llama_batch_get_one(&next, 1);
            const int rc = llama_decode(ctx_, next_batch);
            if (rc != 0) {
                decode_rc = rc;
                stop_reason = "decode_err";
                MLOGE("DECODE ERROR: rc=%d step=%d/%d kv=%zu n_ctx=%d",
                      rc, step + 1, max_gen, kv_tokens_.size(), config_.n_ctx);
                break;
            }
            kv_tokens_.push_back(tok);
        }
        llama_sampler_free(smpl);
    }
    parser.flush();

    if (have_decode_t0 && gen_tokens >= 2) {
        const double dec_ms = std::max(1.0, std::chrono::duration<double, std::milli>(
            std::chrono::steady_clock::now() - t_decode_start).count());
        const ProcUsage u_gen1 = readProcessUsage();
        if (u_gen0.ok && u_gen1.ok) {
            const int64_t du = u_gen1.utime_ms - u_gen0.utime_ms;
            const int64_t ds = u_gen1.stime_ms - u_gen0.stime_ms;
            const double cores_avg = static_cast<double>(du + ds) / dec_ms;
            MLOGI("DECODE: %d tok wall=%.0fms tps=%.2f majflt=%" PRId64 " minflt=%" PRId64 " cpu=%" PRId64 "ms sys=%" PRId64 "ms cores_avg=%.2f stop=%s rc=%d max_gen=%d max_tok=%d kv=%zu ctx=%d repack=%d",
                  gen_tokens, dec_ms, (gen_tokens - 1) * 1000.0 / dec_ms,
                  u_gen1.majflt - u_gen0.majflt,
                  u_gen1.minflt - u_gen0.minflt,
                  du, ds, cores_avg, stop_reason, decode_rc,
                  max_gen_used, config_.max_tokens, kv_tokens_.size(), config_.n_ctx,
                  config_.repack_weights ? 1 : 0);
        }
    } else {
        MLOGI("DECODE END: %d tok stop=%s rc=%d max_gen=%d max_tok=%d kv=%zu ctx=%d",
              gen_tokens, stop_reason, decode_rc, max_gen_used, config_.max_tokens,
              kv_tokens_.size(), config_.n_ctx);
    }

    if (prefill_rc != 0 && !cancel_flag_.load(std::memory_order_acquire)) {
        if (!history_.empty()) history_.pop_back();
        state_.store(EngineState::ReadyActive, std::memory_order_release);
        if (cb.on_error) {
            cb.on_error("Error en prefill (llama_decode rc=" + std::to_string(prefill_rc) + ")");
        }
        return false;
    }

    if (!assistant_content.empty()) {
        history_.push_back({"assistant", assistant_content});
    } else if (cancel_flag_.load(std::memory_order_acquire) && !history_.empty()) {
        history_.pop_back();
    }
#else
    if (!mapped_.isMapped()) {
        if (cb.on_error) cb.on_error("Ningun modelo montado en memoria");
        return false;
    }
    state_.store(EngineState::Generating, std::memory_order_release);
    prompt_tokens = static_cast<int32_t>(prompt.size() / 4 + 1);
    const std::string demo_chunks[] = {
        "<thi", "nk>Modelo zero-copy montado (", probe_.entry_name, ").</thi", "nk>\n",
        "Motor nativo MatrixSinergy listo. Recibido: ", prompt
    };
    for (const auto& ch : demo_chunks) {
        if (cancel_flag_.load(std::memory_order_acquire)) break;
        parser.feedContent(ch);
        ++gen_tokens;
    }
    parser.flush();
#endif

    const double total_ms = std::chrono::duration<double, std::milli>(
        std::chrono::steady_clock::now() - t0).count();
    const double gen_ms = (have_decode_t0 && gen_tokens >= 2)
        ? std::max(1.0, std::chrono::duration<double, std::milli>(
              std::chrono::steady_clock::now() - t_decode_start).count())
        : std::max(1.0, total_ms - ttft_ms);
    const double tps = (have_decode_t0 && gen_tokens >= 2)
        ? ((gen_tokens - 1) * 1000.0 / gen_ms)
        : (gen_tokens > 0 ? (gen_tokens * 1000.0 / gen_ms) : 0.0);

    GenerationMetrics m;
    m.ttft_ms = ttft_ms;
    m.total_ms = total_ms;
    m.prompt_tokens = prompt_tokens;
    m.cached_tokens = cached_tokens;
    m.generated_tokens = gen_tokens;
    m.tokens_per_sec = tps;
    m.cancelled = cancel_flag_.load(std::memory_order_acquire);
    m.used_gpu = (active_gpu_layers_ > 0);

    state_.store(EngineState::ReadyActive, std::memory_order_release);
    if (cb.on_complete) cb.on_complete(m);
    return !m.cancelled;
}

void MatrixEngine::cancelGeneration() {
    cancel_flag_.store(true, std::memory_order_release);
}

void MatrixEngine::sleepIdle() {
    std::lock_guard<std::mutex> lock(mutex_);
    cancel_flag_.store(true, std::memory_order_release);
#ifdef MATRIX_WITH_LLAMA
    freeContextLocked();
    if (model_fp_ != nullptr) {
#ifdef POSIX_FADV_DONTNEED
        ::posix_fadvise(fileno(model_fp_), static_cast<off_t>(probe_.data_offset),
                        static_cast<off_t>(probe_.data_size), POSIX_FADV_DONTNEED);
#endif
    }
    adviseDontNeedFiles(g_active_mrpk_paths);
    if (model_ != nullptr) {
        state_.store(EngineState::IdleSleeping, std::memory_order_release);
    }
#else
    if (mapped_.isMapped()) {
        state_.store(EngineState::IdleSleeping, std::memory_order_release);
    }
#endif
}

void MatrixEngine::unloadCold() {
    std::lock_guard<std::mutex> lock(mutex_);
    cancel_flag_.store(true, std::memory_order_release);
#ifdef MATRIX_WITH_LLAMA
    freeModelLocked();
#else
    mapped_.unmap();
#endif
    state_.store(EngineState::ColdUnloaded, std::memory_order_release);
}

} // namespace matrix
