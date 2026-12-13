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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.Palette
import com.instinct.ringx.data.RingConfig
import com.instinct.ringx.data.SettingsData

@Composable
fun HomeScreen(
    button: ButtonConfig,
    ring: RingConfig,
    settings: SettingsData,
    overlayRunning: Boolean,
    overlayAllowed: Boolean,
    presetCount: Int,
    version: String,
    onOpenButtonStudio: () -> Unit,
    onOpenRingDesigner: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDrawing: () -> Unit,
    onOpenAnimation: () -> Unit,
    onOpenExport: () -> Unit,
    onToggleOverlay: () -> Unit,
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 22.dp, bottom = 32.dp)
    ) {
        Text(
            text = "RINGX",
            style = TextStyle(
                brush = Brush.horizontalGradient(listOf(Color(Palette.CYAN), Color(Palette.PURPLE))),
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp
            )
        )
        Text(
            "floating button + ring studio",
            color = Color(Palette.MUTED),
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 2.dp, bottom = 16.dp)
        )

        PreviewStage(button = button, ring = ring, settings = settings)

        Spacer(Modifier.height(14.dp))

        StageCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                !overlayAllowed -> Color(Palette.AMBER)
                                overlayRunning -> Color(Palette.GREEN)
                                else -> Color(Palette.MUTED)
                            }
                        )
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        when {
                            !overlayAllowed -> "Overlay permission needed"
                            overlayRunning -> "Floating button is on screen"
                            else -> "Floating button is off"
                        },
                        color = Color(Palette.TEXT),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        when {
                            !overlayAllowed -> "Android asks once - RINGX draws over other apps"
                            overlayRunning -> "Tap opens RINGX, double tap locks, long press hides rings"
                            else -> "Turn it on to use RINGX over other apps"
                        },
                        color = Color(Palette.MUTED),
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            val actionBackground = if (overlayRunning) {
                Modifier.background(Color(0xFF2A1520))
            } else {
                Modifier.background(
                    Brush.horizontalGradient(listOf(Color(Palette.PURPLE), Color(Palette.BLUE)))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .then(actionBackground)
                    .clickable {
                        if (!overlayAllowed) onRequestPermission() else onToggleOverlay()
                    }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (overlayRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (overlayRunning) Color(Palette.RED) else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            !overlayAllowed -> "GIVE OVERLAY PERMISSION"
                            overlayRunning -> "STOP FLOATING BUTTON"
                            else -> "START FLOATING BUTTON"
                        },
                        color = if (overlayRunning) Color(Palette.RED) else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        SectionLabel("Studio")
        FeatureCard(
            icon = Icons.Rounded.Tune,
            title = "Button Studio",
            subtitle = "Shape, size, glow, icon, colours",
            onClick = onOpenButtonStudio
        )
        Spacer(Modifier.height(10.dp))
        FeatureCard(
            icon = Icons.Rounded.DonutLarge,
            title = "Ring Designer",
            subtitle = "Three ring layers with live preview",
            onClick = onOpenRingDesigner
        )
        Spacer(Modifier.height(10.dp))
        FeatureCard(
            icon = Icons.Rounded.Star,
            title = "Presets",
            subtitle = if (presetCount == 0) "Save your first look" else "$presetCount saved",
            onClick = onOpenPresets
        )
        Spacer(Modifier.height(10.dp))
        FeatureCard(
            icon = Icons.Rounded.Settings,
            title = "Settings",
            subtitle = "Every feature switchable",
            onClick = onOpenSettings
        )

        SectionLabel("Stage 2")
        FeatureCard(
            icon = Icons.Rounded.Edit,
            title = "Drawing Studio",
            subtitle = "Draw your own button icon",
            onClick = onOpenDrawing
        )
        Spacer(Modifier.height(10.dp))
        FeatureCard(
            icon = Icons.Rounded.Animation,
            title = "Animation Studio",
            subtitle = "Spin, pulse, direction and speed",
            onClick = onOpenAnimation
        )

        SectionLabel("Stage 3")
        FeatureCard(
            icon = Icons.Rounded.FileDownload,
            title = "Import / Export",
            subtitle = "JSON, ZIP theme, PNG, backup",
            onClick = onOpenExport
        )

        Spacer(Modifier.height(18.dp))
        Text(
            "RINGX $version - visual overlays only. No aiming, firing, touch injection or game automation.",
            color = Color(0xFF5D6780),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun FeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(Palette.CARD))
            .border(1.dp, Color(0xFF223052), RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (enabled) Color(0xFF1B2A46) else Color(0xFF141B2B)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) Color(Palette.CYAN) else Color(0xFF4A5470),
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = if (enabled) Color(Palette.TEXT) else Color(0xFF6B7690),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(subtitle, color = Color(Palette.MUTED), fontSize = 11.sp)
        }
        if (enabled) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF2E3B5A),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
