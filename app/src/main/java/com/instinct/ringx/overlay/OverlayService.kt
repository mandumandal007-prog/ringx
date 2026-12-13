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
import android.view.Choreographer
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.instinct.ringx.MainActivity
import com.instinct.ringx.R
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.ButtonShape
import com.instinct.ringx.data.LockAnchor
import com.instinct.ringx.data.OverlayPos
import com.instinct.ringx.data.Palette
import com.instinct.ringx.data.RingConfig
import com.instinct.ringx.data.RingxStore
import com.instinct.ringx.data.SettingsData
import com.instinct.ringx.data.TapAction
import com.instinct.ringx.render.RingxRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var store: RingxStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mainView: OverlayButtonView? = null
    private var mainParams: WindowManager.LayoutParams? = null
    private var lockView: OverlayButtonView? = null
    private var lockParams: WindowManager.LayoutParams? = null

    private var button = ButtonConfig()
    private var settings = SettingsData()
    private var screenWidth = 0
    private var screenHeight = 0

    private var mainStartX = 0
    private var mainStartY = 0
    private var mainDownRawX = 0f
    private var mainDownRawY = 0f

    private var pendingRawX = 0f
    private var pendingRawY = 0f
    private var hasPendingDrag = false

    private val dragFrameCallback = Choreographer.FrameCallback { applyPendingDrag() }

    override fun onCreate() {
        super.onCreate()
        store = RingxStore.get(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = resources.displayMetrics
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        createChannel()
        startForegroundSafely()

        scope.launch {
            store.button.collect { config ->
                button = config
                mainView?.applyButton(config)
                lockView?.applyButton(lockButtonConfig(config))
            }
        }
        scope.launch { store.ring.collect { ring -> mainView?.applyRing(ring) } }
        scope.launch {
            store.settings.collect { config ->
                settings = config
                mainView?.applySettings(config)
                lockView?.applySettings(config)
                syncLockButton()
                applyLockAnchor()
            }
        }
        scope.launch { attachMainButton(store.position.first()) }
        running.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_REFRESH -> refreshOverlays()
            ACTION_RESET_POSITION -> {
                val main = mainParams
                val mainViewRef = mainView
                if (main != null && mainViewRef != null) {
                    main.x = 0
                    main.y = (screenHeight * 0.42f).toInt()
                    runCatching { windowManager.updateViewLayout(mainViewRef, main) }
                    scope.launch { store.savePosition(OverlayPos(main.x, main.y)) }
                }
                applyLockAnchor()
            }
        }
        return START_STICKY
    }

    // ---------------------------------------------------------------- windows

    /**
     * One small window per button. WRAP_CONTENT in both directions, not focusable and not
     * touch modal, so a touch that is not on the button itself goes to whatever is underneath.
     */
    private fun overlayParams(x: Int, y: Int): WindowManager.LayoutParams {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = x
        params.y = y
        return params
    }

    private fun attachMainButton(saved: OverlayPos) {
        if (mainView != null) return
        val view = OverlayButtonView(this)
        view.listener = mainTouchListener
        view.applyButton(button)
        view.applySettings(settings)
        val params = overlayParams(
            if (saved.x >= 0) saved.x else 0,
            if (saved.y >= 0) saved.y else (screenHeight * 0.42f).toInt()
        )
        val added = runCatching { windowManager.addView(view, params) }
        if (added.isSuccess) {
            mainView = view
            mainParams = params
        } else {
            stopSelf()
        }
    }

    private fun syncLockButton() {
        if (settings.showLockButton && lockView == null) {
            scope.launch { attachLockButton(store.lockPosition.first()) }
        } else if (!settings.showLockButton && lockView != null) {
            val view = lockView
            if (view != null) runCatching { windowManager.removeView(view) }
            lockView = null
            lockParams = null
        }
    }

    private fun attachLockButton(saved: OverlayPos) {
        if (lockView != null) return
        val view = OverlayButtonView(this)
        view.listener = lockTouchListener
        view.applyButton(lockButtonConfig(button))
        view.applyRing(RingConfig(layers = emptyList()))
        view.applySettings(settings)
        val size = lockSizePx()
        val margin = (14 * resources.displayMetrics.density).toInt()
        val startX = when (settings.lockAnchor) {
            LockAnchor.TOP_START, LockAnchor.MIDDLE_START, LockAnchor.BOTTOM_START -> margin
            else -> (screenWidth - size - margin).coerceAtLeast(margin)
        }
        val startY = when (settings.lockAnchor) {
            LockAnchor.TOP_START, LockAnchor.TOP_END -> margin + statusBarHeightPx()
            LockAnchor.MIDDLE_START, LockAnchor.MIDDLE_END -> ((screenHeight - size) / 2).coerceAtLeast(margin)
            else -> (screenHeight - size - margin).coerceAtLeast(margin)
        }
        val params = overlayParams(startX, startY)
        val added = runCatching { windowManager.addView(view, params) }
        if (added.isSuccess) {
            lockView = view
            lockParams = params
        }
    }

    private fun statusBarHeightPx(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else (24 * resources.displayMetrics.density).toInt()
    }

    private fun lockSizePx(): Int = RingxRenderer.contentSizePx(
        lockButtonConfig(button),
        RingConfig(layers = emptyList()),
        resources.displayMetrics.density,
        false
    ).toInt()

    /** The lock button keeps a fixed place chosen in RINGX settings; it never drags. */
    private fun applyLockAnchor() {
        val view = lockView ?: return
        val params = lockParams ?: return
        val size = lockSizePx()
        val margin = (14 * resources.displayMetrics.density).toInt()
        params.x = when (settings.lockAnchor) {
            LockAnchor.TOP_START, LockAnchor.MIDDLE_START, LockAnchor.BOTTOM_START -> margin
            else -> (screenWidth - size - margin).coerceAtLeast(margin)
        }
        params.y = when (settings.lockAnchor) {
            LockAnchor.TOP_START, LockAnchor.TOP_END -> margin + statusBarHeightPx()
            LockAnchor.MIDDLE_START, LockAnchor.MIDDLE_END -> ((screenHeight - size) / 2).coerceAtLeast(margin)
            else -> (screenHeight - size - margin).coerceAtLeast(margin)
        }
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun toggleHidden() {
        scope.launch {
            val current = store.buttonNow()
            store.saveButton(current.copy(hidden = !current.hidden))
        }
    }

    private fun lockButtonConfig(base: ButtonConfig): ButtonConfig = ButtonConfig(
        sizeDp = 44,
        shape = ButtonShape.CIRCLE,
        opacity = 0.96f,
        borderWidthDp = 2,
        borderColor = if (base.hidden) Palette.AMBER else Palette.GREEN,
        glowDp = 8,
        shadowDp = 4,
        icon = if (base.hidden) "lock" else "unlock",
        iconColor = if (base.hidden) Palette.AMBER else Palette.GREEN,
        bgColor = 0xFF101A2C.toInt(),
        snapToEdge = false,
        locked = false
    )

    // ---------------------------------------------------------------- gestures

    private val mainTouchListener = object : OverlayTouchListener {
        override fun onTap() {
            when (settings.tapAction) {
                TapAction.OPEN_APP -> openApp()
                TapAction.TOGGLE_LOCK -> toggleLock()
                TapAction.NOTHING -> Unit
            }
        }

        override fun onDoubleTap() = toggleLock()

        override fun onLongPress() {
            scope.launch {
                val current = store.settingsNow()
                store.saveSettings(current.copy(ringOnButton = !current.ringOnButton))
            }
        }

        override fun onDragStart(rawX: Float, rawY: Float) {
            val params = mainParams ?: return
            mainStartX = params.x
            mainStartY = params.y
            mainDownRawX = rawX
            mainDownRawY = rawY
            pendingRawX = rawX
            pendingRawY = rawY
            mainView?.dragging = true
        }

        override fun onDrag(rawX: Float, rawY: Float) {
            // Coalesce all finger moves of one frame into a single window move, so the button
            // and the rings inside the same window can never be drawn at different positions.
            pendingRawX = rawX
            pendingRawY = rawY
            if (!hasPendingDrag) {
                hasPendingDrag = true
                Choreographer.getInstance().postFrameCallback(dragFrameCallback)
            }
        }

        override fun onDragEnd() {
            Choreographer.getInstance().removeFrameCallback(dragFrameCallback)
            hasPendingDrag = false
            mainView?.dragging = false
            finishDrag(mainView, mainParams, button.sizeDp, settings.snapToEdge) { pos ->
                store.savePosition(pos)
            }
        }
    }

    private val lockTouchListener = object : OverlayTouchListener {
        override fun onTap() = toggleHidden()
        override fun onDoubleTap() = toggleHidden()
        override fun onLongPress() = Unit

        override fun onDragStart(rawX: Float, rawY: Float) = Unit
        override fun onDrag(rawX: Float, rawY: Float) = Unit
        override fun onDragEnd() = Unit
    }

    /** Applies the newest finger position once per display frame. */
    private fun applyPendingDrag() {
        hasPendingDrag = false
        val params = mainParams ?: return
        val view = mainView ?: return
        val multiplier = dragMultiplier()
        params.x = mainStartX + ((pendingRawX - mainDownRawX) * multiplier).toInt()
        params.y = mainStartY + ((pendingRawY - mainDownRawY) * multiplier).toInt()
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun finishDrag(
        view: View?,
        params: WindowManager.LayoutParams?,
        buttonSizeDp: Int,
        allowSnap: Boolean,
        save: suspend (OverlayPos) -> Unit
    ) {
        if (view == null || params == null) return
        val density = resources.displayMetrics.density
        val buttonPx: Float = buttonSizeDp * density
        val pad: Int = ((view.width - buttonPx) / 2f).toInt().coerceAtLeast(0)
        if (allowSnap && settings.snapToEdge) {
            val centerX = params.x + view.width / 2
            params.x = if (centerX < screenWidth / 2) {
                -pad
            } else {
                (screenWidth - buttonPx).toInt() - pad
            }
        }
        val minX = -pad
        val maxX = (screenWidth - buttonPx).toInt() - pad
        val minY = -pad
        val maxY = (screenHeight - buttonPx).toInt() - pad
        params.x = params.x.coerceIn(minX, maxX.coerceAtLeast(minX))
        params.y = params.y.coerceIn(minY, maxY.coerceAtLeast(minY))
        runCatching { windowManager.updateViewLayout(view, params) }
        val finalX = params.x
        val finalY = params.y
        scope.launch { save(OverlayPos(finalX, finalY)) }
    }

    /**
     * How far the button travels for the same finger movement. 1x is one to one,
     * 4x moves four times as far. Precise mode pins it to 1x for pixel level placement.
     */
    private fun dragMultiplier(): Float {
        if (settings.preciseDrag) return 1f
        return settings.dragSpeed.coerceIn(1f, 4f)
    }

    private fun refreshOverlays() {
        if (mainView == null) {
            scope.launch { attachMainButton(store.position.first()) }
        }
        if (settings.showLockButton && lockView == null) {
            scope.launch { attachLockButton(store.lockPosition.first()) }
        }
    }

    private fun toggleLock() {
        scope.launch {
            val current = store.buttonNow()
            store.saveButton(current.copy(locked = !current.locked))
        }
    }

    private fun openApp() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
    }

    // ---------------------------------------------------------------- notification

    private fun startForegroundSafely() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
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

    override fun onDestroy() {
        running.value = false
        scope.cancel()
        mainView?.let { runCatching { windowManager.removeView(it) } }
        lockView?.let { runCatching { windowManager.removeView(it) } }
        mainView = null
        lockView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "ringx_overlay"
        const val NOTIFICATION_ID = 42
        const val ACTION_STOP = "com.instinct.ringx.STOP_OVERLAY"
        const val ACTION_RESET_POSITION = "com.instinct.ringx.RESET_POSITION"
        const val ACTION_REFRESH = "com.instinct.ringx.REFRESH_OVERLAY"

        val running = MutableStateFlow(false)

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, OverlayService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }

        fun refresh(context: Context) {
            if (!running.value) return
            val intent = Intent(context, OverlayService::class.java).setAction(ACTION_REFRESH)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun resetPosition(context: Context) {
            val intent = Intent(context, OverlayService::class.java).setAction(ACTION_RESET_POSITION)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }
    }
}
