package com.instinct.ringx.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class ThemeFile(
    val app: String = "RINGX",
    val themeVersion: Int = 1,
    val button: ButtonConfig = ButtonConfig(),
    val ring: RingConfig = RingConfig(),
    val presets: List<Preset> = emptyList()
)

@Serializable
data class PresetBackup(
    val app: String = "RINGX",
    val backupVersion: Int = 1,
    val presets: List<Preset> = emptyList()
)

object ThemeIO {

    const val THEME_ENTRY = "theme.json"
    private const val MAX_ENTRIES = 64
    private const val MAX_ENTRY_BYTES = 4L * 1024L * 1024L
    private val BLOCKED_EXTENSIONS = listOf(
        ".apk", ".dex", ".so", ".jar", ".sh", ".exe", ".bat", ".cmd", ".msi",
        ".dll", ".bin", ".class", ".py", ".js", ".vbs", ".ps1"
    )

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(theme: ThemeFile): String = json.encodeToString(ThemeFile.serializer(), theme)

    fun decodeTheme(text: String): ThemeFile? =
        runCatching { json.decodeFromString(ThemeFile.serializer(), text) }
            .getOrNull()
            ?.takeIf { it.app == "RINGX" && it.themeVersion in 1..10 }

    fun encodeBackup(backup: PresetBackup): String =
        json.encodeToString(PresetBackup.serializer(), backup)

    fun decodeBackup(text: String): PresetBackup? =
        runCatching { json.decodeFromString(PresetBackup.serializer(), text) }
            .getOrNull()
            ?.takeIf { it.app == "RINGX" && it.backupVersion in 1..10 }

    fun writeThemeZip(out: OutputStream, theme: ThemeFile) {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(THEME_ENTRY))
            zip.write(encode(theme).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("README.txt"))
            zip.write(
                "RINGX theme package. Import it from RINGX > Import / Export.\n".toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()
        }
    }

    /** Returns the theme, or a message explaining why the file was rejected. */
    fun readThemeZip(input: InputStream): Result<ThemeFile> {
        var entries = 0
        var themeText: String? = null
        ZipInputStream(input).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                entries++
                if (entries > MAX_ENTRIES) return Result.failure(IllegalArgumentException("too many files in the package"))
                val name = entry.name
                if (!isSafeEntryName(name)) return Result.failure(IllegalArgumentException("unsafe path in the package"))
                if (hasBlockedExtension(name)) return Result.failure(IllegalArgumentException("the package contains an executable file"))
                if (name.equals(THEME_ENTRY, ignoreCase = true)) {
                    val buffer = ByteArray(8192)
                    val builder = java.io.ByteArrayOutputStream()
                    var total = 0L
                    while (true) {
                        val read = zip.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_ENTRY_BYTES) return Result.failure(IllegalArgumentException("theme file is too large"))
                        builder.write(buffer, 0, read)
                    }
                    themeText = builder.toString("UTF-8")
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val text = themeText ?: return Result.failure(IllegalArgumentException("no theme.json inside the package"))
        val theme = decodeTheme(text) ?: return Result.failure(IllegalArgumentException("theme.json is not a RINGX theme"))
        return Result.success(theme)
    }

    fun isSafeEntryName(name: String): Boolean {
        if (name.isBlank()) return false
        if (name.startsWith("/") || name.startsWith("\\")) return false
        if (name.contains("..")) return false
        if (name.contains('\\')) return false
        if (name.contains(":")) return false
        if (name.length > 128) return false
        return true
    }

    fun hasBlockedExtension(name: String): Boolean {
        val lower = name.lowercase()
        return BLOCKED_EXTENSIONS.any { lower.endsWith(it) }
    }
}
