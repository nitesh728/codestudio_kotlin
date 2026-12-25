package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.editor.CodeUtilities
import com.example.core.editor.SyntaxVisualTransformation
import com.example.data.EditorSettings
import com.example.data.EditorTab
import com.example.ui.theme.CodeStudioThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun EditorCodeView(
    tab: EditorTab,
    settings: EditorSettings,
    showFindBar: Boolean,
    findQuery: String,
    replaceQuery: String,
    jumpToLine: Int?,
    showMinimapArea: Boolean,
    onJumpHandled: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onReplaceQueryChange: (String) -> Unit,
    onReplaceAll: () -> Unit,
    onCloseFindBar: () -> Unit,
    onContentChange: (String, Int) -> Unit,
    onToggleFold: (Int) -> Unit,
    onSaveShortcut: () -> Unit,
    onUndoShortcut: () -> Unit,
    onRedoShortcut: () -> Unit,
    onFindShortcut: () -> Unit,
    onGoToLineShortcut: () -> Unit,
    onFormatShortcut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = CodeStudioThemeTokens.palette
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()

    var fieldValue by remember(tab.id) {
        mutableStateOf(TextFieldValue(tab.content, TextRange(tab.cursorOffset.coerceIn(0, tab.content.length))))
    }

    // Sync external edits (undo/redo/format/replace) cleanly
    LaunchedEffect(tab.content) {
        if (fieldValue.text != tab.content) {
            val safeCursor = fieldValue.selection.start.coerceIn(0, tab.content.length)
            fieldValue = TextFieldValue(tab.content, TextRange(safeCursor))
        }
    }

    val lines = remember(fieldValue.text) { fieldValue.text.lines() }
    val lineHeightSp = (settings.editorFontSizeSp * 1.5f)
    val lineCount = lines.size.coerceAtLeast(1)

    LaunchedEffect(jumpToLine) {
        if (jumpToLine != null) {
            val offset = CodeUtilities.offsetForLine(fieldValue.text, jumpToLine)
            fieldValue = fieldValue.copy(selection = TextRange(offset))
            val estRatio = ((jumpToLine - 1).toFloat() / lineCount.coerceAtLeast(1)).coerceIn(0f, 1f)
            vScroll.animateScrollTo((vScroll.maxValue * estRatio).toInt())
            onJumpHandled()
        }
    }

    val foldRanges = remember(fieldValue.text) {
        if (tab.isLargeFile) emptyMap() else CodeUtilities.detectFoldRanges(fieldValue.text)
    }
    val cursorPos = remember(fieldValue.text, fieldValue.selection.start) {
        CodeUtilities.lineAndColumnForOffset(fieldValue.text, fieldValue.selection.start)
    }
    val matchingBracket = remember(fieldValue.text, fieldValue.selection.start) {
        if (tab.isLargeFile) null else CodeUtilities.findMatchingBracket(fieldValue.text, fieldValue.selection.start)
    }
    val completions = remember(fieldValue.text, fieldValue.selection.start, tab.language) {
        if (tab.isLargeFile) emptyList() else CodeUtilities.getCompletions(fieldValue.text, fieldValue.selection.start, tab.language)
    }
    val syntaxTransformation = remember(tab.language, palette, findQuery, showFindBar) {
        SyntaxVisualTransformation(tab.language, palette, if (showFindBar) findQuery else "")
    }

    Column(modifier = modifier.background(palette.editorBg)) {
        // Collapsible Find & Replace Bar
        if (showFindBar) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panelBg)
                    .border(1.dp, palette.borderSubtle)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                OutlinedTextField(
                    value = findQuery,
                    onValueChange = onFindQueryChange,
                    placeholder = { Text("Find", fontSize = 12.sp) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = palette.textPrimary),
                    modifier = Modifier.weight(1f).testTag("editor_find_input"),
                )
                OutlinedTextField(
                    value = replaceQuery,
                    onValueChange = onReplaceQueryChange,
                    placeholder = { Text("Replace", fontSize = 12.sp) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = palette.textPrimary),
                    modifier = Modifier.weight(1f).testTag("editor_replace_input"),
                )
                Button(
                    onClick = onReplaceAll,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                ) {
                    Icon(Icons.Filled.FindReplace, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Replace All", fontSize = 12.sp)
                }
                IconButton(onClick = onCloseFindBar) {
                    Icon(Icons.Filled.Close, contentDescription = "Close find bar", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Main code area + optional minimap
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(vScroll),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Line numbers + fold gutter
                    if (settings.showLineNumbers) {
                        val gutterWidth = when {
                            lineCount >= 1000 -> 60.dp
                            lineCount >= 100 -> 52.dp
                            else -> 44.dp
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier
                                .width(gutterWidth)
                                .background(palette.editorBg)
                                .padding(top = 12.dp, bottom = 36.dp, end = 6.dp),
                        ) {
                            for (i in 1..lineCount) {
                                val isCurrentLine = i == cursorPos.first
                                val hasFold = i in foldRanges
                                val isFolded = i in tab.foldedLines
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier
                                        .height((lineHeightSp * 1.0f).dp)
                                        .fillMaxWidth()
                                        .let { m ->
                                            if (hasFold) m.clickable { onToggleFold(i) } else m
                                        },
                                ) {
                                    Text(
                                        text = "$i",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = (settings.editorFontSizeSp - 1f).sp,
                                        lineHeight = lineHeightSp.sp,
                                        color = if (isCurrentLine) palette.accent else palette.lineNumber,
                                        fontWeight = if (isCurrentLine) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                    if (hasFold) {
                                        Icon(
                                            if (isFolded) Icons.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowDown,
                                            contentDescription = "Toggle fold line $i",
                                            tint = palette.textMuted,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    } else {
                                        Spacer(Modifier.width(12.dp))
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(palette.borderSubtle),
                        )
                    }

                    // Editable syntax-highlighted source surface
                    val textBoxModifier = Modifier
                        .weight(1f)
                        .let { m -> if (!settings.wordWrap) m.horizontalScroll(hScroll) else m }
                        .padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 40.dp)
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when {
                                    event.isCtrlPressed && event.key == Key.S -> {
                                        onSaveShortcut(); true
                                    }
                                    event.isCtrlPressed && event.isShiftPressed && event.key == Key.Z -> {
                                        onRedoShortcut(); true
                                    }
                                    event.isCtrlPressed && event.key == Key.Z -> {
                                        onUndoShortcut(); true
                                    }
                                    event.isCtrlPressed && event.key == Key.Y -> {
                                        onRedoShortcut(); true
                                    }
                                    event.isCtrlPressed && event.key == Key.F && event.isShiftPressed -> {
                                        onFormatShortcut(); true
                                    }
                                    event.isCtrlPressed && event.key == Key.F -> {
                                        onFindShortcut(); true
                                    }
                                    event.isCtrlPressed && event.key == Key.G -> {
                                        onGoToLineShortcut(); true
                                    }
                                    event.key == Key.Tab -> {
                                        val spaces = " ".repeat(settings.tabSize)
                                        val s = fieldValue.selection.start
                                        val e = fieldValue.selection.end
                                        val next = fieldValue.text.replaceRange(s, e, spaces)
                                        fieldValue = TextFieldValue(next, TextRange(s + spaces.length))
                                        onContentChange(next, s + spaces.length)
                                        true
                                    }
                                    else -> false
                                }
                            } else false
                        }
                        .testTag("code_editor_input")

                    BasicTextField(
                        value = fieldValue,
                        onValueChange = { incoming ->
                            val old = fieldValue.text
                            val new = incoming.text
                            // Smart auto-indent when user presses Enter
                            if (new.length == old.length + 1 && incoming.selection.start > 0 && new[incoming.selection.start - 1] == '\n') {
                                val insertPos = incoming.selection.start - 1
                                val indent = CodeUtilities.computeNewlineIndent(old, insertPos, settings.tabSize)
                                val smartText = old.substring(0, insertPos) + indent + old.substring(insertPos)
                                val nextCursor = insertPos + indent.length
                                fieldValue = TextFieldValue(smartText, TextRange(nextCursor))
                                onContentChange(smartText, nextCursor)
                            } else {
                                fieldValue = incoming
                                if (new != old) {
                                    onContentChange(new, incoming.selection.start)
                                }
                            }
                        },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = settings.editorFontSizeSp.sp,
                            lineHeight = lineHeightSp.sp,
                            color = palette.syntaxPlain,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        visualTransformation = syntaxTransformation,
                        modifier = textBoxModifier,
                    )
                }
            }

            // Minimap strip on wide tablets
            if (showMinimapArea && settings.showMinimap && lines.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .width(68.dp)
                        .fillMaxHeight()
                        .background(palette.panelBg.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                ) {
                    val stepY = (size.height / lines.size.coerceAtLeast(40)).coerceIn(2f, 5f)
                    val maxDraw = (size.height / stepY).toInt()
                    for (i in 0 until minOf(lines.size, maxDraw)) {
                        val line = lines[i]
                        if (line.isBlank()) continue
                        val indent = line.takeWhile { it == ' ' }.length.coerceAtMost(24)
                        val barStart = indent * 1.4f
                        val barWidth = ((line.trim().length) * 1.2f).coerceIn(4f, size.width - barStart)
                        val color = when {
                            line.trim().startsWith("//") || line.trim().startsWith("#") -> palette.syntaxComment
                            line.contains("class ") || line.contains("fun ") || line.contains("Widget") -> palette.syntaxKeyword
                            line.contains("'") || line.contains("\"") -> palette.syntaxString
                            else -> palette.textMuted
                        }
                        drawRect(
                            color = color.copy(alpha = if (i + 1 == cursorPos.first) 0.95f else 0.45f),
                            topLeft = Offset(barStart, i * stepY),
                            size = Size(barWidth, (stepY * 0.6f).coerceAtLeast(1.5f)),
                        )
                    }
                }
            }
        }

        // Autocomplete suggestions strip
        if (completions.isNotEmpty()) {
            HorizontalDivider(color = palette.borderSubtle)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panelBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                items(completions) { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.elevatedBg,
                        modifier = Modifier
                            .clickable {
                                val cursor = fieldValue.selection.start
                                var wordStart = cursor
                                while (wordStart > 0 && (fieldValue.text[wordStart - 1].isLetterOrDigit() || fieldValue.text[wordStart - 1] == '_')) {
                                    wordStart--
                                }
                                val updated = fieldValue.text.replaceRange(wordStart, cursor, suggestion)
                                val nextCursor = wordStart + suggestion.length
                                fieldValue = TextFieldValue(updated, TextRange(nextCursor))
                                onContentChange(updated, nextCursor)
                            },
                    ) {
                        Text(
                            suggestion,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // Compact Editor Status Footer (Line/Col, Bracket match, Fold count, Language)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.tabBarBg)
                .border(1.dp, palette.borderSubtle)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text(
                "Ln ${cursorPos.first}, Col ${cursorPos.second}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = palette.textSecondary,
                modifier = Modifier.clickable { onGoToLineShortcut() },
            )
            Text(
                tab.language.label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent,
                fontWeight = FontWeight.Medium,
            )
            Text(
                "Spaces: ${settings.tabSize}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
            )
            if (matchingBracket != null) {
                val (a, b) = matchingBracket
                val matchLn = CodeUtilities.lineAndColumnForOffset(fieldValue.text, b).first
                Text(
                    "Bracket '${fieldValue.text[a]}' ↔ Ln $matchLn",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.info,
                )
            }
            if (tab.isLargeFile) {
                Text(
                    "Large file mode",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.warning,
                )
            }
            Spacer(Modifier.weight(1f))
            if (foldRanges.isNotEmpty()) {
                Text(
                    "${foldRanges.size} foldable blocks",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                )
            }
            Text(
                if (tab.isDirty) "● Modified" else "Saved",
                style = MaterialTheme.typography.labelSmall,
                color = if (tab.isDirty) palette.warning else palette.success,
            )
        }
    }
}
