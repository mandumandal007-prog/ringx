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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.instinct.ringx.data.ButtonShape
import com.instinct.ringx.data.ICON_NAMES
import com.instinct.ringx.data.Palette
import com.instinct.ringx.data.RingConfig
import com.instinct.ringx.data.SettingsData

@Composable
fun ButtonStudioScreen(
    button: ButtonConfig,
    ring: RingConfig,
    settings: SettingsData,
    onChange: (ButtonConfig) -> Unit,
    onSavePreset: (String) -> Unit,
    onOpenDrawing: () -> Unit,
    onBack: () -> Unit
) {
    var askName by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 32.dp)
    ) {
        ScreenHeader(title = "Button Studio", subtitle = "The floating button itself", onBack = onBack)
        PreviewStage(button = button, ring = ring, settings = settings, height = 220)

        SectionLabel("Shape")
        ChipRow(
            options = listOf("Circle", "Square", "Rounded", "Custom"),
            selectedIndex = button.shape.ordinal,
            onSelect = { index -> onChange(button.copy(shape = ButtonShape.entries[index])) }
        )
        if (button.shape == ButtonShape.ROUNDED) {
            SliderRow(
                label = "Corner roundness",
                value = button.cornerDp.toFloat(),
                range = 0f..60f,
                valueLabel = "${button.cornerDp}dp",
                onChange = { onChange(button.copy(cornerDp = it.toInt())) }
            )
        }
        if (button.shape == ButtonShape.CUSTOM) {
            SliderRow(
                label = "Sides",
                value = button.sides.toFloat(),
                range = 3f..12f,
                steps = 8,
                valueLabel = "${button.sides}",
                onChange = { onChange(button.copy(sides = it.toInt())) }
            )
        }

        SectionLabel("Size and feel")
        SliderRow(
            label = "Button size",
            value = button.sizeDp.toFloat(),
            range = 32f..150f,
            valueLabel = "${button.sizeDp}dp",
            onChange = { onChange(button.copy(sizeDp = it.toInt())) }
        )
        SliderRow(
            label = "Opacity",
            value = button.opacity,
            range = 0.2f..1f,
            valueLabel = "${(button.opacity * 100).toInt()}%",
            onChange = { onChange(button.copy(opacity = it)) }
        )
        SliderRow(
            label = "Border width",
            value = button.borderWidthDp.toFloat(),
            range = 0f..12f,
            valueLabel = "${button.borderWidthDp}dp",
            onChange = { onChange(button.copy(borderWidthDp = it.toInt())) }
        )
        SliderRow(
            label = "Glow",
            value = button.glowDp.toFloat(),
            range = 0f..36f,
            valueLabel = "${button.glowDp}dp",
            onChange = { onChange(button.copy(glowDp = it.toInt())) }
        )
        SliderRow(
            label = "Shadow",
            value = button.shadowDp.toFloat(),
            range = 0f..28f,
            valueLabel = "${button.shadowDp}dp",
            onChange = { onChange(button.copy(shadowDp = it.toInt())) }
        )
        SliderRow(
            label = "Icon rotation",
            value = button.rotationDeg.toFloat(),
            range = 0f..360f,
            valueLabel = "${button.rotationDeg} deg",
            onChange = { onChange(button.copy(rotationDeg = it.toInt())) }
        )

        SectionLabel("Icon")
        IconGrid(selected = button.icon, onSelect = { onChange(button.copy(icon = it)) })
        Spacer(Modifier.height(8.dp))
        ActionButton(
            text = if (button.customIconPath != null) "USE MY DRAWING AS ICON" else "DRAW MY OWN ICON",
            modifier = Modifier.fillMaxWidth(),
            filled = false,
            onClick = {
                if (button.customIconPath != null) {
                    onChange(button.copy(icon = "custom"))
                } else {
                    onOpenDrawing()
                }
            }
        )

        SectionLabel("Colours")
        ColorRow("Background", button.bgColor) { onChange(button.copy(bgColor = it)) }
        ColorRow("Border", button.borderColor) { onChange(button.copy(borderColor = it)) }
        ColorRow("Icon", button.iconColor) { onChange(button.copy(iconColor = it)) }

        SectionLabel("Behaviour")
        SwitchRow(
            label = "Snap to screen edge",
            subtitle = "Pulls the button to the nearest side when you let go",
            checked = button.snapToEdge,
            onChange = { onChange(button.copy(snapToEdge = it)) }
        )
        SwitchRow(
            label = "Lock position",
            subtitle = "Button stays where it is; double tap on the overlay toggles this",
            checked = button.locked,
            onChange = { onChange(button.copy(locked = it)) }
        )

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionButton(
                text = "RESET",
                modifier = Modifier.weight(1f),
                filled = false,
                onClick = { onChange(ButtonConfig()) }
            )
            ActionButton(
                text = "SAVE PRESET",
                modifier = Modifier.weight(1f),
                filled = true,
                onClick = { askName = true }
            )
        }
    }

    if (askName) {
        AlertDialog(
            onDismissRequest = { askName = false },
            title = { Text("Save preset") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSavePreset(presetName.ifBlank { "Look" })
                    presetName = ""
                    askName = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { askName = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ScreenHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF18213A))
                .border(1.dp, Color(0xFF24314F), RoundedCornerShape(12.dp))
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Text("<", color = Color(Palette.CYAN), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.size(12.dp))
        Column {
            Text(title, color = Color(Palette.TEXT), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color(Palette.MUTED), fontSize = 11.sp)
        }
    }
}

@Composable
fun ActionButton(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (filled) Color(0xFF1B2A46) else Color(0xFF121A2A))
            .border(
                1.dp,
                if (filled) Color(Palette.CYAN) else Color(0xFF25304A),
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (filled) Color(Palette.CYAN) else Color(Palette.MUTED),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
fun IconGrid(selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ICON_NAMES.chunked(4).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                rowItems.forEach { name ->
                    val isSelected = name == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color(0xFF1B2A46) else Color(0xFF121A2A))
                            .border(
                                1.dp,
                                if (isSelected) Color(Palette.CYAN) else Color(0xFF25304A),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelect(name) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            name,
                            color = if (isSelected) Color(Palette.CYAN) else Color(Palette.MUTED),
                            fontSize = 11.sp
                        )
                    }
                }
                repeat(4 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
