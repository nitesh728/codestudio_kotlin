package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.File
import java.util.UUID

enum class AppScreen {
    HOME,
    EDITOR,
    KEYSTORE,
    SETTINGS,
}

enum class SidebarTab {
    EXPLORER,
    GIT,
    SEARCH,
}

enum class BottomPanelTab {
    TERMINAL,
    OUTPUT,
    PROBLEMS,
}

enum class KeystoreSection {
    GENERATE,
    VIEW_INFO,
    VERIFY,
    IMPORT_EXPORT,
    SAVED,
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class ProjectType(val label: String) {
    FLUTTER("Flutter"),
    ANDROID("Android"),
    KOTLIN("Kotlin"),
    WEB("Web"),
    PYTHON("Python"),
    OTHER("Project"),
}

enum class SyntaxLanguage(val label: String) {
    DART("Dart"),
    KOTLIN("Kotlin"),
    JAVA("Java"),
    XML("XML"),
    GRADLE("Gradle"),
    JSON("JSON"),
    YAML("YAML"),
    HTML("HTML"),
    CSS("CSS"),
    JAVASCRIPT("JavaScript"),
    PYTHON("Python"),
    MARKDOWN("Markdown"),
    SHELL("Shell"),
    PLAIN("Plain Text");

    companion object {
        fun fromFileName(name: String): SyntaxLanguage {
            val lower = name.lowercase()
            return when {
                lower.endsWith(".dart") -> DART
                lower.endsWith(".kt") || lower.endsWith(".kts") -> {
                    if (lower.contains("build.gradle") || lower.contains("settings.gradle")) GRADLE else KOTLIN
                }
                lower.endsWith(".java") -> JAVA
                lower.endsWith(".xml") || lower.endsWith(".svg") -> XML
                lower.endsWith(".gradle") -> GRADLE
                lower.endsWith(".json") || lower.endsWith(".arb") -> JSON
                lower.endsWith(".yaml") || lower.endsWith(".yml") -> YAML
                lower.endsWith(".html") || lower.endsWith(".htm") -> HTML
                lower.endsWith(".css") || lower.endsWith(".scss") -> CSS
                lower.endsWith(".js") || lower.endsWith(".jsx") || lower.endsWith(".mjs") ||
                    lower.endsWith(".ts") || lower.endsWith(".tsx") -> JAVASCRIPT
                lower.endsWith(".py") -> PYTHON
                lower.endsWith(".md") || lower.endsWith(".markdown") -> MARKDOWN
                lower.endsWith(".sh") || lower.endsWith(".bash") || lower == ".gitignore" || lower.endsWith(".properties") -> SHELL
                else -> PLAIN
            }
        }
    }
}

@Entity(tableName = "recent_projects")
data class ProjectEntity(
    @PrimaryKey val path: String,
    val name: String,
    val type: String,
    val safUri: String? = null,
    val lastOpenedAt: Long = System.currentTimeMillis(),
) {
    val projectType: ProjectType
        get() = runCatching { ProjectType.valueOf(type) }.getOrDefault(ProjectType.OTHER)
}

@Entity(tableName = "keystores")
data class KeystoreMetadataEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val filePath: String,
    val format: String,
    val alias: String,
    val subjectDn: String,
    val sha1: String,
    val sha256: String,
    val validFrom: Long,
    val validUntil: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

data class FileNode(
    val name: String,
    val path: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L,
    val children: List<FileNode> = emptyList(),
) {
    val file: File get() = File(path)
}

data class EditorTab(
    val id: String = UUID.randomUUID().toString(),
    val path: String,
    val relativePath: String,
    val name: String,
    val language: SyntaxLanguage,
    val content: String,
    val savedContent: String,
    val cursorOffset: Int = 0,
    val selectionEnd: Int = 0,
    val isLargeFile: Boolean = false,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
    val foldedLines: Set<Int> = emptySet(),
) {
    val isDirty: Boolean get() = content != savedContent
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
}

data class SearchMatchResult(
    val filePath: String,
    val relativePath: String,
    val fileName: String,
    val lineNumber: Int,
    val linePreview: String,
)

enum class GitChangeKind(val badge: String) {
    MODIFIED("M"),
    ADDED("A"),
    DELETED("D"),
    UNTRACKED("U"),
    CONFLICT("!"),
}

data class GitFileChange(
    val relativePath: String,
    val kind: GitChangeKind,
    val isStaged: Boolean,
)

data class GitCommitInfo(
    val shortId: String,
    val fullId: String,
    val author: String,
    val email: String,
    val timestampMs: Long,
    val message: String,
)

data class GitBranchInfo(
    val name: String,
    val isCurrent: Boolean,
    val isRemote: Boolean = false,
)

data class GitStatusSnapshot(
    val isGitRepo: Boolean = false,
    val currentBranch: String = "",
    val remoteUrl: String? = null,
    val aheadCount: Int = 0,
    val behindCount: Int = 0,
    val changes: List<GitFileChange> = emptyList(),
    val branches: List<GitBranchInfo> = emptyList(),
    val commits: List<GitCommitInfo> = emptyList(),
    val conflicts: List<String> = emptyList(),
    val fileStatusMap: Map<String, GitChangeKind> = emptyMap(),
) {
    val isClean: Boolean get() = isGitRepo && changes.isEmpty() && conflicts.isEmpty()
}

data class GitHubAccount(
    val login: String,
    val name: String,
    val email: String,
    val avatarUrl: String,
)

data class GitHubRepo(
    val fullName: String,
    val name: String,
    val description: String,
    val cloneUrl: String,
    val isPrivate: Boolean,
    val defaultBranch: String,
    val language: String,
)

data class DeviceCodeResponse(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val intervalSeconds: Int,
    val expiresInSeconds: Int,
)

enum class TerminalLineKind {
    COMMAND,
    OUTPUT,
    ERROR,
    SYSTEM,
}

data class TerminalLine(
    val id: Long,
    val text: String,
    val kind: TerminalLineKind = TerminalLineKind.OUTPUT,
)

data class TerminalSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val workingDir: String,
    val lines: List<TerminalLine> = emptyList(),
    val history: List<String> = emptyList(),
    val envVars: Map<String, String> = emptyMap(),
    val isRunning: Boolean = false,
)

