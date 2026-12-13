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
import com.instinct.ringx.data.Palette
import com.instinct.ringx.data.Preset
import com.instinct.ringx.data.RingConfig
import com.instinct.ringx.data.SettingsData

@Composable
fun PresetsScreen(
    presets: List<Preset>,
    button: ButtonConfig,
    ring: RingConfig,
    settings: SettingsData,
    onLoad: (Preset) -> Unit,
    onFavourite: (Preset) -> Unit,
    onRename: (Preset, String) -> Unit,
    onDelete: (Preset) -> Unit,
    onSaveCurrent: (String) -> Unit,
    onBack: () -> Unit
) {
    var askName by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Preset?>(null) }
    var renameText by remember { mutableStateOf("") }
    val ordered = presets.sortedWith(compareByDescending<Preset> { it.favourite }.thenByDescending { it.createdAt })

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 32.dp)
    ) {
        ScreenHeader(title = "Presets", subtitle = "Save a look and switch back to it", onBack = onBack)
        PreviewStage(button = button, ring = ring, settings = settings, height = 200)

        Spacer(Modifier.height(14.dp))
        ActionButton(
            text = "SAVE CURRENT LOOK AS PRESET",
            modifier = Modifier.fillMaxWidth(),
            filled = true,
            onClick = { askName = true }
        )

        SectionLabel("Saved looks")
        if (ordered.isEmpty()) {
            StageCard {
                Text(
                    "No presets yet. Set up the button and rings the way you like, then save it here.",
                    color = Color(Palette.MUTED),
                    fontSize = 13.sp
                )
            }
        }
        ordered.forEach { preset ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(Palette.CARD))
                    .border(1.dp, Color(0xFF223052), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(preset.button.bgColor))
                        .border(2.dp, Color(preset.button.borderColor), RoundedCornerShape(50))
                        .clickable { onFavourite(preset) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (preset.favourite) "*" else "", color = Color(Palette.AMBER), fontSize = 20.sp)
                }
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(preset.name, color = Color(Palette.TEXT), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${preset.button.sizeDp}dp - ${preset.button.shape.name.lowercase()} - ${preset.ring.layers.count { it.enabled }} ring(s)",
                        color = Color(Palette.MUTED),
                        fontSize = 11.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "LOAD",
                        color = Color(Palette.CYAN),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1B2A46))
                            .clickable { onLoad(preset) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "rename",
                            color = Color(Palette.MUTED),
                            fontSize = 11.sp,
                            modifier = Modifier.clickable {
                                renaming = preset
                                renameText = preset.name
                            }
                        )
                        Text(
                            "delete",
                            color = Color(Palette.RED),
                            fontSize = 11.sp,
                            modifier = Modifier.clickable { onDelete(preset) }
                        )
                    }
                }
            }
        }
    }

    if (askName) {
        AlertDialog(
            onDismissRequest = { askName = false },
            title = { Text("Save current look") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Preset name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveCurrent(newName.ifBlank { "Look" })
                    newName = ""
                    askName = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { askName = false }) { Text("Cancel") } }
        )
    }

    val target = renaming
    if (target != null) {
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename preset") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(target, renameText.ifBlank { target.name })
                    renaming = null
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } }
        )
    }
}
