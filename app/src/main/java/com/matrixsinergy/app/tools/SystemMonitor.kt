package com.matrixsinergy.app.tools

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.io.File

data class SystemTelemetry(
    val sysAvailMb: Long = 0L,
    val sysTotalMb: Long = 0L,
    val appRssMb: Long = 0L,
    val appAnonMb: Long = 0L,
    val appFileMb: Long = 0L,
    val appSwapMb: Long = 0L,
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val cpuTempC: Float? = null,
    val maxCurFreqMhz: Int? = null,
    val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
)

object SystemMonitor {

    fun sample(context: Context): SystemTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val availMb = mi.availMem / (1024L * 1024L)
        val totalMb = mi.totalMem / (1024L * 1024L)

        var rssKb = 0L
        var anonKb = 0L
        var fileKb = 0L
        var swapKb = 0L
        try {
            File("/proc/self/status").forEachLine { line ->
                when {
                    line.startsWith("VmRSS:") -> rssKb = parseKb(line)
                    line.startsWith("RssAnon:") -> anonKb = parseKb(line)
                    line.startsWith("RssFile:") -> fileKb = parseKb(line)
                    line.startsWith("VmSwap:") -> swapKb = parseKb(line)
                }
            }
        } catch (_: Exception) {
        }

        val cores = Runtime.getRuntime().availableProcessors()
        return SystemTelemetry(
            sysAvailMb = availMb,
            sysTotalMb = totalMb,
            appRssMb = rssKb / 1024L,
            appAnonMb = anonKb / 1024L,
            appFileMb = fileKb / 1024L,
            appSwapMb = swapKb / 1024L,
            cpuCores = cores,
            cpuTempC = readCpuTempC(),
            maxCurFreqMhz = readMaxCurrentFreqMhz(cores),
        )
    }

    private fun readCpuTempC(): Float? {
        return try {
            val zones = File("/sys/class/thermal").listFiles { f ->
                f.isDirectory && f.name.startsWith("thermal_zone")
            } ?: return null

            var preferred: Float? = null
            var fallback: Float? = null
            for (z in zones) {
                val type = runCatching { File(z, "type").readText().trim().lowercase() }.getOrNull().orEmpty()
                if (type.contains("batt") || type.contains("chg") || type.contains("usb")) continue
                val raw = runCatching { File(z, "temp").readText().trim().toFloat() }.getOrNull() ?: continue
                val c = if (raw > 200f) raw / 1000f else raw
                if (c !in 10f..120f) continue
                if (type.contains("cpu") || type.contains("soc") || type.contains("tsens") || type.contains("big")) {
                    if (preferred == null || c > preferred) preferred = c
                } else if (fallback == null || c > fallback) {
                    fallback = c
                }
            }
            preferred ?: fallback
        } catch (_: Exception) {
            null
        }
    }

    private fun readMaxCurrentFreqMhz(cores: Int): Int? {
        return try {
            var maxKhz = 0L
            for (i in 0 until cores) {
                val f = File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
                val khz = runCatching { f.readText().trim().toLong() }.getOrNull() ?: continue
                if (khz > maxKhz) maxKhz = khz
            }
            if (maxKhz > 0L) (maxKhz / 1000L).toInt() else null
        } catch (_: Exception) {
            null
        }
    }

    private fun parseKb(line: String): Long {
        val parts = line.trim().split(Regex("\\s+"))
        return parts.getOrNull(1)?.toLongOrNull() ?: 0L
    }
}