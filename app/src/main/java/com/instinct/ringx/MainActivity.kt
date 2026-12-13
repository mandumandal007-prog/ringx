package com.instinct.ringx

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.Palette
import com.instinct.ringx.data.Preset
import com.instinct.ringx.data.RingConfig
import com.instinct.ringx.data.RingxStore
import com.instinct.ringx.data.SettingsData
import com.instinct.ringx.overlay.OverlayController
import com.instinct.ringx.overlay.OverlayService
import com.instinct.ringx.ui.AnimationStudioScreen
import com.instinct.ringx.ui.ButtonStudioScreen
import com.instinct.ringx.ui.DrawingStudioScreen
import com.instinct.ringx.ui.ExportImportScreen
import com.instinct.ringx.ui.HomeScreen
import com.instinct.ringx.ui.PresetsScreen
import com.instinct.ringx.ui.RingDesignerScreen
import com.instinct.ringx.ui.SettingsScreen
import com.instinct.ringx.ui.theme.RingxTheme
import java.util.UUID
import kotlinx.coroutines.launch

private enum class Screen { HOME, BUTTON, RING, PRESETS, SETTINGS, DRAW, ANIM, EXPORT }

class MainActivity : ComponentActivity() {

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val version = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull() ?: ""
        setContent {
            RingxTheme {
                RingxRoot(
                    version = version,
                    requestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                this,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun RingxRoot(version: String, requestNotifications: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RingxStore.get(context) }
    val scope = rememberCoroutineScope()

    val button by store.button.collectAsStateWithLifecycle(initialValue = ButtonConfig())
    val ring by store.ring.collectAsStateWithLifecycle(initialValue = RingConfig())
    val presets by store.presets.collectAsStateWithLifecycle(initialValue = emptyList<Preset>())
    val settings by store.settings.collectAsStateWithLifecycle(initialValue = SettingsData())
    val overlayRunning by OverlayService.running.collectAsStateWithLifecycle()

    var overlayAllowed by remember { mutableStateOf(OverlayController.canDraw(context)) }
    var screen by remember { mutableStateOf(Screen.HOME) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                overlayAllowed = OverlayController.canDraw(context)
                OverlayService.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun savePreset(name: String) {
        scope.launch {
            store.upsertPreset(
                Preset(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    button = button,
                    ring = ring,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(Palette.BG))
            .systemBarsPadding()
    ) {
        when (screen) {
            Screen.HOME -> HomeScreen(
                button = button,
                ring = ring,
                settings = settings,
                overlayRunning = overlayRunning,
                overlayAllowed = overlayAllowed,
                presetCount = presets.size,
                version = version,
                onOpenButtonStudio = { screen = Screen.BUTTON },
                onOpenRingDesigner = { screen = Screen.RING },
                onOpenPresets = { screen = Screen.PRESETS },
                onOpenSettings = { screen = Screen.SETTINGS },
                onOpenDrawing = { screen = Screen.DRAW },
                onOpenAnimation = { screen = Screen.ANIM },
                onOpenExport = { screen = Screen.EXPORT },
                onToggleOverlay = {
                    if (overlayRunning) {
                        OverlayController.stop(context)
                    } else {
                        requestNotifications()
                        OverlayController.start(context)
                    }
                },
                onRequestPermission = { OverlayController.openPermissionSettings(context) }
            )
            Screen.BUTTON -> ButtonStudioScreen(
                button = button,
                ring = ring,
                settings = settings,
                onChange = { updated -> scope.launch { store.saveButton(updated) } },
                onSavePreset = { name -> savePreset(name) },
                onOpenDrawing = { screen = Screen.DRAW },
                onBack = { screen = Screen.HOME }
            )
            Screen.RING -> RingDesignerScreen(
                button = button,
                ring = ring,
                settings = settings,
                onChange = { updated -> scope.launch { store.saveRing(updated) } },
                onSavePreset = { name -> savePreset(name) },
                onBack = { screen = Screen.HOME }
            )
            Screen.PRESETS -> PresetsScreen(
                presets = presets,
                button = button,
                ring = ring,
                settings = settings,
                onLoad = { preset -> scope.launch { store.loadPreset(preset) } },
                onFavourite = { preset -> scope.launch { store.toggleFavourite(preset.id) } },
                onRename = { preset, name -> scope.launch { store.renamePreset(preset.id, name) } },
                onDelete = { preset -> scope.launch { store.deletePreset(preset.id) } },
                onSaveCurrent = { name -> savePreset(name) },
                onBack = { screen = Screen.HOME }
            )
            Screen.SETTINGS -> SettingsScreen(
                settings = settings,
                button = button,
                onButtonChange = { updated -> scope.launch { store.saveButton(updated) } },
                version = version,
                overlayAllowed = overlayAllowed,
                overlayRunning = overlayRunning,
                onChange = { updated -> scope.launch { store.saveSettings(updated) } },
                onResetPosition = { OverlayService.resetPosition(context) },
                onOpenOverlaySettings = { OverlayController.openPermissionSettings(context) },
                onStopOverlay = { OverlayController.stop(context) },
                onBack = { screen = Screen.HOME }
            )
            Screen.DRAW -> DrawingStudioScreen(
                settings = settings,
                onUseAsIcon = { path ->
                    scope.launch {
                        store.saveButton(button.copy(icon = "custom", customIconPath = path))
                    }
                },
                onBack = { screen = Screen.HOME }
            )
            Screen.ANIM -> AnimationStudioScreen(
                button = button,
                ring = ring,
                settings = settings,
                onChange = { updated -> scope.launch { store.saveRing(updated) } },
                onSettingsChange = { updated -> scope.launch { store.saveSettings(updated) } },
                onBack = { screen = Screen.HOME }
            )
            Screen.EXPORT -> ExportImportScreen(
                button = button,
                ring = ring,
                settings = settings,
                presets = presets,
                onImportTheme = { theme ->
                    scope.launch {
                        store.saveButton(theme.button)
                        store.saveRing(theme.ring)
                        if (theme.presets.isNotEmpty()) store.savePresets(theme.presets)
                    }
                },
                onRestorePresets = { list -> scope.launch { store.savePresets(list) } },
                onBack = { screen = Screen.HOME }
            )
        }
    }
}
