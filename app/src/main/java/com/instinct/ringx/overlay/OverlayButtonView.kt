package com.instinct.ringx.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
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
import kotlin.math.hypot

interface OverlayTouchListener {
    fun onTap()
    fun onDoubleTap()
    fun onLongPress()
    fun onDragStart(rawX: Float, rawY: Float)
    fun onDrag(rawX: Float, rawY: Float)
    fun onDragEnd()
}

@SuppressLint("ViewConstructor")
class OverlayButtonView(context: Context) : View(context) {

    var listener: OverlayTouchListener? = null

    private val density = resources.displayMetrics.density
    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var button = ButtonConfig()
    private var ring = RingConfig(layers = emptyList())
    private var settings = SettingsData()
    private var customIcon: android.graphics.Bitmap? = null

    /** While true the view is being dragged: the button and its rings are one window, so we
     *  stop the extra animation frames and let the window move as a single unit. */
    var dragging: Boolean = false

    private var downRawX = 0f
    private var downRawY = 0f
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
        // The window is only as large as the button plus its decorative ring margin.
        val size = RingxRenderer.contentSizePx(button, ring, density, settings.ringOnButton)
            .toInt().coerceAtLeast(32)
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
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
            customIcon = customIcon,
            drawButtonBody = !button.hidden
        )
        val animated = settings.animationsEnabled && settings.ringOnButton && !dragging &&
            ring.layers.any { it.enabled && (it.rotationSpeed != 0f || it.pulse) }
        if (animated) postInvalidateOnAnimation()
    }

    /** Only the button's own area takes touches. Everything else in this window falls through. */
    private fun hitsButton(x: Float, y: Float): Boolean {
        if (button.hidden) return false
        val reach = buttonSizePx() / 2f + 6f * density
        return hypot(x - width / 2f, y - height / 2f) <= reach
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!hitsButton(event.x, event.y)) return false
                downRawX = event.rawX
                downRawY = event.rawY
                moved = false
                longPressFired = false
                listener?.onDragStart(event.rawX, event.rawY)
                handler.postDelayed(longPressRunnable, 480L)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!moved &&
                    (kotlin.math.abs(event.rawX - downRawX) > touchSlop ||
                        kotlin.math.abs(event.rawY - downRawY) > touchSlop)
                ) {
                    moved = true
                    handler.removeCallbacks(longPressRunnable)
                }
                if (moved && !button.locked) {
                    listener?.onDrag(event.rawX, event.rawY)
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
        return false
    }
}