enum class ProblemSeverity { ERROR, WARNING, INFO }

data class ProblemItem(
    val filePath: String,
    val relativePath: String,
    val line: Int,
    val message: String,
    val severity: ProblemSeverity,
)

data class EditorSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val editorFontSizeSp: Float = 13.5f,
    val tabSize: Int = 4,
    val wordWrap: Boolean = false,
    val autoSave: Boolean = true,
    val showLineNumbers: Boolean = true,
    val showMinimap: Boolean = true,
    val terminalFontSizeSp: Float = 12.5f,
    val workspaceDirPath: String = "",
)

data class KeystoreGenRequest(
    val fileName: String = "release_key.jks",
    val storePassword: String = "",
    val alias: String = "upload",
    val keyPassword: String = "",
    val validityYears: Int = 25,
    val keySizeBits: Int = 2048,
    val format: String = "JKS",
    val commonName: String = "",
    val organization: String = "",
    val organizationalUnit: String = "",
    val city: String = "",
    val state: String = "",
    val country: String = "IN",
)

data class KeystoreInfoResult(
    val filePath: String,
    val fileName: String,
    val format: String,
    val aliases: List<String>,
    val selectedAlias: String,
    val subjectDn: String,
    val issuerDn: String,
    val serialHex: String,
    val signatureAlgorithm: String,
    val publicKeyAlgorithm: String,
    val validFrom: Long,
    val validUntil: Long,
    val sha1: String,
    val sha256: String,
    val verifiedKeyPassword: Boolean? = null,
)

data class ClipboardFileOp(
    val sourcePath: String,
    val isCut: Boolean,
)
