package com.instinct.ringx.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.SweepGradient
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.ButtonShape
import com.instinct.ringx.data.RingConfig
import com.instinct.ringx.data.RingLayer
import com.instinct.ringx.data.RingStyle
import com.instinct.ringx.data.SettingsData
import kotlin.math.cos
import kotlin.math.sin

/**
 * Single source of truth for drawing the RINGX floating button and its ring layers.
 * Used by both the WindowManager overlay view and the in-app Compose previews,
 * so what the preview shows is what the overlay draws.
 */
object RingxRenderer {

    fun ringExtentPx(button: ButtonConfig, ring: RingConfig, density: Float, ringsOn: Boolean): Float {
        var max = button.glowDp.toFloat()
        if (ringsOn) {
            for (layer in ring.layers) {
                if (!layer.enabled) continue
                val e = layer.gapDp + layer.thicknessDp + layer.glow + 2f
                if (e > max) max = e
            }
        }
        return max * density
    }

    fun contentSizePx(button: ButtonConfig, ring: RingConfig, density: Float, ringsOn: Boolean): Float {
        return button.sizeDp * density + 2f * ringExtentPx(button, ring, density, ringsOn)
    }

    fun draw(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        buttonSizePx: Float,
        button: ButtonConfig,
        ring: RingConfig,
        settings: SettingsData,
        timeMs: Long,
        density: Float,
        customIcon: Bitmap? = null,
        drawButtonBody: Boolean = true
    ) {
        val seconds = timeMs / 1000f
        val radius = buttonSizePx / 2f
        if (settings.ringOnButton) {
            ring.layers.forEach { layer ->
                if (layer.enabled) drawRingLayer(canvas, cx, cy, radius, layer, ring.speedScale * settings.ringSpeedScale, seconds, density, settings.animationsEnabled)
            }
        }
        if (drawButtonBody) {
            drawButton(canvas, cx, cy, buttonSizePx, button, density, customIcon)
        }
    }

    private fun drawRingLayer(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        buttonRadius: Float,
        layer: RingLayer,
        speedScale: Float,
        seconds: Float,
        density: Float,
        animations: Boolean
    ) {
        val thickness = layer.thicknessDp * density
        val baseRadius = buttonRadius + layer.gapDp * density + thickness / 2f
        val angle = if (animations) seconds * layer.rotationSpeed * speedScale else 0f
        var radius = baseRadius
        if (layer.pulse && animations) {
            radius += (sin((seconds * 2f * Math.PI).toDouble()).toFloat() * thickness * 1.6f)
        }
        val alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = thickness
        paint.strokeCap = Paint.Cap.ROUND

        when (layer.style) {
            RingStyle.SOLID -> {
                paint.color = layer.color1
                paint.alpha = alpha
                canvas.drawCircle(cx, cy, radius, paint)
            }
            RingStyle.DASHED -> {
                paint.color = layer.color1
                paint.alpha = alpha
                paint.pathEffect = DashPathEffect(floatArrayOf(layer.dashOn * density, layer.dashOff * density), angle * density)
                canvas.drawCircle(cx, cy, radius, paint)
            }
            RingStyle.DOTTED -> {
                paint.color = layer.color1
                paint.alpha = alpha
                val dot = thickness * 0.35f
                paint.pathEffect = DashPathEffect(floatArrayOf(dot, layer.dashOff * density), angle * density)
                canvas.drawCircle(cx, cy, radius, paint)
            }
            RingStyle.NEON -> {
                val steps = 6
                for (i in steps downTo 1) {
                    paint.strokeWidth = thickness + i * 2.2f * density
                    paint.color = layer.color1
                    paint.alpha = (alpha * 0.10f).toInt().coerceAtLeast(1)
                    canvas.drawCircle(cx, cy, radius, paint)
                }
                paint.strokeWidth = thickness
                paint.color = layer.color1
                paint.alpha = alpha
                canvas.drawCircle(cx, cy, radius, paint)
                paint.strokeWidth = thickness * 0.35f
                paint.color = Color.WHITE
                paint.alpha = (alpha * 0.75f).toInt()
                canvas.drawCircle(cx, cy, radius, paint)
            }
            RingStyle.GRADIENT -> {
                val matrix = Matrix()
                matrix.setRotate(angle, cx, cy)
                val shader = SweepGradient(cx, cy, intArrayOf(layer.color1, layer.color2, layer.color1), floatArrayOf(0f, 0.5f, 1f))
                shader.setLocalMatrix(matrix)
                paint.shader = shader
                paint.alpha = alpha
                canvas.drawCircle(cx, cy, radius, paint)
                paint.shader = null
            }
            RingStyle.PULSE -> {
                val glowSteps = 5
                for (i in glowSteps downTo 1) {
                    paint.strokeWidth = thickness + i * 2f * density
                    paint.color = layer.color1
                    paint.alpha = (alpha * 0.12f).toInt().coerceAtLeast(1)
                    canvas.drawCircle(cx, cy, radius, paint)
                }
                paint.strokeWidth = thickness
                paint.color = layer.color1
                paint.alpha = alpha
                canvas.drawCircle(cx, cy, radius, paint)
            }
        }
    }

