package com.instinct.ringx.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.instinct.ringx.MainActivity
import com.instinct.ringx.R
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.OverlayPos
import com.instinct.ringx.data.RingxStore
import com.instinct.ringx.data.SettingsData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class OverlayService : Service(), OverlayButtonView.Listener {

    private lateinit var windowManager: WindowManager
    private lateinit var store: RingxStore
    private var view: OverlayButtonView? = null
    private var params: WindowManager.LayoutParams? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var button = ButtonConfig()
    private var settings = SettingsData()
    private var screenWidth = 0

    override fun onCreate() {
        super.onCreate()
        store = RingxStore.get(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        screenWidth = resources.displayMetrics.widthPixels
        createChannel()
        startForegroundSafely()

        scope.launch { store.button.collect { config -> button = config; view?.applyButton(config) } }
        scope.launch { store.ring.collect { ring -> view?.applyRing(ring) } }
        scope.launch { store.settings.collect { s -> settings = s; view?.applySettings(s) } }
        scope.launch {
            val saved = store.position.first()
            attachOverlay(saved)
        }
        running.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RESET_POSITION -> {
                scope.launch {
                    val p = params ?: return@launch
                    p.x = 0
                    p.y = (resources.displayMetrics.heightPixels * 0.42f).toInt()
                    params = p
                    view?.let { windowManager.updateViewLayout(it, p) }
                    store.savePosition(OverlayPos(p.x, p.y))
                }
            }
        }
        return START_STICKY
    }

    private fun startForegroundSafely() {
        val notification = buildNotification()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun createChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        channel.description = getString(R.string.overlay_channel_desc)
        channel.setShowBadge(false)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_ringx)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText(getString(R.string.overlay_notif_text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(open)
            .addAction(0, getString(R.string.overlay_notif_stop), stop)
            .build()
    }

    private fun attachOverlay(saved: OverlayPos) {
        if (view != null) return
        val overlay = OverlayButtonView(this)
        overlay.listener = this
        overlay.applyButton(button)
        overlay.applySettings(settings)
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = if (saved.x >= 0) saved.x else 0
        lp.y = if (saved.y >= 0) saved.y else (resources.displayMetrics.heightPixels * 0.42f).toInt()
        params = lp
        try {
            windowManager.addView(overlay, lp)
            view = overlay
        } catch (t: Throwable) {
            stopSelf()
        }
    }

    override fun onTap() {
        val open = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(open)
    }

    override fun onDoubleTap() {
        scope.launch {
            val current = store.buttonNow()
            store.saveButton(current.copy(locked = !current.locked))
        }
    }

    override fun onLongPress() {
        scope.launch {
            val current = store.settingsNow()
            store.saveSettings(current.copy(ringOnButton = !current.ringOnButton))
        }
    }

    override fun onDragBy(dx: Int, dy: Int) {
        val p = params ?: return
        val overlay = view ?: return
        p.x += dx
        p.y += dy
        windowManager.updateViewLayout(overlay, p)
        params = p
    }

    override fun onDragEnd() {
        val p = params ?: return
        val overlay = view ?: return
        val width = overlay.width
        if (settings.snapToEdge || button.snapToEdge) {
            val half = screenWidth / 2
            p.x = if (p.x + width / 2 < half) 0 else (screenWidth - width).coerceAtLeast(0)
        }
        p.x = p.x.coerceIn(-width / 3, (screenWidth - width * 2 / 3).coerceAtLeast(0))
        val maxY = resources.displayMetrics.heightPixels - overlay.height / 2
        p.y = p.y.coerceIn(-overlay.height / 3, maxY)
        windowManager.updateViewLayout(overlay, p)
        params = p
        scope.launch { store.savePosition(OverlayPos(p.x, p.y)) }
    }

    override fun onDestroy() {
        running.value = false
        scope.cancel()
        view?.let { runCatching { windowManager.removeView(it) } }
        view = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "ringx_overlay"
        const val NOTIFICATION_ID = 42
        const val ACTION_STOP = "com.instinct.ringx.STOP_OVERLAY"
        const val ACTION_RESET_POSITION = "com.instinct.ringx.RESET_POSITION"

        val running = MutableStateFlow(false)

        fun start(context: Context) {
            val intent = Intent(context, OverlayService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }

        fun resetPosition(context: Context) {
            val intent = Intent(context, OverlayService::class.java).setAction(ACTION_RESET_POSITION)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }
    }
}
