package com.instinct.ringx.data

import kotlinx.serialization.Serializable

object Palette {
    val BG = 0xFF080B14.toInt()
    val SURFACE = 0xFF121827.toInt()
    val CARD = 0xFF171F33.toInt()
    val PURPLE = 0xFF9333EA.toInt()
    val BLUE = 0xFF168BFF.toInt()
    val CYAN = 0xFF00D9FF.toInt()
    val PINK = 0xFFFF4D8D.toInt()
    val GREEN = 0xFF22E39A.toInt()
    val AMBER = 0xFFFFB020.toInt()
    val RED = 0xFFFF4757.toInt()
    val WHITE = 0xFFFFFFFF.toInt()
    val TEXT = 0xFFE8ECF6.toInt()
    val MUTED = 0xFF8B93A7.toInt()

    val SWATCHES = listOf(
        PURPLE, BLUE, CYAN, PINK, GREEN, AMBER, RED,
        WHITE, 0xFF7C3AED.toInt(), 0xFF2DD4BF.toInt(), 0xFFFF7A18.toInt(), 0xFF94A3B8.toInt()
    )
}

val ICON_NAMES = listOf("ring", "dot", "star", "bolt", "heart", "play", "mic", "gear", "plus", "eye", "arrow", "custom")

@Serializable
enum class ButtonShape { CIRCLE, SQUARE, ROUNDED, CUSTOM }

@Serializable
enum class LockAnchor { TOP_START, TOP_END, MIDDLE_START, MIDDLE_END, BOTTOM_START, BOTTOM_END }

@Serializable
enum class TapAction { NOTHING, OPEN_APP, TOGGLE_LOCK }

@Serializable
enum class RingStyle { SOLID, DASHED, DOTTED, NEON, GRADIENT, PULSE }

@Serializable
data class ButtonConfig(
    val sizeDp: Int = 64,
    val shape: ButtonShape = ButtonShape.CIRCLE,
    val cornerDp: Int = 18,
    val sides: Int = 6,
    val opacity: Float = 1f,
    val borderWidthDp: Int = 3,
    val borderColor: Int = 0xFF9333EA.toInt(),
    val glowDp: Int = 10,
    val shadowDp: Int = 6,
    val rotationDeg: Int = 0,
    val icon: String = "ring",
    val iconColor: Int = 0xFF00D9FF.toInt(),
    val bgColor: Int = 0xFF121827.toInt(),
    val snapToEdge: Boolean = true,
    val locked: Boolean = false,
    val hidden: Boolean = false,
    val customIconPath: String? = null
)

@Serializable
data class RingLayer(
    val enabled: Boolean = true,
    val style: RingStyle = RingStyle.SOLID,
    val color1: Int = 0xFF9333EA.toInt(),
    val color2: Int = 0xFF00D9FF.toInt(),
    val thicknessDp: Float = 3f,
    val gapDp: Float = 8f,
    val rotationSpeed: Float = 0f,
    val pulse: Boolean = false,
    val glow: Float = 0f,
    val opacity: Float = 1f,
    val dashOn: Float = 14f,
    val dashOff: Float = 10f
)

@Serializable
data class RingConfig(
    val layers: List<RingLayer> = listOf(
        RingLayer(style = RingStyle.SOLID, color1 = 0xFF9333EA.toInt(), thicknessDp = 3f, gapDp = 7f),
        RingLayer(enabled = false, style = RingStyle.DOTTED, color1 = 0xFF00D9FF.toInt(), thicknessDp = 2f, gapDp = 16f),
        RingLayer(enabled = false, style = RingStyle.GRADIENT, color1 = 0xFF168BFF.toInt(), color2 = 0xFFFF4D8D.toInt(), thicknessDp = 2f, gapDp = 25f)
    ),
    val speedScale: Float = 1f
)

@Serializable
data class Preset(
    val id: String,
    val name: String,
    val favourite: Boolean = false,
    val button: ButtonConfig = ButtonConfig(),
    val ring: RingConfig = RingConfig(),
    val createdAt: Long = 0L
)

@Serializable
data class SettingsData(
    val haptics: Boolean = true,
    val showNotification: Boolean = true,
    val snapToEdge: Boolean = false,
    val animationsEnabled: Boolean = true,
    val ringOnButton: Boolean = true,
    val doubleTapOpensApp: Boolean = true,
    val longPressLocks: Boolean = true,
    val showGuides: Boolean = true,
    val overlayOpacityLimit: Float = 1f,
    val ringSpeedScale: Float = 1f,
    val tapAction: TapAction = TapAction.NOTHING,
    val showLockButton: Boolean = true,
    val dragSpeed: Float = 2f,
    val preciseDrag: Boolean = false,
    val lockAnchor: LockAnchor = LockAnchor.TOP_END
)

@Serializable
data class OverlayPos(val x: Int = -1, val y: Int = -1)
