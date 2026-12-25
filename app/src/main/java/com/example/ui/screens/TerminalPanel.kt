package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BottomPanelTab
import com.example.data.ProblemItem
import com.example.data.ProblemSeverity
import com.example.data.TerminalLineKind
import com.example.data.TerminalSession
import com.example.ui.theme.CodeStudioThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.io.File

@Composable
fun BottomWorkspacePanel(
    selectedTab: BottomPanelTab,
    isExpanded: Boolean,
    terminalSessions: List<TerminalSession>,
    activeTerminalId: String?,
    terminalFontSizeSp: Float,
    outputLogs: List<String>,
    problems: List<ProblemItem>,
    onSelectTab: (BottomPanelTab) -> Unit,
    onSelectTerminal: (String) -> Unit,
    onNewTerminal: () -> Unit,
    onCloseTerminal: (String) -> Unit,
    onRunCommand: (String) -> Unit,
    onClearTerminal: () -> Unit,
    onTerminateProcess: () -> Unit,
    onSetEnvVar: (String, String) -> Unit,
    onJumpToProblem: (ProblemItem) -> Unit,
    onToggleExpand: () -> Unit,
    onClosePanel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = CodeStudioThemeTokens.palette
    val activeSession = terminalSessions.find { it.id == activeTerminalId }
    var showEnvDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.terminalBg)
            .border(1.dp, palette.borderSubtle),
    ) {
        // Panel Header Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(palette.tabBarBg)
                .padding(horizontal = 8.dp),
        ) {
            PanelHeaderTab("Terminal", BottomPanelTab.TERMINAL, selectedTab, palette.accent, null) {
                onSelectTab(BottomPanelTab.TERMINAL)
            }
            PanelHeaderTab("Output", BottomPanelTab.OUTPUT, selectedTab, palette.info, outputLogs.size.takeIf { it > 0 }) {
                onSelectTab(BottomPanelTab.OUTPUT)
            }
            PanelHeaderTab("Problems", BottomPanelTab.PROBLEMS, selectedTab, if (problems.any { it.severity == ProblemSeverity.ERROR }) palette.error else palette.warning, problems.size.takeIf { it > 0 }) {
                onSelectTab(BottomPanelTab.PROBLEMS)
            }

            if (selectedTab == BottomPanelTab.TERMINAL) {
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onNewTerminal, modifier = Modifier.testTag("new_terminal_tab_button")) {
                    Icon(Icons.Filled.Add, contentDescription = "New terminal tab", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.weight(1f))

            if (selectedTab == BottomPanelTab.TERMINAL && activeSession != null) {
                if (activeSession.isRunning) {
                    IconButton(onClick = onTerminateProcess) {
                        Icon(Icons.Filled.Stop, contentDescription = "Terminate process", tint = palette.error, modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = { showEnvDialog = true }) {
                    Icon(Icons.Filled.Tune, contentDescription = "Environment variables", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onClearTerminal) {
                    Icon(Icons.Filled.Delete, contentDescription = "Clear terminal", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
            IconButton(onClick = onToggleExpand) {
                Icon(
                    if (isExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                    contentDescription = "Expand or shrink panel",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onClosePanel) {
                Icon(Icons.Filled.Close, contentDescription = "Close bottom panel", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
        }

        HorizontalDivider(color = palette.borderSubtle)

        when (selectedTab) {
            BottomPanelTab.TERMINAL -> {
                if (activeSession != null) {
                    TerminalTabContent(
                        sessions = terminalSessions,
                        active = activeSession,
                        fontSizeSp = terminalFontSizeSp,
                        onSelectSession = onSelectTerminal,
                        onCloseSession = onCloseTerminal,
                        onRunCommand = onRunCommand,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            BottomPanelTab.OUTPUT -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    items(outputLogs) { line ->
                        Text(
                            line,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (terminalFontSizeSp - 0.5f).sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(vertical = 1.dp),
                        )
                    }
                }
            }
            BottomPanelTab.PROBLEMS -> {
                if (problems.isEmpty()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Text("No problems detected in open buffers.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        items(problems) { problem ->
                            val icon = when (problem.severity) {
                                ProblemSeverity.ERROR -> Icons.Filled.Error
                                ProblemSeverity.WARNING -> Icons.Filled.Warning
                                ProblemSeverity.INFO -> Icons.Filled.Info
                            }
                            val tint = when (problem.severity) {
                                ProblemSeverity.ERROR -> palette.error
                                ProblemSeverity.WARNING -> palette.warning
                                ProblemSeverity.INFO -> palette.info
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onJumpToProblem(problem) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(problem.message, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "${problem.relativePath}:${problem.line}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = palette.textMuted,
                                )
                            }
                            HorizontalDivider(color = palette.borderSubtle)
                        }
                    }
                }
            }
        }
    }

    if (showEnvDialog) {
        var key by remember { mutableStateOf("") }
        var value by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEnvDialog = false },
            title = { Text("Terminal Environment Variables") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("Key (e.g. MY_FLAG)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Value") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    val current = activeSession?.envVars.orEmpty()
                    if (current.isNotEmpty()) {
                        HorizontalDivider(color = palette.borderSubtle)
                        current.forEach { (k, v) ->
                            Text("$k=$v", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = palette.textSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSetEnvVar(key, value)
                    showEnvDialog = false
                }, enabled = key.isNotBlank()) { Text("Set Variable") }
            },
            dismissButton = { TextButton(onClick = { showEnvDialog = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun PanelHeaderTab(
    label: String,
    tab: BottomPanelTab,
    selected: BottomPanelTab,
    accent: Color,
    badgeCount: Int?,
    onClick: () -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    val isActive = tab == selected
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) palette.accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isActive) accent else palette.textSecondary,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
        )
        if (badgeCount != null) {
            Text(
                "$badgeCount",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
            )
        }
    }
}

@Composable
private fun TerminalTabContent(
    sessions: List<TerminalSession>,
    active: TerminalSession,
    fontSizeSp: Float,
    onSelectSession: (String) -> Unit,
    onCloseSession: (String) -> Unit,
    onRunCommand: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = CodeStudioThemeTokens.palette
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var inputText by remember(active.id) { mutableStateOf("") }
    var historyIndex by remember(active.id) { mutableIntStateOf(-1) }

    LaunchedEffect(active.lines.size) {
        if (active.lines.isNotEmpty()) {
            listState.animateScrollToItem(active.lines.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Multi-terminal sub-tab strip + quick actions
        if (sessions.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panelBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                items(sessions, key = { it.id }) { session ->
                    val isSel = session.id == active.id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSel) palette.accentSoft else palette.elevatedBg)
                            .clickable { onSelectSession(session.id) }
                            .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = if (isSel) palette.accent else palette.textMuted, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(session.title, fontSize = 11.sp, color = if (isSel) palette.textPrimary else palette.textSecondary)
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close terminal",
                            tint = palette.textMuted,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(14.dp)
                                .clickable { onCloseSession(session.id) },
                        )
                    }
                }
            }
        }

        // Scrollable real output log
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            items(active.lines, key = { it.id }) { line ->
                val color = when (line.kind) {
                    TerminalLineKind.COMMAND -> palette.terminalPrompt
                    TerminalLineKind.ERROR -> palette.terminalError
                    TerminalLineKind.SYSTEM -> palette.info
                    TerminalLineKind.OUTPUT -> palette.textPrimary
                }
                Text(
                    line.text,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.38f).sp,
                    color = color,
                )
            }
        }

        // Command input bar + history recall + copy/paste
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panelBg)
                .border(1.dp, palette.borderSubtle)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                "${File(active.workingDir).name.ifEmpty { "/" }} $",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = fontSizeSp.sp,
                color = palette.terminalPrompt,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = inputText,
                onValueChange = { inputText = it },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = fontSizeSp.sp,
                    color = palette.textPrimary,
                ),
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (inputText.isNotBlank()) {
                        onRunCommand(inputText)
                        inputText = ""
                        historyIndex = -1
                    }
                }),
                decorationBox = { inner ->
                    if (inputText.isEmpty()) {
                        Text("Enter command (ls, pwd, git status, help)...", fontFamily = JetBrainsMonoFontFamily, fontSize = fontSizeSp.sp, color = palette.textMuted)
                    }
                    inner()
                },
                modifier = Modifier.weight(1f).testTag("terminal_command_input"),
            )
            IconButton(onClick = {
                if (active.history.isNotEmpty()) {
                    val nextIdx = (historyIndex + 1).coerceAtMost(active.history.lastIndex)
                    historyIndex = nextIdx
                    inputText = active.history[active.history.lastIndex - nextIdx]
                }
            }) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous command", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = {
                if (historyIndex > 0) {
                    historyIndex--
                    inputText = active.history[active.history.lastIndex - historyIndex]
                } else {
                    historyIndex = -1
                    inputText = ""
                }
            }) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next command", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = {
                val dump = active.lines.joinToString("\n") { it.text }
                clipboard.setText(AnnotatedString(dump))
            }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy output", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = {
                clipboard.getText()?.text?.let { pasted -> inputText += pasted.lineSequence().firstOrNull().orEmpty() }
            }) {
                Icon(Icons.Filled.ContentPaste, contentDescription = "Paste", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        onRunCommand(inputText)
                        inputText = ""
                        historyIndex = -1
                    }
                },
                modifier = Modifier.testTag("terminal_run_button"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Run command", tint = palette.accent, modifier = Modifier.size(20.dp))
            }
        }
    }
}
