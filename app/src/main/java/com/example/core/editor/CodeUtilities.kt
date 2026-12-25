package com.example.core.editor

import com.example.data.ProblemItem
import com.example.data.ProblemSeverity
import com.example.data.SyntaxLanguage
import org.json.JSONArray
import org.json.JSONObject

object CodeUtilities {

    /**
     * Finds the matching closing/opening bracket index for the bracket adjacent to cursorOffset.
     */
    fun findMatchingBracket(text: String, cursorOffset: Int): Pair<Int, Int>? {
        if (text.isEmpty()) return null
        val pairs = mapOf('(' to ')', '{' to '}', '[' to ']', ')' to '(', '}' to '{', ']' to '[')
        val openers = setOf('(', '{', '[')

        val candidate = when {
            cursorOffset in text.indices && text[cursorOffset] in pairs -> cursorOffset
            cursorOffset - 1 in text.indices && text[cursorOffset - 1] in pairs -> cursorOffset - 1
            else -> return null
        }

        val ch = text[candidate]
        val match = pairs[ch] ?: return null
        val forward = ch in openers
        var depth = 0
        var idx = candidate
        while (idx in text.indices) {
            val c = text[idx]
            if (c == ch) depth++
            else if (c == match) {
                depth--
                if (depth == 0) return candidate to idx
            }
            idx += if (forward) 1 else -1
        }
        return null
    }

    /**
     * Computes smart auto-indentation when inserting a newline after cursorOffset.
     */
    fun computeNewlineIndent(text: String, cursorOffset: Int, tabSize: Int): String {
        val lineStart = text.lastIndexOf('\n', (cursorOffset - 1).coerceAtLeast(0)).let {
            if (cursorOffset == 0 || it == -1) 0 else it + 1
        }
        val currentLine = text.substring(lineStart, cursorOffset.coerceIn(lineStart, text.length))
        val leadingSpaces = currentLine.takeWhile { it == ' ' || it == '\t' }
        val trimmed = currentLine.trimEnd()
        val extra = if (trimmed.endsWith("{") || trimmed.endsWith("(") || trimmed.endsWith("[") || trimmed.endsWith(":")) {
            " ".repeat(tabSize)
        } else {
            ""
        }
        return "\n$leadingSpaces$extra"
    }

    /**
     * Detects collapsible code block line numbers (1-indexed start line -> end line).
     */
    fun detectFoldRanges(text: String): Map<Int, Int> {
        val lines = text.lines()
        val ranges = mutableMapOf<Int, Int>()
        val stack = ArrayDeque<Int>()
        for (i in lines.indices) {
            val line = lines[i]
            val opens = line.count { it == '{' }
            val closes = line.count { it == '}' }
            repeat(opens) { stack.addLast(i + 1) }
            repeat(closes) {
                if (stack.isNotEmpty()) {
                    val start = stack.removeLast()
                    if (i + 1 - start >= 2) {
                        ranges[start] = maxOf(ranges[start] ?: 0, i + 1)
                    }
                }
            }
        }
        return ranges
    }

    /**
     * Formats supported languages (JSON pretty-print, brace-based indentation, XML indentation).
     */
    fun formatCode(text: String, language: SyntaxLanguage, tabSize: Int): Result<String> = runCatching {
        val unit = " ".repeat(tabSize.coerceIn(2, 8))
        when (language) {
            SyntaxLanguage.JSON -> {
                val trimmed = text.trim()
                if (trimmed.startsWith("[")) JSONArray(trimmed).toString(tabSize)
                else JSONObject(trimmed).toString(tabSize)
            }
            SyntaxLanguage.DART, SyntaxLanguage.KOTLIN, SyntaxLanguage.JAVA,
            SyntaxLanguage.GRADLE, SyntaxLanguage.JAVASCRIPT, SyntaxLanguage.CSS -> {
                var level = 0
                val out = mutableListOf<String>()
                for (raw in text.lines()) {
                    val trimmed = raw.trim()
                    if (trimmed.isEmpty()) {
                        out += ""
                        continue
                    }
                    if (trimmed.startsWith("}") || trimmed.startsWith(")") || trimmed.startsWith("]")) {
                        level = (level - 1).coerceAtLeast(0)
                    }
                    out += unit.repeat(level) + trimmed
                    val opens = trimmed.count { it == '{' }
                    val closes = trimmed.count { it == '}' }
                    val net = opens - closes
                    if (trimmed.startsWith("}")) {
                        level = (level + net + 1).coerceAtLeast(0)
                    } else {
                        level = (level + net).coerceAtLeast(0)
                    }
                }
                out.joinToString("\n")
            }
            SyntaxLanguage.XML, SyntaxLanguage.HTML -> {
                var level = 0
                val out = mutableListOf<String>()
                for (raw in text.lines()) {
                    val trimmed = raw.trim()
                    if (trimmed.isEmpty()) {
                        out += ""
                        continue
                    }
                    if (trimmed.startsWith("</")) level = (level - 1).coerceAtLeast(0)
                    out += unit.repeat(level) + trimmed
                    val isOpening = trimmed.startsWith("<") &&
                        !trimmed.startsWith("</") &&
                        !trimmed.startsWith("<?") &&
                        !trimmed.startsWith("<!") &&
                        !trimmed.endsWith("/>") &&
                        !trimmed.contains("</")
                    if (isOpening) level++
                }
                out.joinToString("\n")
            }
            else -> text
        }
    }

