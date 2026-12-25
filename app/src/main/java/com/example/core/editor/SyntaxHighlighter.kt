package com.example.core.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.SyntaxLanguage
import com.example.ui.theme.CodeStudioPalette

/**
 * Fast regex/scanner syntax highlighter supporting Dart, Kotlin, Java, XML, Gradle,
 * JSON, YAML, HTML, CSS, JavaScript, Python, Markdown, and Shell.
 */
object SyntaxHighlighter {

    private val DART_KEYWORDS = setOf(
        "import", "export", "library", "part", "class", "extends", "implements", "with", "mixin",
        "abstract", "enum", "typedef", "extension", "void", "var", "final", "const", "late",
        "dynamic", "required", "static", "if", "else", "for", "in", "while", "do", "switch",
        "case", "default", "break", "continue", "return", "try", "catch", "finally", "throw",
        "rethrow", "async", "await", "sync", "yield", "new", "this", "super", "true", "false",
        "null", "is", "as", "get", "set", "operator", "override", "show", "hide",
    )

    private val KOTLIN_JAVA_KEYWORDS = setOf(
        "package", "import", "class", "interface", "object", "fun", "val", "var", "const",
        "data", "sealed", "enum", "abstract", "open", "override", "private", "protected",
        "public", "internal", "companion", "suspend", "inline", "reified", "crossinline",
        "noinline", "tailrec", "operator", "infix", "lateinit", "by", "if", "else", "when",
        "for", "in", "while", "do", "return", "break", "continue", "try", "catch", "finally",
        "throw", "as", "is", "this", "super", "null", "true", "false", "void", "static",
        "final", "extends", "implements", "new", "throws", "synchronized", "volatile",
        "switch", "case", "default", "instanceof", "typealias", "init", "constructor",
    )

    private val JS_KEYWORDS = setOf(
        "import", "export", "from", "default", "function", "const", "let", "var", "return",
        "if", "else", "for", "of", "in", "while", "do", "switch", "case", "break", "continue",
        "try", "catch", "finally", "throw", "new", "class", "extends", "super", "this",
        "async", "await", "true", "false", "null", "undefined", "typeof", "instanceof",
        "interface", "type", "enum", "implements", "readonly",
    )

    private val PYTHON_KEYWORDS = setOf(
        "def", "class", "import", "from", "as", "return", "if", "elif", "else", "for", "in",
        "while", "break", "continue", "pass", "try", "except", "finally", "raise", "with",
        "yield", "lambda", "and", "or", "not", "is", "None", "True", "False", "async", "await",
        "global", "nonlocal", "assert", "del",
    )

    private val GRADLE_KEYWORDS = KOTLIN_JAVA_KEYWORDS + setOf(
        "plugins", "android", "dependencies", "defaultConfig", "buildTypes", "signingConfigs",
        "repositories", "implementation", "testImplementation", "androidTestImplementation",
        "debugImplementation", "api", "ksp", "alias", "include", "rootProject", "tasks",
        "compileOptions", "buildFeatures", "packaging",
    )

    private val SHELL_KEYWORDS = setOf(
        "if", "then", "else", "elif", "fi", "for", "in", "do", "done", "while", "case", "esac",
        "export", "local", "return", "echo", "exit", "function", "source", "cd", "set", "unset",
    )

    private val WORD_REGEX = Regex("[A-Za-z_][A-Za-z0-9_]*")
    private val NUMBER_REGEX = Regex("\\b(0x[0-9A-Fa-f]+|\\d+(\\.\\d+)?)([fFdDlL])?\\b")
    private val STRING_REGEX = Regex("\"\"\"[\\s\\S]*?\"\"\"|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'|`(?:\\\\.|[^`\\\\])*`")
    private val SLASH_COMMENT_REGEX = Regex("//[^\\n]*|/\\*[\\s\\S]*?\\*/")
    private val HASH_COMMENT_REGEX = Regex("#[^\\n]*")
    private val XML_COMMENT_REGEX = Regex("<!--[\\s\\S]*?-->")
    private val ANNOTATION_REGEX = Regex("@[A-Za-z_][A-Za-z0-9_.]*")
    private val XML_TAG_REGEX = Regex("</?[A-Za-z_:][A-Za-z0-9_.:-]*")
    private val XML_ATTR_REGEX = Regex("\\b([A-Za-z_:][A-Za-z0-9_.:-]*)(?=\\s*=)")
    private val YAML_KEY_REGEX = Regex("^(\\s*[A-Za-z0-9_.-]+)(?=:)", RegexOption.MULTILINE)
    private val JSON_KEY_REGEX = Regex("\"(?:\\\\.|[^\"\\\\])*\"(?=\\s*:)")
    private val CSS_PROP_REGEX = Regex("([a-zA-Z-]+)(?=\\s*:)")
    private val FUNC_CALL_REGEX = Regex("\\b([a-z_][A-Za-z0-9_]*)(?=\\s*\\()")
    private val MD_HEADER_REGEX = Regex("^#{1,6}\\s.*$", RegexOption.MULTILINE)

