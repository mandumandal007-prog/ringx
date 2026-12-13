package com.instinct.ringx.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

private val Context.ringxDataStore: DataStore<Preferences> by preferencesDataStore(name = "ringx")

class RingxStore private constructor(context: Context) {

    private val dataStore = context.applicationContext.ringxDataStore
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; isLenient = true }

    val button: Flow<ButtonConfig> = dataStore.data.map { prefs ->
        decode(prefs[KEY_BUTTON]) ?: ButtonConfig()
    }

    val ring: Flow<RingConfig> = dataStore.data.map { prefs ->
        decode(prefs[KEY_RING]) ?: RingConfig()
    }

    val presets: Flow<List<Preset>> = dataStore.data.map { prefs ->
        decode<List<Preset>>(prefs[KEY_PRESETS]) ?: emptyList()
    }

    val settings: Flow<SettingsData> = dataStore.data.map { prefs ->
        decode(prefs[KEY_SETTINGS]) ?: SettingsData()
    }

    val position: Flow<OverlayPos> = dataStore.data.map { prefs ->
        decode(prefs[KEY_POS]) ?: OverlayPos()
    }

    val lockPosition: Flow<OverlayPos> = dataStore.data.map { prefs ->
        decode(prefs[KEY_LOCK_POS]) ?: OverlayPos()
    }

    suspend fun buttonNow(): ButtonConfig = button.first()
    suspend fun ringNow(): RingConfig = ring.first()
    suspend fun settingsNow(): SettingsData = settings.first()
    suspend fun presetsNow(): List<Preset> = presets.first()

    suspend fun saveButton(config: ButtonConfig) {
        dataStore.edit { it[KEY_BUTTON] = json.encodeToString(ButtonConfig.serializer(), config) }
    }

    suspend fun saveRing(config: RingConfig) {
        dataStore.edit { it[KEY_RING] = json.encodeToString(RingConfig.serializer(), config) }
    }

    suspend fun saveSettings(settings: SettingsData) {
        dataStore.edit { it[KEY_SETTINGS] = json.encodeToString(SettingsData.serializer(), settings) }
    }

    suspend fun savePosition(pos: OverlayPos) {
        dataStore.edit { it[KEY_POS] = json.encodeToString(OverlayPos.serializer(), pos) }
    }

    suspend fun saveLockPosition(pos: OverlayPos) {
        dataStore.edit { it[KEY_LOCK_POS] = json.encodeToString(OverlayPos.serializer(), pos) }
    }

    suspend fun savePresets(list: List<Preset>) {
        dataStore.edit { it[KEY_PRESETS] = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(Preset.serializer()), list) }
    }

    suspend fun upsertPreset(preset: Preset) {
        val list = presetsNow().toMutableList()
        val index = list.indexOfFirst { it.id == preset.id }
        if (index >= 0) list[index] = preset else list.add(preset)
        savePresets(list)
    }

    suspend fun deletePreset(id: String) {
        savePresets(presetsNow().filterNot { it.id == id })
    }

    suspend fun toggleFavourite(id: String) {
        val list = presetsNow().map { if (it.id == id) it.copy(favourite = !it.favourite) else it }
        savePresets(list)
    }

    suspend fun renamePreset(id: String, name: String) {
        val list = presetsNow().map { if (it.id == id) it.copy(name = name) else it }
        savePresets(list)
    }

    suspend fun loadPreset(preset: Preset) {
        saveButton(preset.button)
        saveRing(preset.ring)
    }

    private inline fun <reified T> decode(raw: String?): T? {
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<T>(raw) }.getOrNull()
    }

    companion object {
        private val KEY_BUTTON = stringPreferencesKey("button_config")
        private val KEY_RING = stringPreferencesKey("ring_config")
        private val KEY_PRESETS = stringPreferencesKey("presets")
        private val KEY_SETTINGS = stringPreferencesKey("settings")
        private val KEY_POS = stringPreferencesKey("overlay_pos")
        private val KEY_LOCK_POS = stringPreferencesKey("overlay_lock_pos")

        @Volatile
        private var instance: RingxStore? = null

        fun get(context: Context): RingxStore =
            instance ?: synchronized(this) {
                instance ?: RingxStore(context).also { instance = it }
            }
    }
}
