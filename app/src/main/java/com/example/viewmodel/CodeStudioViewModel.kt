package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.editor.CodeUtilities
import com.example.core.git.GitHubAuthManager
import com.example.core.git.GitManager
import com.example.core.keystore.KeystoreManager
import com.example.core.terminal.TerminalEngine
import com.example.core.workspace.ProjectManager
import com.example.data.AppScreen
import com.example.data.BottomPanelTab
import com.example.data.ClipboardFileOp
import com.example.data.DeviceCodeResponse
import com.example.data.EditorSettings
import com.example.data.EditorTab
import com.example.data.FileNode
import com.example.data.GitHubAccount
import com.example.data.GitHubRepo
import com.example.data.GitStatusSnapshot
import com.example.data.KeystoreGenRequest
import com.example.data.KeystoreInfoResult
import com.example.data.KeystoreMetadataEntity
import com.example.data.KeystoreSection
import com.example.data.ProblemItem
import com.example.data.ProjectEntity
import com.example.data.ProjectType
import com.example.data.SearchMatchResult
import com.example.data.SidebarTab
import com.example.data.SyntaxLanguage
import com.example.data.TerminalLine
import com.example.data.TerminalLineKind
import com.example.data.TerminalSession
import com.example.data.ThemeMode
import com.example.data.db.AppDatabase
import com.example.data.db.LocalMetadataRepository
import com.example.data.prefs.SecureCredentialStore
import com.example.data.prefs.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class MainUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val sidebarTab: SidebarTab = SidebarTab.EXPLORER,
    val bottomPanelTab: BottomPanelTab = BottomPanelTab.TERMINAL,
    val keystoreSection: KeystoreSection = KeystoreSection.GENERATE,
    val showLeftSidebar: Boolean = true,
    val showRightGitPanel: Boolean = true,
    val showBottomPanel: Boolean = true,
    val bottomPanelExpanded: Boolean = false,
    val showFindBar: Boolean = false,
    val isBusy: Boolean = false,
    val busyMessage: String = "",
    val toastMessage: String? = null,
    // Project
    val activeProject: ProjectEntity? = null,
    val fileTree: FileNode? = null,
    val expandedFolders: Set<String> = emptySet(),
    val clipboardFileOp: ClipboardFileOp? = null,
    // Editor
    val openTabs: List<EditorTab> = emptyList(),
    val activeTabId: String? = null,
    val findQuery: String = "",
    val replaceQuery: String = "",
    val problems: List<ProblemItem> = emptyList(),
    val jumpToLineRequest: Pair<String, Int>? = null,
    // Search
    val projectSearchQuery: String = "",
    val searchResults: List<SearchMatchResult> = emptyList(),
    // Git & GitHub
    val gitStatus: GitStatusSnapshot = GitStatusSnapshot(),
    val gitDiffPreview: String? = null,
    val githubAccount: GitHubAccount? = null,
    val githubRepos: List<GitHubRepo> = emptyList(),
    val oauthDeviceState: DeviceCodeResponse? = null,
    val isGitBusy: Boolean = false,
    // Terminal
    val terminalSessions: List<TerminalSession> = emptyList(),
    val activeTerminalId: String? = null,
    // Output log
    val outputLogs: List<String> = emptyList(),
    // Keystore
    val keystoreInfo: KeystoreInfoResult? = null,
    val lastGeneratedKeystorePath: String? = null,
    val keystoreBusy: Boolean = false,
    val keystoreStatusMessage: String? = null,
    val keystoreIsError: Boolean = false,
) {
    val activeTab: EditorTab? get() = openTabs.find { it.id == activeTabId }
    val activeTerminal: TerminalSession? get() = terminalSessions.find { it.id == activeTerminalId }
}

class CodeStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val metadataRepo = LocalMetadataRepository(db)
    private val settingsRepo = SettingsRepository(application)
    val credentialStore = SecureCredentialStore(application)
    val projectManager = ProjectManager(application)
    val gitManager = GitManager()
    val gitHubAuth = GitHubAuthManager()
    val keystoreManager = KeystoreManager(application)
    private val terminalEngine = TerminalEngine(gitManager)

    private val lineIdCounter = AtomicLong(1L)
    private var autoSaveJob: Job? = null
    private var searchJob: Job? = null
    private var oauthPollJob: Job? = null

    val settings: StateFlow<EditorSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, EditorSettings())

    val recentProjects: StateFlow<List<ProjectEntity>> = metadataRepo.recentProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedKeystores: StateFlow<List<KeystoreMetadataEntity>> = metadataRepo.savedKeystores
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        val account = credentialStore.getGitHubAccount()
        _uiState.update { it.copy(githubAccount = account) }
        logOutput("Code Studio ready. Workspace: ${projectManager.workspacesRoot.absolutePath}")
        createNewTerminalSession(initialDir = projectManager.workspacesRoot.absolutePath)
    }

    // --- Navigation & Layout ---

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun setSidebarTab(tab: SidebarTab) {
        _uiState.update { state ->
            if (state.sidebarTab == tab && state.showLeftSidebar) {
                state.copy(showLeftSidebar = false)
            } else {
                state.copy(sidebarTab = tab, showLeftSidebar = true)
            }
        }
    }

    fun toggleLeftSidebar() = _uiState.update { it.copy(showLeftSidebar = !it.showLeftSidebar) }
    fun toggleRightGitPanel() = _uiState.update { it.copy(showRightGitPanel = !it.showRightGitPanel) }
    fun toggleBottomPanel() = _uiState.update { it.copy(showBottomPanel = !it.showBottomPanel) }
    fun toggleBottomExpanded() = _uiState.update { it.copy(bottomPanelExpanded = !it.bottomPanelExpanded, showBottomPanel = true) }
    fun setBottomPanelTab(tab: BottomPanelTab) = _uiState.update { it.copy(bottomPanelTab = tab, showBottomPanel = true) }
    fun setKeystoreSection(section: KeystoreSection) = _uiState.update { it.copy(keystoreSection = section) }
    fun toggleFindBar(show: Boolean? = null) = _uiState.update { it.copy(showFindBar = show ?: !it.showFindBar) }
    fun updateFindQuery(q: String) = _uiState.update { it.copy(findQuery = q) }
    fun updateReplaceQuery(q: String) = _uiState.update { it.copy(replaceQuery = q) }
    fun clearToast() = _uiState.update { it.copy(toastMessage = null) }
    fun clearJumpToLine() = _uiState.update { it.copy(jumpToLineRequest = null) }
    fun clearDiffPreview() = _uiState.update { it.copy(gitDiffPreview = null) }

    private fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    private fun logOutput(message: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _uiState.update { state ->
            state.copy(outputLogs = (state.outputLogs + "[$ts] $message").takeLast(400))
        }
    }

    // --- Project Management ---

    fun createProject(name: String, type: ProjectType) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Creating $name...") }
            projectManager.createProject(name, type).onSuccess { dir ->
                openProjectDirectory(dir, null)
                showToast("Created ${dir.name}")
                logOutput("Created ${type.label} project at ${dir.absolutePath}")
            }.onFailure {
                showToast(it.message ?: "Failed to create project.")
                logOutput("Error creating project: ${it.message}")
            }
            _uiState.update { it.copy(isBusy = false, busyMessage = "") }
        }
    }

    fun importZip(uri: Uri, displayName: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Extracting ZIP archive...") }
            projectManager.importZip(uri, displayName).onSuccess { dir ->
                openProjectDirectory(dir, null)
                showToast("Imported ${dir.name}")
                logOutput("Imported ZIP into ${dir.absolutePath}")
            }.onFailure {
                showToast(it.message ?: "ZIP import failed.")
                logOutput("ZIP import error: ${it.message}")
            }
            _uiState.update { it.copy(isBusy = false, busyMessage = "") }
        }
    }

    fun importSafFolder(treeUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Opening folder into workspace...") }
            projectManager.importSafFolder(treeUri).onSuccess { dir ->
                openProjectDirectory(dir, treeUri.toString())
                showToast("Opened ${dir.name}")
                logOutput("Imported SAF folder into ${dir.absolutePath}")
            }.onFailure {
                showToast(it.message ?: "Could not open folder.")
                logOutput("SAF folder error: ${it.message}")
            }
            _uiState.update { it.copy(isBusy = false, busyMessage = "") }
        }
    }

    fun exportActiveProjectZip(destUri: Uri) {
        val project = _uiState.value.activeProject ?: return
        exportProjectZip(project, destUri)
    }

    fun exportProjectZip(project: ProjectEntity, destUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Exporting ${project.name}.zip...") }
            projectManager.exportZip(File(project.path), destUri).onSuccess {
                showToast("Exported ${project.name}.zip")
                logOutput("Exported ZIP for ${project.name}")
            }.onFailure {
                showToast(it.message ?: "Export failed.")
                logOutput("Export error: ${it.message}")
            }
            _uiState.update { it.copy(isBusy = false, busyMessage = "") }
        }
    }

    fun openRecentProject(entity: ProjectEntity) {
        val dir = File(entity.path)
        if (!dir.exists() || !dir.isDirectory) {
            showToast("Project folder no longer exists on disk.")
            viewModelScope.launch { metadataRepo.removeProject(entity.path) }
            return
        }
        openProjectDirectory(dir, entity.safUri)
    }

    fun removeRecentProject(entity: ProjectEntity) {
        viewModelScope.launch {
            metadataRepo.removeProject(entity.path)
            if (_uiState.value.activeProject?.path == entity.path) {
                _uiState.update {
                    it.copy(
                        activeProject = null,
                        fileTree = null,
                        openTabs = emptyList(),
                        activeTabId = null,
                        gitStatus = GitStatusSnapshot(),
                    )
                }
            }
        }
    }

    private fun openProjectDirectory(dir: File, safUri: String?) {
        viewModelScope.launch {
            val type = projectManager.detectProjectType(dir)
            val entity = ProjectEntity(
                path = dir.absolutePath,
                name = dir.name,
                type = type.name,
                safUri = safUri,
                lastOpenedAt = System.currentTimeMillis(),
            )
            metadataRepo.recordProject(entity)
            val tree = projectManager.buildFileTree(dir)
            val defaultExpanded = mutableSetOf(dir.absolutePath)
            tree.children.filter { it.isDirectory }.take(4).forEach { defaultExpanded += it.path }

            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.EDITOR,
                    activeProject = entity,
                    fileTree = tree,
                    expandedFolders = defaultExpanded,
                    openTabs = emptyList(),
                    activeTabId = null,
                    problems = emptyList(),
                    terminalSessions = it.terminalSessions.mapIndexed { idx, s ->
                        if (idx == 0) s.copy(workingDir = dir.absolutePath) else s
                    },
                )
            }
            refreshGitStatus()

            // Open primary entry file automatically if found
            val starterCandidates = listOf("lib/main.dart", "README.md", "index.html", "main.py", "settings.gradle.kts")
            val firstFile = starterCandidates
                .map { File(dir, it) }
                .firstOrNull { it.isFile }
                ?: tree.children.firstOrNull { !it.isDirectory }?.file
            if (firstFile != null) {
                openFile(firstFile.absolutePath)
            }
        }
    }

    fun refreshFileTree() {
        val project = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val tree = projectManager.buildFileTree(File(project.path))
            _uiState.update { it.copy(fileTree = tree) }
            refreshGitStatus()
        }
    }

    fun toggleFolderExpanded(path: String) {
        _uiState.update { state ->
            val next = if (path in state.expandedFolders) {
                state.expandedFolders - path
            } else {
                state.expandedFolders + path
            }
            state.copy(expandedFolders = next)
        }
    }

    fun createFileInProject(parentDirPath: String, fileName: String) {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            projectManager.createFile(File(parentDirPath), fileName, root).onSuccess { file ->
                refreshFileTree()
                openFile(file.absolutePath)
                logOutput("Created file ${file.name}")
            }.onFailure {
                showToast(it.message ?: "Failed to create file.")
            }
        }
    }

    fun createFolderInProject(parentDirPath: String, folderName: String) {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            projectManager.createFolder(File(parentDirPath), folderName, root).onSuccess { folder ->
                _uiState.update { it.copy(expandedFolders = it.expandedFolders + parentDirPath + folder.absolutePath) }
                refreshFileTree()
                logOutput("Created folder ${folder.name}")
            }.onFailure {
                showToast(it.message ?: "Failed to create folder.")
            }
        }
    }

    fun renameEntry(targetPath: String, newName: String) {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            projectManager.renameEntry(File(targetPath), newName, root).onSuccess { moved ->
                _uiState.update { state ->
                    val updatedTabs = state.openTabs.map { tab ->
                        if (tab.path == targetPath) {
                            val rel = moved.canonicalPath.removePrefix(root.canonicalPath + File.separator).replace(File.separatorChar, '/')
                            tab.copy(
                                path = moved.absolutePath,
                                relativePath = rel,
                                name = moved.name,
                                language = SyntaxLanguage.fromFileName(moved.name),
                            )
                        } else tab
                    }
                    state.copy(openTabs = updatedTabs)
                }
                refreshFileTree()
                showToast("Renamed to ${moved.name}")
            }.onFailure {
                showToast(it.message ?: "Rename failed.")
            }
        }
    }

    fun deleteEntry(targetPath: String) {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            projectManager.deleteEntry(File(targetPath), root).onSuccess {
                _uiState.update { state ->
                    val remaining = state.openTabs.filterNot { it.path == targetPath || it.path.startsWith("$targetPath/") }
                    val nextActive = if (state.activeTabId != null && remaining.any { it.id == state.activeTabId }) {
                        state.activeTabId
                    } else remaining.lastOrNull()?.id
                    state.copy(openTabs = remaining, activeTabId = nextActive)
                }
                refreshFileTree()
                showToast("Deleted")
            }.onFailure {
                showToast(it.message ?: "Delete failed.")
            }
        }
    }

    fun setClipboardFile(sourcePath: String, isCut: Boolean) {
        _uiState.update { it.copy(clipboardFileOp = ClipboardFileOp(sourcePath, isCut)) }
        showToast(if (isCut) "Ready to move" else "Copied to clipboard")
    }

    fun pasteClipboardInto(targetDirPath: String) {
        val op = _uiState.value.clipboardFileOp ?: return
        moveOrCopyEntry(op.sourcePath, targetDirPath, op.isCut)
        if (op.isCut) _uiState.update { it.copy(clipboardFileOp = null) }
    }

    fun moveOrCopyEntry(sourcePath: String, targetDirPath: String, isMove: Boolean) {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            projectManager.copyOrMoveEntry(File(sourcePath), File(targetDirPath), isMove, root)
                .onSuccess { dest ->
                    refreshFileTree()
                    showToast(if (isMove) "Moved ${dest.name}" else "Copied ${dest.name}")
                }
                .onFailure {
                    showToast(it.message ?: "Operation failed.")
                }
        }
    }

    // --- Editor Operations ---

    fun openFile(filePath: String, jumpToLine: Int? = null) {
        val existing = _uiState.value.openTabs.find { it.path == filePath }
        if (existing != null) {
            _uiState.update {
                it.copy(
                    activeTabId = existing.id,
                    jumpToLineRequest = if (jumpToLine != null) existing.id to jumpToLine else it.jumpToLineRequest,
                )
            }
            return
        }
        val root = _uiState.value.activeProject?.let { File(it.path) }
        val file = File(filePath)
        if (!file.isFile) return
        viewModelScope.launch {
            projectManager.readTextFile(file).onSuccess { (content, isLarge) ->
                val rel = if (root != null) {
                    runCatching {
                        file.canonicalPath.removePrefix(root.canonicalPath + File.separator).replace(File.separatorChar, '/')
                    }.getOrDefault(file.name)
                } else file.name
                val lang = SyntaxLanguage.fromFileName(file.name)
                val tab = EditorTab(
                    path = file.absolutePath,
                    relativePath = rel,
                    name = file.name,
                    language = lang,
                    content = content,
                    savedContent = content,
                    isLargeFile = isLarge,
                )
                val fileProblems = CodeUtilities.analyzeProblems(tab.path, tab.relativePath, content, lang)
                _uiState.update { state ->
                    val otherProblems = state.problems.filterNot { it.filePath == tab.path }
                    state.copy(
                        openTabs = state.openTabs + tab,
                        activeTabId = tab.id,
                        problems = otherProblems + fileProblems,
                        jumpToLineRequest = if (jumpToLine != null) tab.id to jumpToLine else null,
                    )
                }
            }.onFailure {
                showToast(it.message ?: "Could not open file.")
            }
        }
    }

    fun selectTab(tabId: String) {
        _uiState.update { it.copy(activeTabId = tabId) }
    }

    fun closeTab(tabId: String) {
        val tab = _uiState.value.openTabs.find { it.id == tabId }
        if (tab != null && tab.isDirty && settings.value.autoSave) {
            saveTab(tab)
        }
        _uiState.update { state ->
            val nextTabs = state.openTabs.filterNot { it.id == tabId }
            val nextActive = if (state.activeTabId == tabId) nextTabs.lastOrNull()?.id else state.activeTabId
            state.copy(
                openTabs = nextTabs,
                activeTabId = nextActive,
                problems = state.problems.filterNot { p -> tab != null && p.filePath == tab.path },
            )
        }
    }

    fun updateActiveTabContent(newContent: String, newCursorOffset: Int, pushUndo: Boolean = true) {
        val activeId = _uiState.value.activeTabId ?: return
        _uiState.update { state ->
            val updated = state.openTabs.map { tab ->
                if (tab.id != activeId) tab
                else {
                    val contentChanged = newContent != tab.content
                    val nextUndo = if (pushUndo && contentChanged) {
                        (tab.undoStack + tab.content).takeLast(50)
                    } else tab.undoStack
                    val nextRedo = if (contentChanged && pushUndo) emptyList() else tab.redoStack
                    tab.copy(
                        content = newContent,
                        cursorOffset = newCursorOffset.coerceIn(0, newContent.length),
                        undoStack = nextUndo,
                        redoStack = nextRedo,
                    )
                }
            }
            val activeTab = updated.find { it.id == activeId }
            val nextProblems = if (activeTab != null && !activeTab.isLargeFile) {
                state.problems.filterNot { it.filePath == activeTab.path } +
                    CodeUtilities.analyzeProblems(activeTab.path, activeTab.relativePath, activeTab.content, activeTab.language)
            } else state.problems
            state.copy(openTabs = updated, problems = nextProblems)
        }

        if (settings.value.autoSave) {
            autoSaveJob?.cancel()
            autoSaveJob = viewModelScope.launch {
                delay(900)
                _uiState.value.activeTab?.let { if (it.isDirty) saveTab(it, silent = true) }
            }
        }
    }

    fun undoActiveTab() {
        val active = _uiState.value.activeTab ?: return
        if (active.undoStack.isEmpty()) return
        val prev = active.undoStack.last()
        _uiState.update { state ->
            state.copy(
                openTabs = state.openTabs.map { tab ->
                    if (tab.id == active.id) tab.copy(
                        content = prev,
                        undoStack = tab.undoStack.dropLast(1),
                        redoStack = tab.redoStack + tab.content,
                        cursorOffset = prev.length.coerceAtMost(tab.cursorOffset),
                    ) else tab
                }
            )
        }
    }

    fun redoActiveTab() {
        val active = _uiState.value.activeTab ?: return
        if (active.redoStack.isEmpty()) return
        val next = active.redoStack.last()
        _uiState.update { state ->
            state.copy(
                openTabs = state.openTabs.map { tab ->
                    if (tab.id == active.id) tab.copy(
                        content = next,
                        redoStack = tab.redoStack.dropLast(1),
                        undoStack = tab.undoStack + tab.content,
                        cursorOffset = next.length.coerceAtMost(tab.cursorOffset),
                    ) else tab
                }
            )
        }
    }

    fun saveActiveFile() {
        val active = _uiState.value.activeTab ?: return
        saveTab(active, silent = false)
    }

    private fun saveTab(tab: EditorTab, silent: Boolean = false) {
        viewModelScope.launch {
            projectManager.writeTextFile(File(tab.path), tab.content).onSuccess {
                _uiState.update { state ->
                    state.copy(
                        openTabs = state.openTabs.map { t ->
                            if (t.id == tab.id) t.copy(savedContent = tab.content) else t
                        }
                    )
                }
                if (!silent) showToast("Saved ${tab.name}")
                refreshGitStatus()
            }.onFailure {
                showToast("Save failed: ${it.message}")
            }
        }
    }

    fun formatActiveFile() {
        val active = _uiState.value.activeTab ?: return
        CodeUtilities.formatCode(active.content, active.language, settings.value.tabSize)
            .onSuccess { formatted ->
                if (formatted != active.content) {
                    updateActiveTabContent(formatted, 0, pushUndo = true)
                    showToast("Formatted ${active.name}")
                } else {
                    showToast("No formatting changes needed")
                }
            }
            .onFailure {
                showToast("Format failed: ${it.message}")
            }
    }

    fun replaceAllInActiveTab() {
        val active = _uiState.value.activeTab ?: return
        val query = _uiState.value.findQuery
        val replacement = _uiState.value.replaceQuery
        if (query.isEmpty()) return
        val count = Regex(Regex.escape(query), RegexOption.IGNORE_CASE).findAll(active.content).count()
        if (count == 0) {
            showToast("No matches found")
            return
        }
        val replaced = active.content.replace(query, replacement, ignoreCase = true)
        updateActiveTabContent(replaced, active.cursorOffset, pushUndo = true)
        showToast("Replaced $count occurrence(s)")
    }

    fun toggleFoldLine(lineNumber: Int) {
        val activeId = _uiState.value.activeTabId ?: return
        _uiState.update { state ->
            state.copy(
                openTabs = state.openTabs.map { tab ->
                    if (tab.id != activeId) tab
                    else {
                        val next = if (lineNumber in tab.foldedLines) {
                            tab.foldedLines - lineNumber
                        } else tab.foldedLines + lineNumber
                        tab.copy(foldedLines = next)
                    }
                }
            )
        }
    }

    fun jumpToLine(lineNumber: Int) {
        val active = _uiState.value.activeTab ?: return
        _uiState.update { it.copy(jumpToLineRequest = active.id to lineNumber) }
    }

    fun searchProject(query: String) {
        _uiState.update { it.copy(projectSearchQuery = query) }
        searchJob?.cancel()
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        if (query.length < 2) {
            _uiState.update { it.copy(searchResults = emptyList()) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(250)
            val hits = projectManager.searchInProject(root, query)
            _uiState.update { it.copy(searchResults = hits) }
        }
    }

    // --- Git & GitHub ---

    fun refreshGitStatus() {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            val status = gitManager.getStatus(root)
            _uiState.update { it.copy(gitStatus = status) }
        }
    }

    fun initGitRepo() {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isGitBusy = true) }
            gitManager.initRepo(root).onSuccess {
                refreshGitStatus()
                showToast("Initialized Git repository")
                logOutput("git init succeeded in ${root.name}")
            }.onFailure {
                showToast(it.message ?: "git init failed")
            }
            _uiState.update { it.copy(isGitBusy = false) }
        }
    }

    fun stageFile(relPath: String) = runGitOp("Staged $relPath") { root -> gitManager.stageFile(root, relPath) }
    fun unstageFile(relPath: String) = runGitOp("Unstaged $relPath") { root -> gitManager.unstageFile(root, relPath) }
    fun stageAll() = runGitOp("Staged all changes") { root -> gitManager.stageAll(root) }
    fun unstageAll() = runGitOp("Unstaged all changes") { root -> gitManager.unstageAll(root) }

    fun commitChanges(message: String) {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        val account = _uiState.value.githubAccount
        viewModelScope.launch {
            _uiState.update { it.copy(isGitBusy = true) }
            gitManager.commit(
                projectDir = root,
                message = message,
                authorName = account?.name ?: "Code Studio User",
                authorEmail = account?.email ?: "user@codestudio.local",
            ).onSuccess { sha ->
                showToast("Committed $sha")
                logOutput("Committed [$sha] $message")
                refreshGitStatus()
            }.onFailure {
                showToast(it.message ?: "Commit failed")
                logOutput("Commit error: ${it.message}")
            }
            _uiState.update { it.copy(isGitBusy = false) }
        }
    }

    fun pullChanges() {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isGitBusy = true) }
            gitManager.pull(root, credentialStore.getGitHubToken()).onSuccess { msg ->
                showToast(msg)
                logOutput("git pull: $msg")
                refreshFileTree()
            }.onFailure {
                showToast(it.message ?: "Pull failed")
                logOutput("git pull error: ${it.message}")
            }
            _uiState.update { it.copy(isGitBusy = false) }
        }
    }

    fun fetchChanges() {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isGitBusy = true) }
            gitManager.fetch(root, credentialStore.getGitHubToken()).onSuccess { msg ->
                showToast(msg)
                logOutput("git fetch: $msg")
                refreshGitStatus()
            }.onFailure {
                showToast(it.message ?: "Fetch failed")
            }
            _uiState.update { it.copy(isGitBusy = false) }
        }
    }

    fun pushChanges() {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isGitBusy = true) }
            gitManager.push(root, credentialStore.getGitHubToken()).onSuccess { msg ->
                showToast(msg)
                logOutput("git push: $msg")
                refreshGitStatus()
            }.onFailure {
                showToast(it.message ?: "Push failed")
                logOutput("git push error: ${it.message}")
            }
            _uiState.update { it.copy(isGitBusy = false) }
        }
    }

    fun createBranch(name: String) = runGitOp("Switched to new branch '$name'") { root ->
        gitManager.createBranch(root, name, checkout = true)
    }

    fun switchBranch(name: String) = runGitOp("Switched to '$name'") { root ->
        gitManager.switchBranch(root, name)
    }

    fun deleteBranch(name: String) = runGitOp("Deleted branch '$name'") { root ->
        gitManager.deleteBranch(root, name)
    }

    fun mergeBranch(name: String) {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isGitBusy = true) }
            gitManager.mergeBranch(root, name).onSuccess { msg ->
                showToast(msg)
                logOutput("git merge $name: $msg")
                refreshFileTree()
            }.onFailure {
                showToast(it.message ?: "Merge failed")
            }
            _uiState.update { it.copy(isGitBusy = false) }
        }
    }

    fun setRemoteOrigin(url: String) = runGitOp("Remote origin updated") { root ->
        gitManager.setRemoteUrl(root, "origin", url)
    }

    fun viewDiff(relativePath: String?) {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            val diff = gitManager.getDiff(root, relativePath)
            _uiState.update { it.copy(gitDiffPreview = diff.ifBlank { "No diff changes against HEAD." }) }
        }
    }

    fun resolveConflict(relativePath: String, keepOurs: Boolean) {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            gitManager.resolveConflict(root, relativePath, keepOurs).onSuccess {
                showToast("Resolved $relativePath (${if (keepOurs) "ours" else "theirs"})")
                refreshGitStatus()
                val fullPath = File(root, relativePath).absolutePath
                closeTab(_uiState.value.openTabs.find { it.path == fullPath }?.id ?: "")
                openFile(fullPath)
            }.onFailure {
                showToast(it.message ?: "Conflict resolution failed")
            }
        }
    }

    fun cloneRepository(url: String, folderName: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Cloning repository...") }
            val inferredName = folderName?.takeIf { it.isNotBlank() }
                ?: url.trimEnd('/').substringAfterLast('/').removeSuffix(".git")
            val dest = File(projectManager.workspacesRoot, projectManager.sanitizeSegment(inferredName))
            val finalDest = if (dest.exists()) File(projectManager.workspacesRoot, "${dest.name}_${System.currentTimeMillis() % 1000}") else dest
            gitManager.cloneRepository(
                remoteUrl = url,
                targetDir = finalDest,
                token = credentialStore.getGitHubToken(),
                onProgress = { msg -> _uiState.update { it.copy(busyMessage = msg) } },
            ).onSuccess { dir ->
                openProjectDirectory(dir, null)
                showToast("Cloned ${dir.name}")
                logOutput("Cloned $url into ${dir.absolutePath}")
            }.onFailure {
                finalDest.deleteRecursively()
                showToast(it.message ?: "Clone failed.")
                logOutput("Clone error: ${it.message}")
            }
            _uiState.update { it.copy(isBusy = false, busyMessage = "") }
        }
    }

    fun signInGitHubWithPat(token: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isGitBusy = true) }
            gitHubAuth.verifyPersonalAccessToken(token).onSuccess { account ->
                credentialStore.saveGitHubToken(token)
                credentialStore.saveGitHubAccount(account)
                _uiState.update { it.copy(githubAccount = account, oauthDeviceState = null) }
                showToast("Signed in as @${account.login}")
                logOutput("Authenticated GitHub account @${account.login}")
                loadGitHubRepos()
            }.onFailure {
                showToast(it.message ?: "GitHub sign-in failed")
            }
            _uiState.update { it.copy(isGitBusy = false) }
        }
    }

    fun startGitHubDeviceOAuth(clientId: String) {
        oauthPollJob?.cancel()
        viewModelScope.launch {
            credentialStore.saveOAuthClientId(clientId)
            gitHubAuth.requestDeviceCode(clientId).onSuccess { codeResp ->
                _uiState.update { it.copy(oauthDeviceState = codeResp) }
                oauthPollJob = viewModelScope.launch {
                    gitHubAuth.pollDeviceAccessToken(
                        clientId = clientId,
                        deviceCode = codeResp.deviceCode,
                        intervalSeconds = codeResp.intervalSeconds,
                    ).onSuccess { token ->
                        signInGitHubWithPat(token)
                    }.onFailure {
                        showToast(it.message ?: "OAuth failed")
                        _uiState.update { s -> s.copy(oauthDeviceState = null) }
                    }
                }
            }.onFailure {
                showToast(it.message ?: "Failed to request OAuth device code")
            }
        }
    }

    fun cancelGitHubOAuth() {
        oauthPollJob?.cancel()
        _uiState.update { it.copy(oauthDeviceState = null) }
    }

    fun loadGitHubRepos() {
        val token = credentialStore.getGitHubToken() ?: return
        viewModelScope.launch {
            gitHubAuth.fetchUserRepositories(token).onSuccess { repos ->
                _uiState.update { it.copy(githubRepos = repos) }
            }.onFailure {
                logOutput("Could not fetch GitHub repos: ${it.message}")
            }
        }
    }

    fun signOutGitHub() {
        credentialStore.clearGitHubCredentials()
        _uiState.update { it.copy(githubAccount = null, githubRepos = emptyList(), oauthDeviceState = null) }
        showToast("Signed out of GitHub")
    }

    private fun runGitOp(successMsg: String, block: suspend (File) -> Result<*>) {
        val root = _uiState.value.activeProject?.let { File(it.path) } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isGitBusy = true) }
            block(root).onSuccess {
                refreshFileTree()
                showToast(successMsg)
                logOutput(successMsg)
            }.onFailure {
                showToast(it.message ?: "Git operation failed")
                logOutput("Git error: ${it.message}")
            }
            _uiState.update { it.copy(isGitBusy = false) }
        }
    }

    // --- Integrated Terminal ---

    fun createNewTerminalSession(initialDir: String? = null) {
        val dir = initialDir
            ?: _uiState.value.activeProject?.path
            ?: projectManager.workspacesRoot.absolutePath
        val index = _uiState.value.terminalSessions.size + 1
        val session = TerminalSession(
            title = "Terminal $index",
            workingDir = dir,
            lines = listOf(
                TerminalLine(
                    id = lineIdCounter.getAndIncrement(),
                    text = "Code Studio Shell (sh + JGit) — type 'help' for commands",
                    kind = TerminalLineKind.SYSTEM,
                )
            ),
        )
        _uiState.update { state ->
            state.copy(
                terminalSessions = state.terminalSessions + session,
                activeTerminalId = session.id,
            )
        }
    }

    fun selectTerminalSession(id: String) = _uiState.update { it.copy(activeTerminalId = id) }

    fun closeTerminalSession(id: String) {
        terminalEngine.terminate(id)
        _uiState.update { state ->
            val remaining = state.terminalSessions.filterNot { it.id == id }
            val next = if (state.activeTerminalId == id) remaining.lastOrNull()?.id else state.activeTerminalId
            state.copy(terminalSessions = remaining, activeTerminalId = next)
        }
        if (_uiState.value.terminalSessions.isEmpty()) createNewTerminalSession()
    }

    fun clearActiveTerminal() {
        val id = _uiState.value.activeTerminalId ?: return
        _uiState.update { state ->
            state.copy(
                terminalSessions = state.terminalSessions.map { s ->
                    if (s.id == id) s.copy(lines = emptyList()) else s
                }
            )
        }
    }

    fun setTerminalEnvVar(key: String, value: String) {
        val id = _uiState.value.activeTerminalId ?: return
        val k = key.trim()
        if (k.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                terminalSessions = state.terminalSessions.map { s ->
                    if (s.id == id) s.copy(envVars = s.envVars + (k to value)) else s
                }
            )
        }
    }

    fun terminateActiveTerminalProcess() {
        val id = _uiState.value.activeTerminalId ?: return
        val stopped = terminalEngine.terminate(id)
        if (stopped) {
            appendTerminalLine(id, "^C (process terminated)", TerminalLineKind.SYSTEM)
        }
    }

    fun runTerminalCommand(command: String) {
        val session = _uiState.value.activeTerminal ?: return
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return
        val promptLabel = File(session.workingDir).name.ifEmpty { "/" }
        appendTerminalLine(session.id, "$promptLabel $ $trimmed", TerminalLineKind.COMMAND)

        _uiState.update { state ->
            state.copy(
                terminalSessions = state.terminalSessions.map { s ->
                    if (s.id == session.id) s.copy(
                        isRunning = true,
                        history = (s.history + trimmed).takeLast(100),
                    ) else s
                }
            )
        }

        val account = _uiState.value.githubAccount
        viewModelScope.launch {
            val result = terminalEngine.execute(
                sessionId = session.id,
                rawCommand = trimmed,
                workingDir = File(session.workingDir),
                envVars = session.envVars,
                githubToken = credentialStore.getGitHubToken(),
                authorName = account?.name ?: "Code Studio User",
                authorEmail = account?.email ?: "user@codestudio.local",
                onLine = { line, kind -> appendTerminalLine(session.id, line, kind) },
            )
            _uiState.update { state ->
                state.copy(
                    terminalSessions = state.terminalSessions.map { s ->
                        if (s.id == session.id) s.copy(
                            workingDir = result.newWorkingDir,
                            envVars = result.updatedEnv,
                            isRunning = false,
                            lines = if (result.clearScreen) emptyList() else s.lines,
                        ) else s
                    }
                )
            }
            if (result.filesChanged) refreshFileTree()
            else if (result.gitChanged) refreshGitStatus()
        }
    }

    private fun appendTerminalLine(sessionId: String, text: String, kind: TerminalLineKind) {
        val entry = TerminalLine(id = lineIdCounter.getAndIncrement(), text = text, kind = kind)
        _uiState.update { state ->
            state.copy(
                terminalSessions = state.terminalSessions.map { s ->
                    if (s.id == sessionId) s.copy(lines = (s.lines + entry).takeLast(600)) else s
                }
            )
        }
    }

    // --- Independent Keystore Manager ---

    fun generateKeystore(request: KeystoreGenRequest) {
        viewModelScope.launch {
            _uiState.update { it.copy(keystoreBusy = true, keystoreStatusMessage = null, keystoreIsError = false) }
            keystoreManager.generateKeystore(request).onSuccess { (meta, info) ->
                metadataRepo.saveKeystoreMetadata(meta)
                _uiState.update {
                    it.copy(
                        keystoreInfo = info,
                        lastGeneratedKeystorePath = meta.filePath,
                        keystoreStatusMessage = "Generated ${meta.fileName} (${meta.format}) successfully. Back up this file and password safely!",
                        keystoreIsError = false,
                        keystoreSection = KeystoreSection.VIEW_INFO,
                    )
                }
                logOutput("Generated ${meta.format} keystore: ${meta.fileName} (alias: ${meta.alias})")
            }.onFailure { ex ->
                _uiState.update {
                    it.copy(
                        keystoreStatusMessage = ex.message ?: "Keystore generation failed.",
                        keystoreIsError = true,
                    )
                }
            }
            _uiState.update { it.copy(keystoreBusy = false) }
        }
    }

    fun inspectAndVerifyKeystore(
        filePath: String,
        storePassword: String,
        alias: String?,
        keyPassword: String?,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(keystoreBusy = true, keystoreStatusMessage = null, keystoreIsError = false) }
            keystoreManager.inspectKeystore(
                file = File(filePath),
                storePassword = storePassword,
                aliasToVerify = alias?.takeIf { it.isNotBlank() },
                keyPassword = keyPassword?.takeIf { it.isNotBlank() },
            ).onSuccess { info ->
                val msg = when (info.verifiedKeyPassword) {
                    true -> "Verified keystore password, alias '${info.selectedAlias}', and key password."
                    false -> "Keystore opened, but key password for '${info.selectedAlias}' is incorrect."
                    null -> "Keystore opened successfully (${info.format})."
                }
                _uiState.update {
                    it.copy(
                        keystoreInfo = info,
                        keystoreStatusMessage = msg,
                        keystoreIsError = info.verifiedKeyPassword == false,
                    )
                }
            }.onFailure { ex ->
                _uiState.update {
                    it.copy(
                        keystoreStatusMessage = ex.message ?: "Verification failed.",
                        keystoreIsError = true,
                    )
                }
            }
            _uiState.update { it.copy(keystoreBusy = false) }
        }
    }

    fun importKeystoreFile(uri: Uri, displayName: String) {
        viewModelScope.launch {
            keystoreManager.importKeystore(uri, displayName).onSuccess { file ->
                _uiState.update {
                    it.copy(
                        lastGeneratedKeystorePath = file.absolutePath,
                        keystoreStatusMessage = "Imported ${file.name}. Open Verify to inspect certificate details.",
                        keystoreIsError = false,
                        keystoreSection = KeystoreSection.VERIFY,
                    )
                }
                logOutput("Imported keystore file: ${file.name}")
            }.onFailure {
                _uiState.update { s ->
                    s.copy(keystoreStatusMessage = it.message ?: "Import failed.", keystoreIsError = true)
                }
            }
        }
    }

    fun exportKeystoreFile(sourcePath: String, destUri: Uri) {
        viewModelScope.launch {
            keystoreManager.exportKeystore(File(sourcePath), destUri).onSuccess {
                _uiState.update {
                    it.copy(
                        keystoreStatusMessage = "Exported keystore successfully. Keep your backup in a secure location.",
                        keystoreIsError = false,
                    )
                }
                showToast("Keystore exported")
            }.onFailure {
                _uiState.update { s ->
                    s.copy(keystoreStatusMessage = it.message ?: "Export failed.", keystoreIsError = true)
                }
            }
        }
    }

    fun deleteKeystoreEntry(entry: KeystoreMetadataEntity) {
        viewModelScope.launch {
            File(entry.filePath).delete()
            metadataRepo.deleteKeystoreMetadata(entry.id)
            showToast("Deleted ${entry.fileName}")
        }
    }

    fun clearKeystoreMessage() = _uiState.update { it.copy(keystoreStatusMessage = null) }

    // --- Settings ---

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    fun setEditorFontSize(sizeSp: Float) = viewModelScope.launch { settingsRepo.setEditorFontSize(sizeSp) }
    fun setTabSize(spaces: Int) = viewModelScope.launch { settingsRepo.setTabSize(spaces) }
    fun setWordWrap(enabled: Boolean) = viewModelScope.launch { settingsRepo.setWordWrap(enabled) }
    fun setAutoSave(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAutoSave(enabled) }
    fun setShowLineNumbers(enabled: Boolean) = viewModelScope.launch { settingsRepo.setShowLineNumbers(enabled) }
    fun setShowMinimap(enabled: Boolean) = viewModelScope.launch { settingsRepo.setShowMinimap(enabled) }
    fun setTerminalFontSize(sizeSp: Float) = viewModelScope.launch { settingsRepo.setTerminalFontSize(sizeSp) }
    fun clearRecentProjects() = viewModelScope.launch {
        metadataRepo.clearRecentProjects()
        showToast("Cleared recent projects list")
    }
}
