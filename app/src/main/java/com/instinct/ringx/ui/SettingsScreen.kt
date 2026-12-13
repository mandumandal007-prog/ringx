package com.instinct.ringx.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.instinct.ringx.data.Palette
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.LockAnchor
import com.instinct.ringx.data.SettingsData
import com.instinct.ringx.data.TapAction

@Composable
fun SettingsScreen(
    settings: SettingsData,
    button: ButtonConfig,
    onButtonChange: (ButtonConfig) -> Unit,
    version: String,
    overlayAllowed: Boolean,
    overlayRunning: Boolean,
    onChange: (SettingsData) -> Unit,
    onResetPosition: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onStopOverlay: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 32.dp)
    ) {
        ScreenHeader(title = "Settings", subtitle = "Every feature can be switched off", onBack = onBack)

        SectionLabel("Overlay")
        StageCard {
            SwitchRow(
                label = "Show rings on the floating button",
                subtitle = "Long press on the overlay toggles this quickly",
                checked = settings.ringOnButton,
                onChange = { onChange(settings.copy(ringOnButton = it)) }
            )
            SwitchRow(
                label = "Snap to edge",
                subtitle = "Button jumps to the nearest screen side",
                checked = settings.snapToEdge,
                onChange = { onChange(settings.copy(snapToEdge = it)) }
            )
            SwitchRow(
                label = "Animations",
                subtitle = "Rotating and pulsing rings",
                checked = settings.animationsEnabled,
                onChange = { onChange(settings.copy(animationsEnabled = it)) }
            )
            SwitchRow(
                label = "Haptics",
                subtitle = "Small vibration on tap and long press",
                checked = settings.haptics,
                onChange = { onChange(settings.copy(haptics = it)) }
            )
            SwitchRow(
                label = "Show the main button",
                subtitle = "Off hides the button itself; the rings stay and the screen underneath works",
                checked = !button.hidden,
                onChange = { onButtonChange(button.copy(hidden = !it)) }
            )
            SwitchRow(
                label = "Show the lock button",
                subtitle = "Second small button that locks or unlocks the main one",
                checked = settings.showLockButton,
                onChange = { onChange(settings.copy(showLockButton = it)) }
            )
            SectionLabel("Lock button position")
            ChipRow(
                options = listOf("Top left", "Top right", "Middle left"),
                selectedIndex = if (settings.lockAnchor.ordinal < 3) settings.lockAnchor.ordinal else -1,
                onSelect = { index -> onChange(settings.copy(lockAnchor = LockAnchor.entries[index])) }
            )
            ChipRow(
                options = listOf("Middle right", "Bottom left", "Bottom right"),
                selectedIndex = if (settings.lockAnchor.ordinal >= 3) settings.lockAnchor.ordinal - 3 else -1,
                onSelect = { index -> onChange(settings.copy(lockAnchor = LockAnchor.entries[index + 3])) }
            )
            SliderRow(
                label = "Drag speed",
                value = settings.dragSpeed,
                range = 1f..4f,
                valueLabel = String.format("%.1fx", settings.dragSpeed),
                onChange = { onChange(settings.copy(dragSpeed = it)) }
            )
            SwitchRow(
                label = "Precise drag (1x)",
                subtitle = "Pins the drag to 1x so a small slide moves the button the same distance",
                checked = settings.preciseDrag,
                onChange = { onChange(settings.copy(preciseDrag = it)) }
            )
            SectionLabel("Tap on the main button")
            ChipRow(
                options = listOf("Kuch nahi", "RINGX kholo", "Lock / Unlock"),
                selectedIndex = settings.tapAction.ordinal,
                onSelect = { index -> onChange(settings.copy(tapAction = TapAction.entries[index])) }
            )
            SwitchRow(
                label = "Show the RINGX notification",
                subtitle = "Android needs it while the overlay runs",
                checked = settings.showNotification,
                onChange = { onChange(settings.copy(showNotification = it)) }
            )
            SliderRow(
                label = "Ring animation speed",
                value = settings.ringSpeedScale,
                range = 0.2f..3f,
                valueLabel = String.format("%.1fx", settings.ringSpeedScale),
                onChange = { onChange(settings.copy(ringSpeedScale = it)) }
            )
        }

        SectionLabel("Quick actions")
        StageCard {
            Text(
                when {
                    !overlayAllowed -> "Overlay permission is off. RINGX cannot draw over other apps until you allow it."
                    overlayRunning -> "The floating button is running now."
                    else -> "The floating button is stopped."
                },
                color = Color(Palette.MUTED),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(12.dp))
            ActionButton(
                text = "OVERLAY PERMISSION SETTINGS",
                modifier = Modifier.fillMaxWidth(),
                filled = true,
                onClick = onOpenOverlaySettings
            )
            Spacer(Modifier.height(10.dp))
            ActionButton(
                text = "RESET BUTTON POSITION",
                modifier = Modifier.fillMaxWidth(),
                filled = false,
                onClick = onResetPosition
            )
            if (overlayRunning) {
                Spacer(Modifier.height(10.dp))
                ActionButton(
                    text = "STOP FLOATING BUTTON",
                    modifier = Modifier.fillMaxWidth(),
                    filled = false,
                    onClick = onStopOverlay
                )
            }
        }

        SectionLabel("About")
        StageCard {
            Text("RINGX $version", color = Color(Palette.TEXT), fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "A floating button and ring design studio. Visual customisation and accessibility overlays only - no aiming, firing, recoil, touch injection or game automation of any kind.",
                color = Color(Palette.MUTED),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "All three stages are in: button studio, ring designer, presets, drawing studio, animation studio, import / export and backup. Not built yet: multi-layer freehand drawing and per-preset thumbnails.",
                color = Color(0xFF5D6780),
                fontSize = 11.sp
            )
        }
    }
}
