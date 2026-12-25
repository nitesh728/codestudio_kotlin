package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.EditorSettings
import com.example.data.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

private val Context.settingsDataStore by preferencesDataStore(name = "code_studio_settings")

class SettingsRepository(private val context: Context) {

    private val defaultWorkspace = File(context.filesDir, "workspaces").apply { mkdirs() }.absolutePath

    val settings: Flow<EditorSettings> = context.settingsDataStore.data.map { prefs ->
        EditorSettings(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[KEY_THEME] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            editorFontSizeSp = prefs[KEY_EDITOR_FONT] ?: 13.5f,
            tabSize = prefs[KEY_TAB_SIZE] ?: 4,
            wordWrap = prefs[KEY_WORD_WRAP] ?: false,
            autoSave = prefs[KEY_AUTO_SAVE] ?: true,
            showLineNumbers = prefs[KEY_LINE_NUMBERS] ?: true,
            showMinimap = prefs[KEY_MINIMAP] ?: true,
            terminalFontSizeSp = prefs[KEY_TERMINAL_FONT] ?: 12.5f,
            workspaceDirPath = prefs[KEY_WORKSPACE_DIR] ?: defaultWorkspace,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[KEY_THEME] = mode.name }
    }

    suspend fun setEditorFontSize(sizeSp: Float) {
        context.settingsDataStore.edit { it[KEY_EDITOR_FONT] = sizeSp.coerceIn(10f, 24f) }
    }

    suspend fun setTabSize(spaces: Int) {
        context.settingsDataStore.edit { it[KEY_TAB_SIZE] = spaces.coerceIn(2, 8) }
    }

    suspend fun setWordWrap(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_WORD_WRAP] = enabled }
    }

    suspend fun setAutoSave(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_AUTO_SAVE] = enabled }
    }

    suspend fun setShowLineNumbers(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_LINE_NUMBERS] = enabled }
    }

    suspend fun setShowMinimap(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_MINIMAP] = enabled }
    }

    suspend fun setTerminalFontSize(sizeSp: Float) {
        context.settingsDataStore.edit { it[KEY_TERMINAL_FONT] = sizeSp.coerceIn(9f, 22f) }
    }

    companion object {
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_EDITOR_FONT = floatPreferencesKey("editor_font_size")
        private val KEY_TAB_SIZE = intPreferencesKey("tab_size")
        private val KEY_WORD_WRAP = booleanPreferencesKey("word_wrap")
        private val KEY_AUTO_SAVE = booleanPreferencesKey("auto_save")
        private val KEY_LINE_NUMBERS = booleanPreferencesKey("show_line_numbers")
        private val KEY_MINIMAP = booleanPreferencesKey("show_minimap")
        private val KEY_TERMINAL_FONT = floatPreferencesKey("terminal_font_size")
        private val KEY_WORKSPACE_DIR = stringPreferencesKey("workspace_dir")
    }
}
