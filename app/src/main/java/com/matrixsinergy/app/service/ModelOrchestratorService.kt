package com.matrixsinergy.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.matrixsinergy.app.R
import com.matrixsinergy.app.engine.EngineHolder
import com.matrixsinergy.app.engine.EngineState
import com.matrixsinergy.app.engine.NativeEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Servicio de persistencia nativo (ForegroundService + PARTIAL_WAKE_LOCK):
 *  - Mantiene prioridad alta de proceso Android sin permisos invasivos
 *  - Adquiere WakeLock de CPU solo mientras carga o genera texto
 *  - Conserva el modelo montado como un juego: nunca auto-descarga en onTrimMemory ni por inactividad;
 *    el usuario decide manualmente cuándo usar Reposo (Nivel 1) o Cold Sleep (Nivel 2).
 */
class ModelOrchestratorService : Service() {

    companion object {
        const val CHANNEL_ID = "matrix_engine_channel"
        const val NOTIF_ID = 1001
        const val ACTION_STOP_GEN = "com.matrixsinergy.app.ACTION_STOP_GEN"
        const val ACTION_COLD_SLEEP = "com.matrixsinergy.app.ACTION_COLD_SLEEP"
    }

    inner class LocalBinder : Binder() {
        fun getService(): ModelOrchestratorService = this@ModelOrchestratorService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var watchdogJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    @Volatile
    private var lastActivityMs: Long = System.currentTimeMillis()

    val engine: NativeEngine
        get() = EngineHolder.get(applicationContext)

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(
                this,
                NOTIF_ID,
                buildNotification("Asset Engine listo · Nivel 2"),
                fgsType
            )
        } catch (_: Exception) {
        }
        serviceScope.launch(Dispatchers.IO) {
            EngineHolder.get(applicationContext)
        }
        startWatchdog()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_GEN -> {
                engine.cancel()
                releaseWakeLock()
            }
            ACTION_COLD_SLEEP -> {
                engine.unloadCold()
                releaseWakeLock()
                EngineHolder.activeModelFlow.value = null
                EngineHolder.engineStateFlow.value = EngineState.COLD_UNLOADED
                EngineHolder.statusBannerFlow.value = "Modelo descargado · Nivel 2 (Frío)"
                updateNotification("Modelo descargado · Nivel 2 (Frío)")
            }
        }
        return START_STICKY
    }

    fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MatrixSinergy::AssetEngine")
                    .apply { setReferenceCounted(false) }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(15 * 60 * 1000L) // max 15 min por turno
            }
        } catch (_: Exception) {
        }
    }

    fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    fun touchActivity(statusText: String? = null) {
        lastActivityMs = System.currentTimeMillis()
        if (statusText != null) updateNotification(statusText)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Persistencia tipo juego: nunca llamamos unloadCold() ni sleepIdle() automaticamente.
        // Los pesos mmap son file-backed (ANON bajo); el kernel ya reclama PageCache limpio
        // bajo presion sin romper la sesion ni perder el modelo montado.
        Log.i("MatrixService", "onTrimMemory level=$level state=${engine.getState().name} (modelo conservado)")
    }

    override fun onDestroy() {
        watchdogJob?.cancel()
        releaseWakeLock()
        engine.unloadCold()
        EngineHolder.activeModelFlow.value = null
        EngineHolder.engineStateFlow.value = EngineState.COLD_UNLOADED
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = null
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "MatrixSinergy Motor Asset",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(ch)
        }
    }

    fun updateNotification(text: String) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, buildNotification(text))
        } catch (_: SecurityException) {
        }
    }

    private fun buildNotification(text: String): Notification {
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, ModelOrchestratorService::class.java).setAction(ACTION_STOP_GEN),
            piFlags
        )
        val sleepIntent = PendingIntent.getService(
            this, 2,
            Intent(this, ModelOrchestratorService::class.java).setAction(ACTION_COLD_SLEEP),
            piFlags
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_matrix)
            .setContentTitle("MatrixSinergy Asset Engine")
            .setContentText(text)
            .setOngoing(true)
            .addAction(0, "Detener", stopIntent)
            .addAction(0, "Cold Sleep", sleepIntent)
            .build()
    }
}
