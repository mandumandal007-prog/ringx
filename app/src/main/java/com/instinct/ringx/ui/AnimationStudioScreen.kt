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
import com.instinct.ringx.data.SettingsData
import kotlin.math.abs

@Composable
fun AnimationStudioScreen(
    button: ButtonConfig,
    ring: RingConfig,
    settings: SettingsData,
    onChange: (RingConfig) -> Unit,
    onSettingsChange: (SettingsData) -> Unit,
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

    val speed = layer.rotationSpeed
    val directionIndex = if (speed < 0f) 1 else 0
    val presetIndex = when {
        abs(speed) < 1f && !layer.pulse -> 0
        abs(speed) in 1f..90f && !layer.pulse -> 1
        abs(speed) > 90f && !layer.pulse -> 2
        abs(speed) < 1f && layer.pulse -> 3
        else -> 4
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 32.dp)
    ) {
        ScreenHeader(title = "Animation Studio", subtitle = "Make the rings move", onBack = onBack)
        PreviewStage(button = button, ring = ring, settings = settings, height = 250)

        SectionLabel("Ring layer")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ring.layers.indices.forEach { index ->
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
                    Text(
                        "Ring ${index + 1}",
                        color = if (selected) Color(Palette.CYAN) else Color(Palette.MUTED),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        SectionLabel("Motion preset")
        ChipRow(
            options = listOf("Still", "Slow spin", "Fast spin", "Pulse", "Spin + pulse"),
            selectedIndex = presetIndex,
            onSelect = { index ->
                val updated = when (index) {
                    0 -> layer.copy(rotationSpeed = 0f, pulse = false)
                    1 -> layer.copy(rotationSpeed = 45f, pulse = false)
                    2 -> layer.copy(rotationSpeed = 200f, pulse = false)
                    3 -> layer.copy(rotationSpeed = 0f, pulse = true)
                    else -> layer.copy(rotationSpeed = 120f, pulse = true)
                }
                updateLayer(updated.copy(enabled = true))
            }
        )

        SectionLabel("Direction")
        ChipRow(
            options = listOf("Clockwise", "Anticlockwise"),
            selectedIndex = directionIndex,
            onSelect = { index ->
                val magnitude = if (abs(speed) < 1f) 45f else abs(speed)
                updateLayer(layer.copy(rotationSpeed = if (index == 0) magnitude else -magnitude))
            }
        )

        StageCard(modifier = Modifier.padding(top = 12.dp)) {
            SliderRow(
                label = "Spin speed (ring ${layerIndex + 1})",
                value = abs(speed),
                range = 0f..360f,
                valueLabel = "${abs(speed).toInt()} deg/s",
                onChange = { value ->
                    val sign = if (speed < 0f) -1f else 1f
                    updateLayer(layer.copy(rotationSpeed = value * sign))
                }
            )
            SwitchRow(
                label = "Pulse",
                subtitle = "The ring breathes in and out",
                checked = layer.pulse,
                onChange = { updateLayer(layer.copy(pulse = it)) }
            )
            SliderRow(
                label = "Opacity",
                value = layer.opacity,
                range = 0.1f..1f,
                valueLabel = "${(layer.opacity * 100).toInt()}%",
                onChange = { updateLayer(layer.copy(opacity = it)) }
            )
        }

        SectionLabel("All rings")
        StageCard {
            SliderRow(
                label = "Global animation speed",
                value = ring.speedScale,
                range = 0.2f..3f,
                valueLabel = String.format("%.1fx", ring.speedScale),
                onChange = { onChange(ring.copy(speedScale = it)) }
            )
            SwitchRow(
                label = "Animations enabled",
                subtitle = "Turns motion off everywhere without losing the settings",
                checked = settings.animationsEnabled,
                onChange = { onSettingsChange(settings.copy(animationsEnabled = it)) }
            )
            Text(
                "Motion is drawn by the same renderer as the overlay, so the preview here is what runs on screen.",
                color = Color(Palette.MUTED),
                fontSize = 11.sp
            )
        }
    }
}
