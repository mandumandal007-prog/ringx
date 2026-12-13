package com.instinct.ringx.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.instinct.ringx.data.ButtonConfig
import com.instinct.ringx.data.Palette
import com.instinct.ringx.data.Preset
import com.instinct.ringx.data.PresetBackup
import com.instinct.ringx.data.RingConfig
import com.instinct.ringx.data.SettingsData
import com.instinct.ringx.data.ThemeFile
import com.instinct.ringx.data.ThemeIO
import com.instinct.ringx.render.IconStore
import com.instinct.ringx.render.RingxRenderer

@Composable
fun ExportImportScreen(
    button: ButtonConfig,
    ring: RingConfig,
    settings: SettingsData,
    presets: List<Preset>,
    onImportTheme: (ThemeFile) -> Unit,
    onRestorePresets: (List<Preset>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf("") }
    var messageIsError by remember { mutableStateOf(false) }

    fun say(text: String, error: Boolean = false) {
        message = text
        messageIsError = error
    }

    fun writeTo(uri: Uri, block: (java.io.OutputStream) -> Unit) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use(block)
                ?: throw IllegalStateException("could not open the file")
        }.onSuccess { say("Saved.") }.onFailure { say("Could not save: ${it.message}", true) }
    }

    val themeFile = ThemeFile(button = button, ring = ring, presets = presets)

    val exportJson = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            writeTo(uri) { out -> out.write(ThemeIO.encode(themeFile).toByteArray(Charsets.UTF_8)) }
            say("Theme saved as JSON.")
        }
    }

    val exportZip = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            writeTo(uri) { out -> ThemeIO.writeThemeZip(out, themeFile) }
            say("Theme package saved as ZIP.")
        }
    }

    val exportPng = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            writeTo(uri) { out ->
                val bitmap = renderPreview(button, ring, settings)
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            say("Picture saved as PNG.")
        }
    }

    val exportBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            writeTo(uri) { out ->
                out.write(ThemeIO.encodeBackup(PresetBackup(presets = presets)).toByteArray(Charsets.UTF_8))
            }
            say("Backup of ${presets.size} preset(s) saved.")
        }
    }

    val importTheme = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = uri.lastPathSegment.orEmpty().lowercase()
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                if (name.endsWith(".zip")) {
                    ThemeIO.readThemeZip(input)
                } else {
                    val raw = input.readBytes().toString(Charsets.UTF_8)
                    ThemeIO.decodeTheme(raw)?.let { Result.success(it) }
                        ?: Result.failure(IllegalArgumentException("this is not a RINGX theme file"))
                }
            } ?: Result.failure(IllegalArgumentException("could not open the file"))
        }.getOrElse { Result.failure(it) }

        text.onSuccess { theme ->
            onImportTheme(theme)
            say("Theme imported: button, rings and ${theme.presets.size} preset(s).")
        }.onFailure { error ->
            say("Import refused: ${error.message}", true)
        }
    }

    val importBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ThemeIO.decodeBackup(input.readBytes().toString(Charsets.UTF_8))
            }
        }.getOrNull().let { backup ->
            if (backup == null) {
                say("Import refused: not a RINGX preset backup", true)
            } else {
                onRestorePresets(backup.presets)
                say("Restored ${backup.presets.size} preset(s).")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 32.dp)
    ) {
        ScreenHeader(title = "Import / Export", subtitle = "Save a look, share it, bring it back", onBack = onBack)
        PreviewStage(button = button, ring = ring, settings = settings, height = 200)

        SectionLabel("Export")
        StageCard {
            ActionButton(
                text = "EXPORT THEME AS JSON",
                modifier = Modifier.fillMaxWidth(),
                filled = true,
                onClick = { exportJson.launch("ringx-theme.json") }
            )
            Spacer(Modifier.height(10.dp))
            ActionButton(
                text = "EXPORT THEME AS ZIP PACKAGE",
                modifier = Modifier.fillMaxWidth(),
                filled = true,
                onClick = { exportZip.launch("ringx-theme.zip") }
            )
            Spacer(Modifier.height(10.dp))
            ActionButton(
                text = "EXPORT A PICTURE (PNG)",
                modifier = Modifier.fillMaxWidth(),
                filled = false,
                onClick = { exportPng.launch("ringx-look.png") }
            )
            Spacer(Modifier.height(10.dp))
            ActionButton(
                text = "BACK UP ALL PRESETS",
                modifier = Modifier.fillMaxWidth(),
                filled = false,
                onClick = { exportBackup.launch("ringx-presets.json") }
            )
        }

        SectionLabel("Import")
        StageCard {
            ActionButton(
                text = "IMPORT THEME (JSON OR ZIP)",
                modifier = Modifier.fillMaxWidth(),
                filled = true,
                onClick = { importTheme.launch(arrayOf("application/json", "application/zip", "application/octet-stream", "*/*")) }
            )
            Spacer(Modifier.height(10.dp))
            ActionButton(
                text = "RESTORE PRESETS FROM BACKUP",
                modifier = Modifier.fillMaxWidth(),
                filled = false,
                onClick = { importBackup.launch(arrayOf("application/json", "*/*")) }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Imported packages are checked first: unsafe paths, executables and oversized files are refused, and only a RINGX theme file is read.",
                color = Color(Palette.MUTED),
                fontSize = 11.sp
            )
        }

        if (message.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                message,
                color = if (messageIsError) Color(Palette.RED) else Color(Palette.GREEN),
                fontSize = 12.sp
            )
        }
    }
}

private fun renderPreview(button: ButtonConfig, ring: RingConfig, settings: SettingsData): Bitmap {
    val size = 720
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Palette.BG)
    val contentAtOne = RingxRenderer.contentSizePx(button, ring, 1f, settings.ringOnButton)
    val density = if (contentAtOne > 0f) (size * 0.86f) / contentAtOne else 1f
    RingxRenderer.draw(
        canvas = canvas,
        cx = size / 2f,
        cy = size / 2f,
        buttonSizePx = button.sizeDp * density,
        button = button,
        ring = ring,
        settings = settings,
        timeMs = 0L,
        density = density,
        customIcon = IconStore.load(button.customIconPath)
    )
    return bitmap
}
