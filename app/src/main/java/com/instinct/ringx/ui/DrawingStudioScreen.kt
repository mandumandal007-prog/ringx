package com.instinct.ringx.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.Palette
import com.instinct.ringx.data.SettingsData
import com.instinct.ringx.render.IconStore

data class DrawStroke(val points: List<Offset>, val color: Int, val width: Float)

@Composable
fun DrawingStudioScreen(
    settings: SettingsData,
    onUseAsIcon: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var drawVersion by remember { mutableIntStateOf(0) }
    var current by remember { mutableStateOf<DrawStroke?>(null) }
    var brushColor by remember { mutableIntStateOf(Palette.CYAN) }
    var brushWidth by remember { mutableStateOf(10f) }
    var erasing by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var savedMessage by remember { mutableStateOf("") }

    val drawColor = if (erasing) 0xFF0B1020.toInt() else brushColor

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 32.dp)
    ) {
        ScreenHeader(title = "Drawing Studio", subtitle = "Draw an icon for your button", onBack = onBack)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0B1020))
                .border(1.dp, Color(0xFF223052), RoundedCornerShape(20.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(drawColor, brushWidth) {
                        detectDragGestures(
                            onDragStart = { start ->
                                current = DrawStroke(listOf(start), drawColor, brushWidth)
                                strokes.add(current!!)
                                drawVersion++
                            },
                            onDrag = { change, _ ->
                                val active = current ?: return@detectDragGestures
                                val updated = DrawStroke(active.points + change.position, active.color, active.width)
                                current = updated
                                if (strokes.isNotEmpty()) strokes[strokes.size - 1] = updated
                                drawVersion++
                            },
                            onDragEnd = { current = null },
                            onDragCancel = { current = null }
                        )
                    }
            ) {
                drawVersion
                strokes.forEach { stroke ->
                    if (stroke.points.size == 1) {
                        drawCircle(
                            color = Color(stroke.color),
                            radius = stroke.width / 2f,
                            center = stroke.points.first()
                        )
                    } else {
                        val path = androidx.compose.ui.graphics.Path()
                        path.moveTo(stroke.points.first().x, stroke.points.first().y)
                        stroke.points.drop(1).forEach { point -> path.lineTo(point.x, point.y) }
                        drawPath(
                            path = path,
                            color = Color(stroke.color),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = stroke.width,
                                cap = StrokeCap.Round
                            )
                        )
                    }
                }
            }
        }

        SectionLabel("Brush colour")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Palette.SWATCHES.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(color))
                        .border(
                            if (color == brushColor) 3.dp else 1.dp,
                            if (color == brushColor) Color(Palette.CYAN) else Color(0x33FFFFFF),
                            CircleShape
                        )
                        .clickable {
                            brushColor = color
                            erasing = false
                        }
                )
            }
        }

        SectionLabel("Brush")
        SliderRow(
            label = "Brush size",
            value = brushWidth,
            range = 2f..40f,
            valueLabel = "${brushWidth.toInt()}",
            onChange = { brushWidth = it }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            ActionButton(
                text = if (erasing) "ERASER ON" else "ERASER",
                modifier = Modifier.weight(1f),
                filled = erasing,
                onClick = { erasing = !erasing }
            )
            ActionButton(
                text = "UNDO",
                modifier = Modifier.weight(1f),
                filled = false,
                onClick = {
                    if (strokes.isNotEmpty()) {
                        strokes.removeAt(strokes.size - 1)
                        drawVersion++
                    }
                }
            )
            ActionButton(
                text = "CLEAR",
                modifier = Modifier.weight(1f),
                filled = false,
                onClick = {
                    strokes.clear()
                    drawVersion++
                    savedMessage = ""
                }
            )
        }

        Spacer(Modifier.height(14.dp))
        ActionButton(
            text = "USE AS BUTTON ICON",
            modifier = Modifier.fillMaxWidth(),
            filled = true,
            onClick = {
                if (strokes.isEmpty()) {
                    savedMessage = "Draw something first"
                } else {
                    val bitmap = renderStrokes(strokes, canvasSize.width, canvasSize.height)
                    val path = IconStore.saveDrawing(context, bitmap)
                    onUseAsIcon(path)
                    savedMessage = "Saved. The floating button now uses your drawing."
                }
            }
        )
        if (savedMessage.isNotBlank()) {
            Text(
                savedMessage,
                color = Color(Palette.GREEN),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        Text(
            "The drawing is stored as a PNG inside the app and used as the button icon, so it shows on the overlay too.",
            color = Color(Palette.MUTED),
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

private fun renderStrokes(strokes: List<DrawStroke>, widthPx: Int, heightPx: Int): Bitmap {
    val size = 512
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val scaleX = if (widthPx > 0) size.toFloat() / widthPx else 1f
    val scaleY = if (heightPx > 0) size.toFloat() / heightPx else 1f
    strokes.forEach { stroke ->
        if (stroke.points.isEmpty()) return@forEach
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeWidth = (stroke.width * scaleX).coerceAtLeast(1f)
        paint.color = stroke.color
        if (stroke.points.size == 1) {
            val p = stroke.points.first()
            canvas.drawCircle(p.x * scaleX, p.y * scaleY, paint.strokeWidth / 2f, paint)
        } else {
            val path = Path()
            path.moveTo(stroke.points.first().x * scaleX, stroke.points.first().y * scaleY)
            stroke.points.drop(1).forEach { point ->
                path.lineTo(point.x * scaleX, point.y * scaleY)
            }
            canvas.drawPath(path, paint)
        }
    }
    return bitmap
}