    /**
     * Fast local static problem checker for the active buffer.
     * Flags unmatched brackets, invalid JSON, and Git merge conflict markers.
     */
    fun analyzeProblems(
        filePath: String,
        relativePath: String,
        text: String,
        language: SyntaxLanguage,
    ): List<ProblemItem> {
        val problems = mutableListOf<ProblemItem>()
        val lines = text.lines()

        lines.forEachIndexed { idx, line ->
            if (line.startsWith("<<<<<<<") || line.startsWith(">>>>>>>")) {
                problems += ProblemItem(
                    filePath = filePath,
                    relativePath = relativePath,
                    line = idx + 1,
                    message = "Unresolved Git merge conflict marker",
                    severity = ProblemSeverity.ERROR,
                )
            }
            if (line.contains("TODO") || line.contains("FIXME")) {
                problems += ProblemItem(
                    filePath = filePath,
                    relativePath = relativePath,
                    line = idx + 1,
                    message = line.trim().take(80),
                    severity = ProblemSeverity.INFO,
                )
            }
        }

        if (language == SyntaxLanguage.JSON && text.isNotBlank()) {
            runCatching {
                val trimmed = text.trim()
                if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed)
            }.onFailure { ex ->
                problems += ProblemItem(
                    filePath = filePath,
                    relativePath = relativePath,
                    line = 1,
                    message = "JSON syntax error: ${ex.message}",
                    severity = ProblemSeverity.ERROR,
                )
            }
        }

        if (language in setOf(
                SyntaxLanguage.DART, SyntaxLanguage.KOTLIN, SyntaxLanguage.JAVA,
                SyntaxLanguage.GRADLE, SyntaxLanguage.JAVASCRIPT, SyntaxLanguage.CSS,
            )
        ) {
            var braces = 0
            var parens = 0
            for (ch in text) {
                when (ch) {
                    '{' -> braces++
                    '}' -> braces--
                    '(' -> parens++
                    ')' -> parens--
                }
            }
            if (braces != 0) {
                problems += ProblemItem(
                    filePath = filePath,
                    relativePath = relativePath,
                    line = lines.size,
                    message = if (braces > 0) "Missing $braces closing brace(s) '}'" else "Unexpected ${-braces} extra closing brace(s) '}'",
                    severity = ProblemSeverity.WARNING,
                )
            }
            if (parens != 0) {
                problems += ProblemItem(
                    filePath = filePath,
                    relativePath = relativePath,
                    line = lines.size,
                    message = if (parens > 0) "Missing $parens closing parenthesis ')'" else "Unexpected ${-parens} extra closing parenthesis ')'",
                    severity = ProblemSeverity.WARNING,
                )
            }
        }

        return problems
    }

    /**
     * Provides lightweight language-aware code completion suggestions based on the current word prefix.
     */
    fun getCompletions(text: String, cursorOffset: Int, language: SyntaxLanguage): List<String> {
        if (cursorOffset <= 0 || cursorOffset > text.length) return emptyList()
        var start = cursorOffset
        while (start > 0 && (text[start - 1].isLetterOrDigit() || text[start - 1] == '_' || text[start - 1] == '@')) {
            start--
        }
        val prefix = text.substring(start, cursorOffset)
        if (prefix.length < 2) return emptyList()

        val baseKeywords = when (language) {
            SyntaxLanguage.DART -> listOf(
                "StatefulWidget", "StatelessWidget", "BuildContext", "Widget", "Scaffold",
                "MaterialApp", "Column", "Row", "Container", "SizedBox", "Padding", "Center",
                "setState", "override", "async", "await", "Future", "Stream", "final", "const",
                "return", "import", "class", "extends", "required",
            )
            SyntaxLanguage.KOTLIN, SyntaxLanguage.GRADLE -> listOf(
                "Composable", "remember", "mutableStateOf", "LaunchedEffect", "Modifier",
                "Scaffold", "Column", "Row", "Box", "Surface", "Text", "Button", "override",
                "suspend", "private", "internal", "companion", "data class", "sealed class",
                "return", "import", "when", "fun", "val", "var",
            )
            SyntaxLanguage.JAVA -> listOf(
                "public", "private", "protected", "static", "final", "void", "class",
                "interface", "extends", "implements", "Override", "ArrayList", "HashMap", "String",
            )
            SyntaxLanguage.JAVASCRIPT -> listOf(
                "function", "const", "let", "return", "async", "await", "export", "import",
                "console.log", "document", "window", "Promise", "class",
            )
            SyntaxLanguage.PYTHON -> listOf(
                "def", "class", "import", "from", "return", "print", "async", "await",
                "enumerate", "range", "isinstance", "None", "True", "False",
            )
            SyntaxLanguage.XML, SyntaxLanguage.HTML -> listOf(
                "resources", "string", "vector", "LinearLayout", "FrameLayout", "div",
                "section", "button", "input", "header", "footer", "class=", "android:name=",
            )
            else -> emptyList()
        }

        val docWords = Regex("[A-Za-z_][A-Za-z0-9_]{2,}")
            .findAll(text.take(30_000))
            .map { it.value }
            .distinct()
            .toList()

        return (baseKeywords + docWords)
            .distinct()
            .filter { it.startsWith(prefix, ignoreCase = true) && it != prefix }
            .take(8)
    }

    fun lineAndColumnForOffset(text: String, offset: Int): Pair<Int, Int> {
        val safe = offset.coerceIn(0, text.length)
        var line = 1
        var lastNl = -1
        for (i in 0 until safe) {
            if (text[i] == '\n') {
                line++
                lastNl = i
            }
        }
        return line to (safe - lastNl)
    }

    fun offsetForLine(text: String, targetLine: Int): Int {
        if (targetLine <= 1) return 0
        var line = 1
        for (i in text.indices) {
            if (text[i] == '\n') {
                line++
                if (line == targetLine) return (i + 1).coerceAtMost(text.length)
            }
        }
        return text.length
    }
}