    fun highlight(
        text: String,
        language: SyntaxLanguage,
        palette: CodeStudioPalette,
        searchQuery: String = "",
        maxHighlightChars: Int = 80_000,
    ): AnnotatedString {
        if (text.isEmpty()) return AnnotatedString("")
        if (text.length > maxHighlightChars || language == SyntaxLanguage.PLAIN) {
            return buildAnnotatedString {
                append(text)
                addStyle(SpanStyle(color = palette.syntaxPlain), 0, text.length)
                applySearchHighlights(text, searchQuery, palette.searchMatchBg)
            }
        }

        return buildAnnotatedString {
            append(text)
            addStyle(SpanStyle(color = palette.syntaxPlain), 0, text.length)

            when (language) {
                SyntaxLanguage.XML, SyntaxLanguage.HTML -> {
                    XML_TAG_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxTag, fontWeight = FontWeight.Medium), it.range.first, it.range.last + 1)
                    }
                    XML_ATTR_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxAttribute), it.range.first, it.range.last + 1)
                    }
                    STRING_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxString), it.range.first, it.range.last + 1)
                    }
                    XML_COMMENT_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxComment, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
                    }
                }
                SyntaxLanguage.JSON -> {
                    NUMBER_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxNumber), it.range.first, it.range.last + 1)
                    }
                    Regex("\\b(true|false|null)\\b").findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxKeyword, fontWeight = FontWeight.SemiBold), it.range.first, it.range.last + 1)
                    }
                    STRING_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxString), it.range.first, it.range.last + 1)
                    }
                    JSON_KEY_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxType), it.range.first, it.range.last + 1)
                    }
                }
                SyntaxLanguage.YAML -> {
                    NUMBER_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxNumber), it.range.first, it.range.last + 1)
                    }
                    Regex("\\b(true|false|null|yes|no)\\b", RegexOption.IGNORE_CASE).findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxKeyword), it.range.first, it.range.last + 1)
                    }
                    YAML_KEY_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxType, fontWeight = FontWeight.Medium), it.range.first, it.range.last + 1)
                    }
                    STRING_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxString), it.range.first, it.range.last + 1)
                    }
                    HASH_COMMENT_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxComment, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
                    }
                }
                SyntaxLanguage.CSS -> {
                    CSS_PROP_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxType), it.range.first, it.range.last + 1)
                    }
                    NUMBER_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxNumber), it.range.first, it.range.last + 1)
                    }
                    Regex("#[0-9a-fA-F]{3,8}\\b").findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxAnnotation), it.range.first, it.range.last + 1)
                    }
                    STRING_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxString), it.range.first, it.range.last + 1)
                    }
                    SLASH_COMMENT_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxComment, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
                    }
                }
                SyntaxLanguage.MARKDOWN -> {
                    MD_HEADER_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxType, fontWeight = FontWeight.Bold), it.range.first, it.range.last + 1)
                    }
                    Regex("`[^`\\n]+`").findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxString), it.range.first, it.range.last + 1)
                    }
                    Regex("\\*\\*[^*\\n]+\\*\\*").findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxAnnotation, fontWeight = FontWeight.Bold), it.range.first, it.range.last + 1)
                    }
                    Regex("\\[[^\\]]+]\\([^)]+\\)").findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxFunction), it.range.first, it.range.last + 1)
                    }
                }
                else -> {
                    val keywords = when (language) {
                        SyntaxLanguage.DART -> DART_KEYWORDS
                        SyntaxLanguage.KOTLIN, SyntaxLanguage.JAVA -> KOTLIN_JAVA_KEYWORDS
                        SyntaxLanguage.GRADLE -> GRADLE_KEYWORDS
                        SyntaxLanguage.JAVASCRIPT -> JS_KEYWORDS
                        SyntaxLanguage.PYTHON -> PYTHON_KEYWORDS
                        SyntaxLanguage.SHELL -> SHELL_KEYWORDS
                        else -> emptySet()
                    }
                    NUMBER_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxNumber), it.range.first, it.range.last + 1)
                    }
                    FUNC_CALL_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxFunction), it.range.first, it.range.last + 1)
                    }
                    WORD_REGEX.findAll(text).forEach { match ->
                        val word = match.value
                        when {
                            word in keywords -> addStyle(
                                SpanStyle(color = palette.syntaxKeyword, fontWeight = FontWeight.Medium),
                                match.range.first,
                                match.range.last + 1,
                            )
                            word.first().isUpperCase() && word.any { it.isLowerCase() } -> addStyle(
                                SpanStyle(color = palette.syntaxType),
                                match.range.first,
                                match.range.last + 1,
                            )
                        }
                    }
                    ANNOTATION_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxAnnotation), it.range.first, it.range.last + 1)
                    }
                    STRING_REGEX.findAll(text).forEach {
                        addStyle(SpanStyle(color = palette.syntaxString), it.range.first, it.range.last + 1)
                    }
                    if (language == SyntaxLanguage.PYTHON || language == SyntaxLanguage.SHELL) {
                        HASH_COMMENT_REGEX.findAll(text).forEach {
                            addStyle(SpanStyle(color = palette.syntaxComment, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
                        }
                    } else {
                        SLASH_COMMENT_REGEX.findAll(text).forEach {
                            addStyle(SpanStyle(color = palette.syntaxComment, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
                        }
                    }
                }
            }

            applySearchHighlights(text, searchQuery, palette.searchMatchBg)
        }
    }

    private fun AnnotatedString.Builder.applySearchHighlights(
        text: String,
        query: String,
        bgColor: Color,
    ) {
        if (query.isBlank()) return
        var idx = text.indexOf(query, startIndex = 0, ignoreCase = true)
        var guard = 0
        while (idx >= 0 && guard < 300) {
            addStyle(SpanStyle(background = bgColor), idx, idx + query.length)
            idx = text.indexOf(query, startIndex = idx + query.length.coerceAtLeast(1), ignoreCase = true)
            guard++
        }
    }
}

class SyntaxVisualTransformation(
    private val language: SyntaxLanguage,
    private val palette: CodeStudioPalette,
    private val searchQuery: String,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = SyntaxHighlighter.highlight(text.text, language, palette, searchQuery)
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}