    private fun drawButton(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        sizePx: Float,
        button: ButtonConfig,
        density: Float,
        customIcon: Bitmap?
    ) {
        val half = sizePx / 2f
        val alpha = (button.opacity.coerceIn(0.1f, 1f) * 255f).toInt()
        val path = shapePath(button.shape, cx, cy, sizePx, button.cornerDp * density, button.sides)

        // soft shadow under the button
        if (button.shadowDp > 0) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            shadowPaint.style = Paint.Style.FILL
            shadowPaint.color = Color.BLACK
            val steps = 4
            for (i in steps downTo 1) {
                val grow = i * button.shadowDp * density * 0.35f
                shadowPaint.alpha = (14f * (steps - i + 1)).toInt().coerceAtMost(60)
                val shadowPath = shapePath(button.shape, cx, cy + button.shadowDp * density * 0.35f, sizePx + grow, button.cornerDp * density + grow / 2f, button.sides)
                canvas.drawPath(shadowPath, shadowPaint)
            }
        }

        // glow halo
        if (button.glowDp > 0) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            glowPaint.style = Paint.Style.FILL
            glowPaint.color = button.borderColor
            val steps = 7
            for (i in steps downTo 1) {
                glowPaint.alpha = (10f * (steps - i + 1)).toInt().coerceAtMost(70)
                val glowPath = shapePath(button.shape, cx, cy, sizePx + i * button.glowDp * density * 0.28f, button.cornerDp * density + i * 2f, button.sides)
                canvas.drawPath(glowPath, glowPaint)
            }
        }

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        bodyPaint.style = Paint.Style.FILL
        bodyPaint.color = button.bgColor
        bodyPaint.alpha = alpha
        canvas.drawPath(path, bodyPaint)

        if (button.borderWidthDp > 0) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            borderPaint.style = Paint.Style.STROKE
            borderPaint.strokeWidth = button.borderWidthDp * density
            borderPaint.color = button.borderColor
            borderPaint.alpha = alpha
            canvas.drawPath(path, borderPaint)
        }

        // icon, clipped to the button shape
        val iconRect = RectF(cx - half * 0.46f, cy - half * 0.46f, cx + half * 0.46f, cy + half * 0.46f)
        if (button.icon == "custom" && customIcon != null) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.alpha = alpha
            canvas.save()
            canvas.rotate(button.rotationDeg.toFloat(), cx, cy)
            canvas.clipPath(path)
            canvas.drawBitmap(customIcon, null, iconRect, paint)
            canvas.restore()
            return
        }
        val (iconPath, stroke) = iconPath(button.icon, iconRect)
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        iconPaint.color = button.iconColor
        iconPaint.alpha = alpha
        if (stroke) {
            iconPaint.style = Paint.Style.STROKE
            iconPaint.strokeWidth = (iconRect.width() * 0.14f).coerceAtLeast(2f)
            iconPaint.strokeCap = Paint.Cap.ROUND
            iconPaint.strokeJoin = Paint.Join.ROUND
        } else {
            iconPaint.style = Paint.Style.FILL
        }
        canvas.save()
        canvas.rotate(button.rotationDeg.toFloat(), cx, cy)
        canvas.clipPath(path)
        canvas.drawPath(iconPath, iconPaint)
        canvas.restore()
    }

    fun shapePath(shape: ButtonShape, cx: Float, cy: Float, size: Float, corner: Float, sides: Int): Path {
        val path = Path()
        val half = size / 2f
        when (shape) {
            ButtonShape.CIRCLE -> path.addCircle(cx, cy, half, Path.Direction.CW)
            ButtonShape.SQUARE -> path.addRect(cx - half, cy - half, cx + half, cy + half, Path.Direction.CW)
            ButtonShape.ROUNDED -> path.addRoundRect(
                RectF(cx - half, cy - half, cx + half, cy + half),
                corner.coerceIn(0f, half),
                corner.coerceIn(0f, half),
                Path.Direction.CW
            )
            ButtonShape.CUSTOM -> {
                val n = sides.coerceIn(3, 12)
                val start = (-90f) * Math.PI.toFloat() / 180f
                for (i in 0 until n) {
                    val a = start + i * (2f * Math.PI.toFloat() / n)
                    val x = cx + half * cos(a)
                    val y = cy + half * sin(a)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
        }
        return path
    }

    private fun iconPath(name: String, r: RectF): Pair<Path, Boolean> {
        val path = Path()
        val w = r.width()
        val h = r.height()
        fun px(v: Float) = r.left + w * v
        fun py(v: Float) = r.top + h * v
        when (name) {
            "dot" -> {
                path.addCircle(r.centerX(), r.centerY(), w * 0.34f, Path.Direction.CW)
                return path to false
            }
            "ring" -> {
                path.addCircle(r.centerX(), r.centerY(), w * 0.40f, Path.Direction.CW)
                return path to true
            }
            "star" -> {
                val cx = r.centerX()
                val cy = r.centerY()
                val outer = w * 0.48f
                val inner = outer * 0.45f
                for (i in 0 until 10) {
                    val a = (-90f + i * 36f) * Math.PI.toFloat() / 180f
                    val rad = if (i % 2 == 0) outer else inner
                    val x = cx + rad * cos(a)
                    val y = cy + rad * sin(a)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                return path to false
            }
            "bolt" -> {
                path.moveTo(px(0.58f), py(0.02f))
                path.lineTo(px(0.20f), py(0.56f))
                path.lineTo(px(0.46f), py(0.56f))
                path.lineTo(px(0.38f), py(0.98f))
                path.lineTo(px(0.80f), py(0.42f))
                path.lineTo(px(0.52f), py(0.42f))
                path.close()
                return path to false
            }
            "heart" -> {
                path.moveTo(r.centerX(), py(0.90f))
                path.cubicTo(px(-0.15f), py(0.52f), px(0.16f), py(-0.05f), px(0.50f), py(0.28f))
                path.cubicTo(px(0.84f), py(-0.05f), px(1.15f), py(0.52f), px(0.50f), py(0.90f))
                path.close()
                return path to false
            }
            "play" -> {
                path.moveTo(px(0.28f), py(0.10f))
                path.lineTo(px(0.86f), py(0.50f))
                path.lineTo(px(0.28f), py(0.90f))
                path.close()
                return path to false
            }
            "mic" -> {
                path.addRoundRect(RectF(px(0.34f), py(0.04f), px(0.66f), py(0.60f)), w * 0.16f, w * 0.16f, Path.Direction.CW)
                path.addArc(RectF(px(0.20f), py(0.30f), px(0.80f), py(0.82f)), 0f, 180f)
                path.moveTo(px(0.50f), py(0.82f))
                path.lineTo(px(0.50f), py(0.96f))
                return path to true
            }
            "gear" -> {
                path.addCircle(r.centerX(), r.centerY(), w * 0.30f, Path.Direction.CW)
                for (i in 0 until 8) {
                    val a = i * 45f * Math.PI.toFloat() / 180f
                    val cx = r.centerX() + w * 0.40f * cos(a)
                    val cy = r.centerY() + w * 0.40f * sin(a)
                    val tooth = RectF(cx - w * 0.09f, cy - w * 0.09f, cx + w * 0.09f, cy + w * 0.09f)
                    path.addRect(tooth, Path.Direction.CW)
                }
                return path to true
            }
            "plus" -> {
                path.addRect(RectF(px(0.44f), py(0.08f), px(0.56f), py(0.92f)), Path.Direction.CW)
                path.addRect(RectF(px(0.08f), py(0.44f), px(0.92f), py(0.56f)), Path.Direction.CW)
                return path to false
            }
            "eye" -> {
                path.addOval(RectF(px(0.04f), py(0.22f), px(0.96f), py(0.78f)), Path.Direction.CW)
                path.addCircle(r.centerX(), r.centerY(), w * 0.14f, Path.Direction.CW)
                return path to true
            }
            "lock" -> {
                path.addRoundRect(RectF(px(0.22f), py(0.46f), px(0.78f), py(0.94f)), w * 0.10f, w * 0.10f, Path.Direction.CW)
                path.moveTo(px(0.34f), py(0.46f))
                path.lineTo(px(0.34f), py(0.30f))
                path.quadTo(px(0.50f), py(0.04f), px(0.66f), py(0.30f))
                path.lineTo(px(0.66f), py(0.46f))
                return path to true
            }
            "unlock" -> {
                path.addRoundRect(RectF(px(0.22f), py(0.46f), px(0.78f), py(0.94f)), w * 0.10f, w * 0.10f, Path.Direction.CW)
                path.moveTo(px(0.34f), py(0.46f))
                path.lineTo(px(0.34f), py(0.30f))
                path.quadTo(px(0.50f), py(0.04f), px(0.74f), py(0.30f))
                return path to true
            }
            "arrow" -> {
                path.moveTo(px(0.50f), py(0.04f))
                path.lineTo(px(0.92f), py(0.52f))
                path.lineTo(px(0.64f), py(0.52f))
                path.lineTo(px(0.64f), py(0.96f))
                path.lineTo(px(0.36f), py(0.96f))
                path.lineTo(px(0.36f), py(0.52f))
                path.lineTo(px(0.08f), py(0.52f))
                path.close()
                return path to false
            }
            else -> {
                path.addCircle(r.centerX(), r.centerY(), w * 0.40f, Path.Direction.CW)
                return path to true
            }
        }
    }
}
