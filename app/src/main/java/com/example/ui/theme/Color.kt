package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Dark Obsidian-Violet IDE Palette (matches reference mockup)
val DarkBackground = Color(0xFF0E0E18)
val DarkSurface = Color(0xFF141422)
val DarkSurfaceVariant = Color(0xFF1B1B2E)
val DarkSurfaceElevated = Color(0xFF222238)
val DarkBorder = Color(0xFF2D2D48)
val DarkBorderSubtle = Color(0xFF212136)

val AccentViolet = Color(0xFF7C5CFC)
val AccentVioletBright = Color(0xFF947BFF)
val AccentVioletContainer = Color(0xFF2D2459)
val AccentCyan = Color(0xFF4FC3F7)
val AccentEmerald = Color(0xFF2ECC71)
val AccentAmber = Color(0xFFF5B041)
val AccentRose = Color(0xFFFF6B81)
val AccentPink = Color(0xFFE879F9)

val DarkOnPrimary = Color(0xFFFFFFFF)
val DarkTextPrimary = Color(0xFFEDECF8)
val DarkTextSecondary = Color(0xFFA09FC0)
val DarkTextMuted = Color(0xFF6B6A8C)

// Light Studio IDE Palette
val LightBackground = Color(0xFFF4F5FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECEEF6)
val LightSurfaceElevated = Color(0xFFE3E6F2)
val LightBorder = Color(0xFFD0D5E6)
val LightBorderSubtle = Color(0xFFE1E4F0)

val LightPrimary = Color(0xFF5B3FE4)
val LightPrimaryContainer = Color(0xFFE6E0FF)
val LightTextPrimary = Color(0xFF151629)
val LightTextSecondary = Color(0xFF4F5370)
val LightTextMuted = Color(0xFF7B80A0)

// Semantic IDE & Syntax Token Palette
data class CodeStudioPalette(
    val isDark: Boolean,
    val appBg: Color,
    val railBg: Color,
    val panelBg: Color,
    val editorBg: Color,
    val terminalBg: Color,
    val elevatedBg: Color,
    val tabBarBg: Color,
    val tabActiveBg: Color,
    val border: Color,
    val borderSubtle: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val lineNumber: Color,
    val activeLineBg: Color,
    val selectionBg: Color,
    val searchMatchBg: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color,
    // File & Git colors
    val folderColor: Color,
    val gitAdded: Color,
    val gitModified: Color,
    val gitDeleted: Color,
    val gitUntracked: Color,
    val gitConflict: Color,
    // Syntax colors
    val syntaxKeyword: Color,
    val syntaxType: Color,
    val syntaxString: Color,
    val syntaxComment: Color,
    val syntaxNumber: Color,
    val syntaxFunction: Color,
    val syntaxAnnotation: Color,
    val syntaxTag: Color,
    val syntaxAttribute: Color,
    val syntaxOperator: Color,
    val syntaxPlain: Color,
    val terminalPrompt: Color,
    val terminalError: Color,
    val terminalSuccess: Color,
)

val DarkStudioPalette = CodeStudioPalette(
    isDark = true,
    appBg = DarkBackground,
    railBg = Color(0xFF11111D),
    panelBg = DarkSurface,
    editorBg = Color(0xFF0F101B),
    terminalBg = Color(0xFF0C0C15),
    elevatedBg = DarkSurfaceElevated,
    tabBarBg = Color(0xFF121220),
    tabActiveBg = Color(0xFF1D1D33),
    border = DarkBorder,
    borderSubtle = DarkBorderSubtle,
    accent = AccentViolet,
    accentSoft = AccentVioletContainer,
    accentBorder = Color(0xFF6B4EE6),
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    lineNumber = Color(0xFF5A5A7D),
    activeLineBg = Color(0xFF1A1A2E),
    selectionBg = Color(0x557C5CFC),
    searchMatchBg = Color(0x66F5B041),
    success = AccentEmerald,
    warning = AccentAmber,
    error = AccentRose,
    info = AccentCyan,
    folderColor = Color(0xFFF5B041),
    gitAdded = Color(0xFF3DD68C),
    gitModified = Color(0xFF4FC3F7),
    gitDeleted = Color(0xFFFF6B81),
    gitUntracked = Color(0xFFA78BFA),
    gitConflict = Color(0xFFFF9F43),
    syntaxKeyword = Color(0xFFC792EA),
    syntaxType = Color(0xFF4FC3F7),
    syntaxString = Color(0xFFC3E88D),
    syntaxComment = Color(0xFF6B7099),
    syntaxNumber = Color(0xFFF78C6C),
    syntaxFunction = Color(0xFF82AAFF),
    syntaxAnnotation = Color(0xFFF5B041),
    syntaxTag = Color(0xFFFF6B81),
    syntaxAttribute = Color(0xFFFFCB6B),
    syntaxOperator = Color(0xFF89DDFF),
    syntaxPlain = Color(0xFFDCDBF0),
    terminalPrompt = Color(0xFF3DD68C),
    terminalError = Color(0xFFFF6B81),
    terminalSuccess = Color(0xFF3DD68C),
)

val LightStudioPalette = CodeStudioPalette(
    isDark = false,
    appBg = LightBackground,
    railBg = Color(0xFFEBEDF5),
    panelBg = LightSurface,
    editorBg = Color(0xFFFAFBFD),
    terminalBg = Color(0xFFF0F2F9),
    elevatedBg = LightSurfaceElevated,
    tabBarBg = Color(0xFFECEEF6),
    tabActiveBg = Color(0xFFFFFFFF),
    border = LightBorder,
    borderSubtle = LightBorderSubtle,
    accent = LightPrimary,
    accentSoft = LightPrimaryContainer,
    accentBorder = Color(0xFF7B63EC),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    lineNumber = Color(0xFF8E93B0),
    activeLineBg = Color(0xFFEFF1FA),
    selectionBg = Color(0x385B3FE4),
    searchMatchBg = Color(0x55F59E0B),
    success = Color(0xFF15803D),
    warning = Color(0xFFB45309),
    error = Color(0xFFDC2626),
    info = Color(0xFF0284C7),
    folderColor = Color(0xFFD97706),
    gitAdded = Color(0xFF16A34A),
    gitModified = Color(0xFF0284C7),
    gitDeleted = Color(0xFFDC2626),
    gitUntracked = Color(0xFF7C3AED),
    gitConflict = Color(0xFFEA580C),
    syntaxKeyword = Color(0xFF7C3AED),
    syntaxType = Color(0xFF0369A1),
    syntaxString = Color(0xFF15803D),
    syntaxComment = Color(0xFF6E7596),
    syntaxNumber = Color(0xFFC2410C),
    syntaxFunction = Color(0xFF2563EB),
    syntaxAnnotation = Color(0xFFB45309),
    syntaxTag = Color(0xFFBE123C),
    syntaxAttribute = Color(0xFF9333EA),
    syntaxOperator = Color(0xFF0E7490),
    syntaxPlain = Color(0xFF1E2038),
    terminalPrompt = Color(0xFF15803D),
    terminalError = Color(0xFFDC2626),
    terminalSuccess = Color(0xFF15803D),
)
