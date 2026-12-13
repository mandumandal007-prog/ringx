package com.instinct.ringx.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.RingConfig
import com.instinct.ringx.data.SettingsData
import com.instinct.ringx.render.IconStore
import com.instinct.ringx.render.RingxRenderer
import kotlin.math.abs
import kotlin.math.hypot

@SuppressLint("ViewConstructor")
class OverlayButtonView(context: Context) : View(context) {

    interface Listener {
        fun onTap()
        fun onDoubleTap()
        fun onLongPress()
        fun onDragBy(dx: Int, dy: Int)
        fun onDragEnd()
    }

    var listener: Listener? = null

    private val density = resources.displayMetrics.density
    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var button = ButtonConfig()
    private var customIcon: android.graphics.Bitmap? = null
    private var ring = RingConfig()
    private var settings = SettingsData()

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var moved = false
    private var longPressFired = false
    private var lastTapAt = 0L
    private val startedAt = SystemClock.uptimeMillis()

    private val longPressRunnable = Runnable {
        longPressFired = true
        if (settings.haptics) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        listener?.onLongPress()
    }

    fun applyButton(config: ButtonConfig) {
        button = config
        customIcon = IconStore.load(config.customIconPath)
        requestLayout()
        invalidate()
    }

    fun applyRing(config: RingConfig) {
        ring = config
        requestLayout()
        invalidate()
    }

    fun applySettings(config: SettingsData) {
        settings = config
        requestLayout()
        invalidate()
    }

    private fun buttonSizePx(): Float = button.sizeDp * density

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = RingxRenderer.contentSizePx(button, ring, density, settings.ringOnButton)
            .toInt().coerceAtLeast(48)
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val time = if (settings.animationsEnabled) SystemClock.uptimeMillis() - startedAt else 0L
        RingxRenderer.draw(
            canvas = canvas,
            cx = width / 2f,
            cy = height / 2f,
            buttonSizePx = buttonSizePx(),
            button = button,
            ring = ring,
            settings = settings,
            timeMs = time,
            density = density,
            customIcon = customIcon
        )
        val animated = settings.animationsEnabled && settings.ringOnButton &&
            ring.layers.any { it.enabled && (it.rotationSpeed != 0f || it.pulse) }
        if (animated) postInvalidateOnAnimation()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val dist = hypot(event.x - width / 2f, event.y - height / 2f)
                val reach = buttonSizePx() / 2f + RingxRenderer.ringExtentPx(button, ring, density, settings.ringOnButton)
                if (dist > reach) return false
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                moved = false
                longPressFired = false
                handler.postDelayed(longPressRunnable, 480L)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!button.locked) {
                    val dx = event.rawX - lastRawX
                    val dy = event.rawY - lastRawY
                    if (abs(event.rawX - downRawX) > touchSlop || abs(event.rawY - downRawY) > touchSlop) {
                        moved = true
                        handler.removeCallbacks(longPressRunnable)
                    }
                    if (moved && (abs(dx) > 0.5f || abs(dy) > 0.5f)) {
                        lastRawX = event.rawX
                        lastRawY = event.rawY
                        listener?.onDragBy(dx.toInt(), dy.toInt())
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                if (!moved && !longPressFired) {
                    val now = SystemClock.uptimeMillis()
                    if (settings.haptics) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    if (now - lastTapAt < 320L) {
                        lastTapAt = 0L
                        listener?.onDoubleTap()
                    } else {
                        lastTapAt = now
                        listener?.onTap()
                    }
                } else if (moved) {
                    listener?.onDragEnd()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (moved) listener?.onDragEnd()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
