package com.instinct.ringx.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.Palette
import com.instinct.ringx.data.RingConfig
import com.instinct.ringx.data.SettingsData
import com.instinct.ringx.render.IconStore
import com.instinct.ringx.render.RingxRenderer

@Composable
fun StageCard(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(Palette.SURFACE))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF24314F), Color(0xFF141B2B))
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = Color(Palette.MUTED),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(top = 14.dp, bottom = 6.dp)
    )
}

@Composable
fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    steps: Int = 0,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color(Palette.TEXT), fontSize = 14.sp)
            Text(valueLabel, color = Color(Palette.CYAN), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Color(Palette.CYAN),
                activeTrackColor = Color(Palette.BLUE),
                inactiveTrackColor = Color(0xFF25304A)
            )
        )
    }
}

@Composable
fun SwitchRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = Color(Palette.TEXT), fontSize = 14.sp)
            if (subtitle != null) {
                Text(subtitle, color = Color(Palette.MUTED), fontSize = 11.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(Palette.BG),
                checkedTrackColor = Color(Palette.CYAN),
                uncheckedThumbColor = Color(0xFF6B7690),
                uncheckedTrackColor = Color(0xFF1D2740)
            )
        )
    }
}

@Composable
fun ColorRow(label: String, selected: Int, onSelect: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, color = Color(Palette.TEXT), fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Palette.SWATCHES.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(color))
                        .border(
                            width = if (color == selected) 3.dp else 1.dp,
                            color = if (color == selected) Color(Palette.CYAN) else Color(0x33FFFFFF),
                            shape = CircleShape
                        )
                        .clickable { onSelect(color) }
                )
            }
        }
    }
}

@Composable
fun ChipRow(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) Color(0xFF1B2A46) else Color(0xFF121A2A))
                    .border(
                        width = 1.dp,
                        color = if (selected) Color(Palette.CYAN) else Color(0xFF25304A),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    option,
                    color = if (selected) Color(Palette.CYAN) else Color(Palette.MUTED),
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun PreviewStage(
    button: ButtonConfig,
    ring: RingConfig,
    settings: SettingsData,
    modifier: Modifier = Modifier,
    height: Int = 240
) {
    val density = LocalDensity.current.density
    val customIcon = remember(button.customIconPath) { IconStore.load(button.customIconPath) }
    var frame by remember { mutableStateOf(0L) }
    LaunchedEffect(settings.animationsEnabled, settings.ringOnButton) {
        if (!settings.animationsEnabled) return@LaunchedEffect
        while (true) {
            withFrameNanos { frame = it / 1_000_000L }
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF16203A), Color(0xFF080B14))
                )
            )
            .border(1.dp, Color(0xFF1E2A44), RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height.dp)) {
            drawIntoCanvas { canvas ->
                RingxRenderer.draw(
                    canvas = canvas.nativeCanvas,
                    cx = size.width / 2f,
                    cy = size.height / 2f,
                    buttonSizePx = button.sizeDp * density,
                    button = button,
                    ring = ring,
                    settings = settings,
                    timeMs = frame,
                    density = density,
                    customIcon = customIcon
                )
            }
        }
    }
}
