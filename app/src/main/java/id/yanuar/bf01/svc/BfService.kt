package id.yanuar.bf01.svc

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/** Foreground service tipe connectedDevice: memegang koneksi BLE + server xiaozhi. */
class BfService : Service() {
    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop_find") { Hub.get(this).findPhone.stop(); return START_STICKY }
        val hub = Hub.get(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, "BF-01 connection", NotificationManager.IMPORTANCE_LOW))
        val n: Notification = NotificationCompat.Builder(this, CH).setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("BF-01").setContentText("Keeping the connection to BF").setOngoing(true)
            .addAction(0, "Disconnect", PendingIntent.getService(this, 2, Intent(this, BfService::class.java).setAction(ACTION_OFF),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()
        // Android 14+ throws SecurityException / MissingForegroundServiceTypeException if the
        // type or runtime prerequisite is not met; catching keeps the UI process alive.
        val becameForeground = runCatching {
            ServiceCompat.startForeground(this, 1, n,
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE else 0)
        }.onFailure { Log.w(TAG, "startForeground failed: ${it.message}") }.isSuccess
        if (!becameForeground) { stopSelf(); return START_NOT_STICKY }
        // startForeground wajib dipanggil dulu (aturan startForegroundService), baru berhenti kalau diputus.
        if (intent?.action == ACTION_OFF) { hub.disconnectAll(); return START_NOT_STICKY }
        if (!hub.prefs.linkEnabled) { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE); stopSelf(); return START_NOT_STICKY }
        runCatching { hub.start() }.onFailure { Log.w(TAG, "hub start failed: ${it.message}") }
        UpdateCheckWorker.schedule(this)
        return START_STICKY
    }

    companion object {
        const val CH = "bf"
        const val ACTION_OFF = "link_off"
        private const val TAG = "BfService"

        /** BLE runtime perms required before we start the connectedDevice foreground service. */
        fun hasBleRuntimePermission(ctx: Context): Boolean {
            fun ok(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
            return if (Build.VERSION.SDK_INT >= 31) ok(Manifest.permission.BLUETOOTH_CONNECT) && ok(Manifest.permission.BLUETOOTH_SCAN)
            else ok(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        /**
         * Start the BLE foreground service without crashing the app.
         * startForegroundService from a permission-result callback (or the background) can throw
         * ForegroundServiceStartNotAllowedException / SecurityException on Android 14+ Samsung.
         */
        fun start(ctx: Context, onboarded: Boolean = true) {
            if (!onboarded) return
            if (!hasBleRuntimePermission(ctx)) return
            val i = Intent(ctx, BfService::class.java)
            try {
                ContextCompat.startForegroundService(ctx, i)
            } catch (e: SecurityException) {
                Log.w(TAG, "startForegroundService not permitted: ${e.message}")
                fallbackStart(ctx, i)
            } catch (e: IllegalStateException) {
                // includes ForegroundServiceStartNotAllowedException (API 31+)
                Log.w(TAG, "startForegroundService not allowed now: ${e.message}")
                fallbackStart(ctx, i)
            }
        }

        private fun fallbackStart(ctx: Context, i: Intent) {
            if (ctx is Activity) runCatching { ctx.startService(i) }
                .onFailure { Log.w(TAG, "startService fallback failed: ${it.message}") }
        }
    }
}
