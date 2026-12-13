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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.Palette
import com.instinct.ringx.data.RingConfig
import com.instinct.ringx.data.RingLayer
import com.instinct.ringx.data.RingStyle
import com.instinct.ringx.data.SettingsData

@Composable
fun RingDesignerScreen(
    button: ButtonConfig,
    ring: RingConfig,
    settings: SettingsData,
    onChange: (RingConfig) -> Unit,
    onSavePreset: (String) -> Unit,
    onBack: () -> Unit
) {
    var layerIndex by remember { mutableStateOf(0) }
    val layer = ring.layers.getOrNull(layerIndex) ?: RingLayer()

    fun updateLayer(updated: RingLayer) {
        val layers = ring.layers.toMutableList()
        while (layers.size <= layerIndex) layers.add(RingLayer(enabled = false))
        layers[layerIndex] = updated
        onChange(ring.copy(layers = layers))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 32.dp)
    ) {
        ScreenHeader(title = "Ring Designer", subtitle = "Up to three rings around the button", onBack = onBack)
        PreviewStage(button = button, ring = ring, settings = settings, height = 250)

        SectionLabel("Ring layer")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ring.layers.indices.forEach { index ->
                val item = ring.layers[index]
                val selected = index == layerIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) Color(0xFF1B2A46) else Color(0xFF121A2A))
                        .border(
                            1.dp,
                            if (selected) Color(Palette.CYAN) else Color(0xFF25304A),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { layerIndex = index }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Ring ${index + 1}",
                            color = if (selected) Color(Palette.CYAN) else Color(Palette.MUTED),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (item.enabled) "on" else "off",
                            color = if (item.enabled) Color(Palette.GREEN) else Color(0xFF4A5470),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        StageCard(modifier = Modifier.padding(top = 12.dp)) {
            SwitchRow(
                label = "Ring ${layerIndex + 1} visible",
                subtitle = "Turn this layer on or off",
                checked = layer.enabled,
                onChange = { updateLayer(layer.copy(enabled = it)) }
            )

            SectionLabel("Style")
            ChipRow(
                options = listOf("Solid", "Dashed", "Dotted", "Neon", "Gradient", "Pulse"),
                selectedIndex = layer.style.ordinal,
                onSelect = { updateLayer(layer.copy(style = RingStyle.entries[it])) }
            )

            SliderRow(
                label = "Thickness",
                value = layer.thicknessDp,
                range = 1f..14f,
                valueLabel = "${layer.thicknessDp.toInt()}dp",
                onChange = { updateLayer(layer.copy(thicknessDp = it)) }
            )
            SliderRow(
                label = "Distance from button",
                value = layer.gapDp,
                range = 0f..60f,
                valueLabel = "${layer.gapDp.toInt()}dp",
                onChange = { updateLayer(layer.copy(gapDp = it)) }
            )
            SliderRow(
                label = "Rotation speed",
                value = layer.rotationSpeed,
                range = 0f..360f,
                valueLabel = "${layer.rotationSpeed.toInt()} deg/s",
                onChange = { updateLayer(layer.copy(rotationSpeed = it)) }
            )
            SliderRow(
                label = "Opacity",
                value = layer.opacity,
                range = 0.1f..1f,
                valueLabel = "${(layer.opacity * 100).toInt()}%",
                onChange = { updateLayer(layer.copy(opacity = it)) }
            )
            if (layer.style == RingStyle.DASHED || layer.style == RingStyle.DOTTED) {
                SliderRow(
                    label = "Dash length",
                    value = layer.dashOn,
                    range = 2f..40f,
                    valueLabel = "${layer.dashOn.toInt()}",
                    onChange = { updateLayer(layer.copy(dashOn = it)) }
                )
                SliderRow(
                    label = "Gap between dashes",
                    value = layer.dashOff,
                    range = 2f..40f,
                    valueLabel = "${layer.dashOff.toInt()}",
                    onChange = { updateLayer(layer.copy(dashOff = it)) }
                )
            }
            SwitchRow(
                label = "Pulse",
                subtitle = "Breathes in and out",
                checked = layer.pulse,
                onChange = { updateLayer(layer.copy(pulse = it)) }
            )

            SectionLabel("Colours")
            ColorRow("Main colour", layer.color1) { updateLayer(layer.copy(color1 = it)) }
            if (layer.style == RingStyle.GRADIENT) {
                ColorRow("Second colour", layer.color2) { updateLayer(layer.copy(color2 = it)) }
            }
        }

        SectionLabel("All rings")
        StageCard {
            SliderRow(
                label = "Animation speed",
                value = ring.speedScale,
                range = 0.2f..3f,
                valueLabel = String.format("%.1fx", ring.speedScale),
                onChange = { onChange(ring.copy(speedScale = it)) }
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionButton(
                    text = "RESET RINGS",
                    modifier = Modifier.weight(1f),
                    filled = false,
                    onClick = { onChange(RingConfig()) }
                )
                ActionButton(
                    text = "SAVE PRESET",
                    modifier = Modifier.weight(1f),
                    filled = true,
                    onClick = { onSavePreset("Ring look") }
                )
            }
        }
    }
}
