package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EditorSettings
import com.example.data.GitHubAccount
import com.example.data.ThemeMode
import com.example.ui.theme.CodeStudioThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SettingsScreen(
    settings: EditorSettings,
    githubAccount: GitHubAccount?,
    workspaceRoot: String,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onEditorFontSizeChange: (Float) -> Unit,
    onTabSizeChange: (Int) -> Unit,
    onWordWrapChange: (Boolean) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onShowLineNumbersChange: (Boolean) -> Unit,
    onShowMinimapChange: (Boolean) -> Unit,
    onTerminalFontSizeChange: (Float) -> Unit,
    onOpenGitHubAuth: () -> Unit,
    onClearRecentProjects: () -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.appBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(palette.railBg)
                .border(1.dp, palette.borderSubtle)
                .padding(horizontal = 8.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("Settings", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .widthIn(max = 820.dp),
        ) {
            // Appearance
            SettingsCard("Appearance") {
                Text("Theme Mode", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
                        )
                    }
                }
            }

            // Code Editor
            SettingsCard("Code Editor") {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Font Size (JetBrains Mono)", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text("${settings.editorFontSizeSp.toInt()} sp", fontFamily = JetBrainsMonoFontFamily, color = palette.accent)
                }
                Slider(
                    value = settings.editorFontSizeSp,
                    onValueChange = onEditorFontSizeChange,
                    valueRange = 10f..22f,
                )

                Text("Tab Size (spaces)", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4, 8).forEach { size ->
                        FilterChip(selected = settings.tabSize == size, onClick = { onTabSizeChange(size) }, label = { Text("$size spaces") })
                    }
                }

                SettingsToggle("Auto Save", "Automatically save changes after typing pauses", settings.autoSave, onAutoSaveChange)
                SettingsToggle("Word Wrap", "Wrap long lines inside editor viewport", settings.wordWrap, onWordWrapChange)
                SettingsToggle("Line Numbers", "Show line numbers and fold toggles gutter", settings.showLineNumbers, onShowLineNumbersChange)
                SettingsToggle("Code Minimap", "Show right-side overview minimap on wide tablets", settings.showMinimap, onShowMinimapChange)
            }

            // Terminal
            SettingsCard("Integrated Terminal") {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Terminal Font Size", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text("${settings.terminalFontSizeSp.toInt()} sp", fontFamily = JetBrainsMonoFontFamily, color = palette.accent)
                }
                Slider(
                    value = settings.terminalFontSizeSp,
                    onValueChange = onTerminalFontSizeChange,
                    valueRange = 9f..20f,
                )
            }

            // GitHub & Workspace
            SettingsCard("GitHub Account & Workspace") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            githubAccount?.let { "Connected as @${it.login}" } ?: "Not signed in to GitHub",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            "Tokens are protected by Android Keystore AES-256-GCM.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = onOpenGitHubAuth,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    ) { Text(if (githubAccount != null) "Manage" else "Sign In") }
                }

                Text("Local Workspace Path", style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
                Text(workspaceRoot, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = palette.textSecondary)

                OutlinedButton(onClick = onClearRecentProjects) {
                    Text("Clear Recent Projects List")
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.panelBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
            .padding(18.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun SettingsToggle(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
