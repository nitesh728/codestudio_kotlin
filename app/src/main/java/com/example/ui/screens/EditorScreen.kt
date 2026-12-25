package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Difference
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BottomPanelTab
import com.example.data.EditorSettings
import com.example.data.FileNode
import com.example.data.GitChangeKind
import com.example.data.GitStatusSnapshot
import com.example.data.ProblemItem
import com.example.data.SidebarTab
import com.example.ui.components.BranchesDialog
import com.example.ui.components.CodeStudioLogoMark
import com.example.ui.components.CommitHistoryDialog
import com.example.ui.components.FileTypeIcon
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.CodeStudioThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.MainUiState

@Composable
fun EditorScreen(
    state: MainUiState,
    settings: EditorSettings,
    onNavigateHome: () -> Unit,
    onOpenKeystore: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGitHubAuth: () -> Unit,
    onExportZip: () -> Unit,
    onSelectSidebarTab: (SidebarTab) -> Unit,
    onToggleRightGitPanel: () -> Unit,
    onToggleBottomPanel: () -> Unit,
    onToggleBottomExpanded: () -> Unit,
    onSelectBottomTab: (BottomPanelTab) -> Unit,
    onRefreshTree: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onOpenFile: (String, Int?) -> Unit,
    onCreateFile: (String, String) -> Unit,
    onCreateFolder: (String, String) -> Unit,
    onRenameEntry: (String, String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onCopyFile: (String) -> Unit,
    onCutFile: (String) -> Unit,
    onPasteInto: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onContentChange: (String, Int) -> Unit,
    onToggleFold: (Int) -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFormat: () -> Unit,
    onToggleFindBar: (Boolean?) -> Unit,
    onFindQueryChange: (String) -> Unit,
    onReplaceQueryChange: (String) -> Unit,
    onReplaceAll: () -> Unit,
    onJumpHandled: () -> Unit,
    onJumpToLine: (Int) -> Unit,
    onSearchProject: (String) -> Unit,
    // Git
    onGitInit: () -> Unit,
    onGitStage: (String) -> Unit,
    onGitUnstage: (String) -> Unit,
    onGitStageAll: () -> Unit,
    onGitUnstageAll: () -> Unit,
    onGitCommit: (String) -> Unit,
    onGitPull: () -> Unit,
    onGitPush: () -> Unit,
    onGitFetch: () -> Unit,
    onGitCreateBranch: (String) -> Unit,
    onGitSwitchBranch: (String) -> Unit,
    onGitDeleteBranch: (String) -> Unit,
    onGitMergeBranch: (String) -> Unit,
    onGitSetRemote: (String) -> Unit,
    onGitViewDiff: (String?) -> Unit,
    onGitClearDiff: () -> Unit,
    onGitResolveConflict: (String, Boolean) -> Unit,
    // Terminal
    onSelectTerminal: (String) -> Unit,
    onNewTerminal: () -> Unit,
    onCloseTerminal: (String) -> Unit,
    onRunCommand: (String) -> Unit,
    onClearTerminal: () -> Unit,
    onTerminateProcess: () -> Unit,
    onSetEnvVar: (String, String) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    val density = LocalDensity.current
    var leftSidebarWidthDp by remember { mutableFloatStateOf(248f) }
    var rightPanelWidthDp by remember { mutableFloatStateOf(268f) }
    var bottomPanelHeightDp by remember { mutableFloatStateOf(210f) }

    var showProjectMenu by remember { mutableStateOf(false) }
    var newFileParentDir by remember { mutableStateOf<String?>(null) }
    var newFolderParentDir by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<FileNode?>(null) }
    var showGoToLineDialog by remember { mutableStateOf(false) }
    var showBranchesDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showRemoteDialog by remember { mutableStateOf(false) }

    val activeTab = state.activeTab
    val projectRootPath = state.activeProject?.path

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.appBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // --- Top IDE Toolbar ---
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(palette.railBg)
                .border(1.dp, palette.borderSubtle)
                .padding(horizontal = 8.dp),
        ) {
            IconButton(onClick = onNavigateHome, modifier = Modifier.testTag("editor_home_button")) {
                CodeStudioLogoMark(size = 28.dp)
            }
            Text(
                "Code Studio",
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Spacer(Modifier.width(12.dp))

            // Project Switcher Pill
            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.elevatedBg)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable { showProjectMenu = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.Folder, contentDescription = null, tint = palette.folderColor, modifier = Modifier.size(16.dp))
                    Text(
                        state.activeProject?.name ?: "No Project",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(Icons.Filled.ExpandMore, contentDescription = "Project menu", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = showProjectMenu, onDismissRequest = { showProjectMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Home / Switch Project") },
                        leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        onClick = { showProjectMenu = false; onNavigateHome() },
                    )
                    if (projectRootPath != null) {
                        DropdownMenuItem(
                            text = { Text("New File") },
                            leadingIcon = { Icon(Icons.Filled.NoteAdd, contentDescription = null) },
                            onClick = { showProjectMenu = false; newFileParentDir = projectRootPath },
                        )
                        DropdownMenuItem(
                            text = { Text("New Folder") },
                            leadingIcon = { Icon(Icons.Filled.CreateNewFolder, contentDescription = null) },
                            onClick = { showProjectMenu = false; newFolderParentDir = projectRootPath },
                        )
                        DropdownMenuItem(
                            text = { Text("Export Project ZIP") },
                            leadingIcon = { Icon(Icons.Filled.Archive, contentDescription = null) },
                            onClick = { showProjectMenu = false; onExportZip() },
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Primary toolbar actions
            ToolbarActionIcon(Icons.Filled.Save, "Save", enabled = activeTab?.isDirty == true, tint = if (activeTab?.isDirty == true) palette.accent else palette.textSecondary, onClick = onSave, tag = "toolbar_save")
            ToolbarActionIcon(Icons.AutoMirrored.Filled.Undo, "Undo", enabled = activeTab?.canUndo == true, onClick = onUndo, tag = "toolbar_undo")
            ToolbarActionIcon(Icons.AutoMirrored.Filled.Redo, "Redo", enabled = activeTab?.canRedo == true, onClick = onRedo, tag = "toolbar_redo")
            ToolbarActionIcon(Icons.Filled.AutoFixHigh, "Format", enabled = activeTab != null, onClick = onFormat, tag = "toolbar_format")
            ToolbarActionIcon(Icons.Filled.Search, "Find", enabled = activeTab != null, onClick = { onToggleFindBar(null) }, tag = "toolbar_find")
            ToolbarActionIcon(
                Icons.Filled.Sync,
                "Git Sync",
                tint = if (state.gitStatus.changes.isNotEmpty()) palette.info else palette.textSecondary,
                onClick = onToggleRightGitPanel,
                tag = "toolbar_git_sync",
            )
            ToolbarActionIcon(Icons.Filled.Terminal, "Toggle Terminal", tint = if (state.showBottomPanel) palette.accent else palette.textSecondary, onClick = onToggleBottomPanel, tag = "toolbar_terminal")
            ToolbarActionIcon(Icons.Filled.Settings, "Settings", onClick = onOpenSettings, tag = "toolbar_settings")
        }

        // --- Main Body Row: Rail + Left Sidebar + Editor + Optional Right Git Panel ---
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWideTablet = maxWidth >= 900.dp
            val showDockedGitPanel = isWideTablet && state.showRightGitPanel

            Row(modifier = Modifier.fillMaxSize()) {
                // Left Activity Rail
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(56.dp)
                        .fillMaxHeight()
                        .background(palette.railBg)
                        .border(1.dp, palette.borderSubtle)
                        .padding(vertical = 8.dp),
                ) {
                    ActivityRailButton(Icons.Filled.FolderOpen, "Explorer", state.showLeftSidebar && state.sidebarTab == SidebarTab.EXPLORER, "activity_explorer") {
                        onSelectSidebarTab(SidebarTab.EXPLORER)
                    }
                    ActivityRailButton(Icons.Filled.AccountTree, "Git", state.showLeftSidebar && state.sidebarTab == SidebarTab.GIT, "activity_git") {
                        if (isWideTablet) onToggleRightGitPanel() else onSelectSidebarTab(SidebarTab.GIT)
                    }
                    ActivityRailButton(Icons.Filled.Search, "Search", state.showLeftSidebar && state.sidebarTab == SidebarTab.SEARCH, "activity_search") {
                        onSelectSidebarTab(SidebarTab.SEARCH)
                    }
                    ActivityRailButton(Icons.Filled.Terminal, "Terminal", state.showBottomPanel, "activity_terminal") {
                        onToggleBottomPanel()
                    }
                    ActivityRailButton(Icons.Filled.Key, "Keystores", false, "activity_keystores") {
                        onOpenKeystore()
                    }
                    Spacer(Modifier.weight(1f))
                    ActivityRailButton(Icons.Filled.ViewSidebar, "Git Panel", state.showRightGitPanel, "activity_toggle_right") {
                        onToggleRightGitPanel()
                    }
                    ActivityRailButton(Icons.Filled.Settings, "Settings", false, "activity_settings") {
                        onOpenSettings()
                    }
                }

                // Left Resizable Sidebar
                if (state.showLeftSidebar) {
                    Box(
                        modifier = Modifier
                            .width(leftSidebarWidthDp.dp)
                            .fillMaxHeight()
                            .background(palette.panelBg),
                    ) {
                        when (state.sidebarTab) {
                            SidebarTab.EXPLORER -> FileExplorerSidebar(
                                tree = state.fileTree,
                                expandedFolders = state.expandedFolders,
                                gitStatusMap = state.gitStatus.fileStatusMap,
                                activeFilePath = activeTab?.path,
                                hasClipboard = state.clipboardFileOp != null,
                                onRefresh = onRefreshTree,
                                onToggleFolder = onToggleFolder,
                                onOpenFile = { path -> onOpenFile(path, null) },
                                onRequestNewFile = { dir -> newFileParentDir = dir },
                                onRequestNewFolder = { dir -> newFolderParentDir = dir },
                                onRequestRename = { node -> renameTarget = node },
                                onCopy = onCopyFile,
                                onCut = onCutFile,
                                onPaste = onPasteInto,
                                onDelete = onDeleteEntry,
                            )
                            SidebarTab.SEARCH -> ProjectSearchSidebar(
                                query = state.projectSearchQuery,
                                results = state.searchResults,
                                onQueryChange = onSearchProject,
                                onSelectResult = { path, line -> onOpenFile(path, line) },
                            )
                            SidebarTab.GIT -> GitInspectorPanel(
                                gitStatus = state.gitStatus,
                                isBusy = state.isGitBusy,
                                hasAccount = state.githubAccount != null,
                                onInitRepo = onGitInit,
                                onOpenAuth = onOpenGitHubAuth,
                                onStage = onGitStage,
                                onUnstage = onGitUnstage,
                                onStageAll = onGitStageAll,
                                onUnstageAll = onGitUnstageAll,
                                onCommit = onGitCommit,
                                onPull = onGitPull,
                                onPush = onGitPush,
                                onFetch = onGitFetch,
                                onOpenBranches = { showBranchesDialog = true },
                                onOpenHistory = { showHistoryDialog = true },
                                onOpenRemote = { showRemoteDialog = true },
                                onViewDiff = onGitViewDiff,
                                onResolveConflict = onGitResolveConflict,
                                onOpenFile = { rel ->
                                    projectRootPath?.let { onOpenFile("$it/$rel", null) }
                                },
                            )
                        }
                    }
                    // Drag resize handle
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(palette.borderSubtle)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    val deltaDp = with(density) { dragAmount.toDp().value }
                                    leftSidebarWidthDp = (leftSidebarWidthDp + deltaDp).coerceIn(180f, 380f)
                                }
                            },
                    )
                }

                // Center Column: Editor Tabs + Code View + Bottom Resizable Terminal Panel
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Editor Multi-Tab Bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .background(palette.tabBarBg)
                            .border(1.dp, palette.borderSubtle),
                    ) {
                        LazyRow(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            items(state.openTabs, key = { it.id }) { tab ->
                                val isActive = tab.id == state.activeTabId
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .background(if (isActive) palette.tabActiveBg else Color.Transparent)
                                        .let { m ->
                                            if (isActive) m.border(1.dp, palette.accent.copy(alpha = 0.65f)) else m
                                        }
                                        .clickable { onSelectTab(tab.id) }
                                        .padding(start = 12.dp, end = 6.dp),
                                ) {
                                    FileTypeIcon(tab.name, isDirectory = false, size = 14.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        tab.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isActive) palette.textPrimary else palette.textSecondary,
                                        maxLines = 1,
                                    )
                                    if (tab.isDirty) {
                                        Spacer(Modifier.width(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent),
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Close ${tab.name}",
                                        tint = palette.textMuted,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onCloseTab(tab.id) },
                                    )
                                }
                            }
                        }
                        if (projectRootPath != null) {
                            IconButton(onClick = { newFileParentDir = projectRootPath }) {
                                Icon(Icons.Filled.Add, contentDescription = "New file", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Active Code Editor or Welcome Placeholder
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (activeTab != null) {
                            EditorCodeView(
                                tab = activeTab,
                                settings = settings,
                                showFindBar = state.showFindBar,
                                findQuery = state.findQuery,
                                replaceQuery = state.replaceQuery,
                                jumpToLine = state.jumpToLineRequest?.takeIf { it.first == activeTab.id }?.second,
                                showMinimapArea = isWideTablet,
                                onJumpHandled = onJumpHandled,
                                onFindQueryChange = onFindQueryChange,
                                onReplaceQueryChange = onReplaceQueryChange,
                                onReplaceAll = onReplaceAll,
                                onCloseFindBar = { onToggleFindBar(false) },
                                onContentChange = onContentChange,
                                onToggleFold = onToggleFold,
                                onSaveShortcut = onSave,
                                onUndoShortcut = onUndo,
                                onRedoShortcut = onRedo,
                                onFindShortcut = { onToggleFindBar(true) },
                                onGoToLineShortcut = { showGoToLineDialog = true },
                                onFormatShortcut = onFormat,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize().background(palette.editorBg),
                            ) {
                                CodeStudioLogoMark(size = 56.dp)
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    if (state.activeProject != null) "Select a file from Explorer to start editing"
                                    else "Open or import a project from Home",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textSecondary,
                                )
                                Spacer(Modifier.height(8.dp))
                                if (state.activeProject != null) {
                                    OutlinedButton(onClick = { newFileParentDir = projectRootPath }) {
                                        Icon(Icons.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Create New File")
                                    }
                                } else {
                                    Button(onClick = onNavigateHome) { Text("Back to Home") }
                                }
                            }
                        }
                    }

                    // Bottom Resizable Terminal / Output / Problems Panel
                    if (state.showBottomPanel) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(palette.borderSubtle)
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures { _, dragAmount ->
                                        val deltaDp = with(density) { dragAmount.toDp().value }
                                        bottomPanelHeightDp = (bottomPanelHeightDp - deltaDp).coerceIn(120f, 440f)
                                    }
                                },
                        )
                        val resolvedHeight = if (state.bottomPanelExpanded) 380.dp else bottomPanelHeightDp.dp
                        BottomWorkspacePanel(
                            selectedTab = state.bottomPanelTab,
                            isExpanded = state.bottomPanelExpanded,
                            terminalSessions = state.terminalSessions,
                            activeTerminalId = state.activeTerminalId,
                            terminalFontSizeSp = settings.terminalFontSizeSp,
                            outputLogs = state.outputLogs,
                            problems = state.problems,
                            onSelectTab = onSelectBottomTab,
                            onSelectTerminal = onSelectTerminal,
                            onNewTerminal = onNewTerminal,
                            onCloseTerminal = onCloseTerminal,
                            onRunCommand = onRunCommand,
                            onClearTerminal = onClearTerminal,
                            onTerminateProcess = onTerminateProcess,
                            onSetEnvVar = onSetEnvVar,
                            onJumpToProblem = { p: ProblemItem -> onOpenFile(p.filePath, p.line) },
                            onToggleExpand = onToggleBottomExpanded,
                            onClosePanel = onToggleBottomPanel,
                            modifier = Modifier.height(resolvedHeight),
                        )
                    }
                }

                // Right Docked Git Panel on wide tablets (matches reference screenshot!)
                if (showDockedGitPanel) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(palette.borderSubtle)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    val deltaDp = with(density) { dragAmount.toDp().value }
                                    rightPanelWidthDp = (rightPanelWidthDp - deltaDp).coerceIn(220f, 380f)
                                }
                            },
                    )
                    Box(
                        modifier = Modifier
                            .width(rightPanelWidthDp.dp)
                            .fillMaxHeight()
                            .background(palette.panelBg),
                    ) {
                        GitInspectorPanel(
                            gitStatus = state.gitStatus,
                            isBusy = state.isGitBusy,
                            hasAccount = state.githubAccount != null,
                            onInitRepo = onGitInit,
                            onOpenAuth = onOpenGitHubAuth,
                            onStage = onGitStage,
                            onUnstage = onGitUnstage,
                            onStageAll = onGitStageAll,
                            onUnstageAll = onGitUnstageAll,
                            onCommit = onGitCommit,
                            onPull = onGitPull,
                            onPush = onGitPush,
                            onFetch = onGitFetch,
                            onOpenBranches = { showBranchesDialog = true },
                            onOpenHistory = { showHistoryDialog = true },
                            onOpenRemote = { showRemoteDialog = true },
                            onViewDiff = onGitViewDiff,
                            onResolveConflict = onGitResolveConflict,
                            onOpenFile = { rel ->
                                projectRootPath?.let { onOpenFile("$it/$rel", null) }
                            },
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    newFileParentDir?.let { dir ->
        TextInputDialog(
            title = "New File",
            label = "File name (e.g. main.dart)",
            confirmLabel = "Create",
            onDismiss = { newFileParentDir = null },
            onConfirm = { name ->
                onCreateFile(dir, name)
                newFileParentDir = null
            },
        )
    }
    newFolderParentDir?.let { dir ->
        TextInputDialog(
            title = "New Folder",
            label = "Folder name",
            confirmLabel = "Create",
            onDismiss = { newFolderParentDir = null },
            onConfirm = { name ->
                onCreateFolder(dir, name)
                newFolderParentDir = null
            },
        )
    }
    renameTarget?.let { node ->
        TextInputDialog(
            title = "Rename",
            label = "New name",
            initialValue = node.name,
            confirmLabel = "Rename",
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                onRenameEntry(node.path, newName)
                renameTarget = null
            },
        )
    }
    if (showGoToLineDialog) {
        TextInputDialog(
            title = "Go to Line",
            label = "Line number",
            initialValue = "1",
            confirmLabel = "Jump",
            onDismiss = { showGoToLineDialog = false },
            onConfirm = { str ->
                str.toIntOrNull()?.let { onJumpToLine(it) }
                showGoToLineDialog = false
            },
        )
    }
    if (showBranchesDialog) {
        BranchesDialog(
            branches = state.gitStatus.branches,
            onSwitch = onGitSwitchBranch,
            onCreate = onGitCreateBranch,
            onMerge = onGitMergeBranch,
            onDelete = onGitDeleteBranch,
            onDismiss = { showBranchesDialog = false },
        )
    }
    if (showHistoryDialog) {
        CommitHistoryDialog(
            commits = state.gitStatus.commits,
            onDismiss = { showHistoryDialog = false },
        )
    }
    if (showRemoteDialog) {
        TextInputDialog(
            title = "Configure Remote Origin",
            label = "GitHub HTTPS URL",
            initialValue = state.gitStatus.remoteUrl.orEmpty(),
            placeholder = "https://github.com/owner/repo.git",
            confirmLabel = "Save Remote",
            onDismiss = { showRemoteDialog = false },
            onConfirm = { url ->
                onGitSetRemote(url)
                showRemoteDialog = false
            },
        )
    }
    state.gitDiffPreview?.let { diffText ->
        AlertDialog(
            onDismissRequest = onGitClearDiff,
            title = { Text("Git Diff") },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(diffText.lines()) { line ->
                        val color = when {
                            line.startsWith("+") && !line.startsWith("+++") -> palette.gitAdded
                            line.startsWith("-") && !line.startsWith("---") -> palette.gitDeleted
                            line.startsWith("@@") -> palette.info
                            else -> palette.textSecondary
                        }
                        Text(line, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = color)
                    }
                }
            },
            confirmButton = { TextButton(onClick = onGitClearDiff) { Text("Close") } },
        )
    }
}

@Composable
private fun ToolbarActionIcon(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    tint: Color? = null,
    onClick: () -> Unit,
    tag: String,
) {
    val palette = CodeStudioThemeTokens.palette
    val resolvedTint = tint ?: if (enabled) palette.textSecondary else palette.textMuted.copy(alpha = 0.45f)
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.testTag(tag)) {
        Icon(icon, contentDescription = label, tint = resolvedTint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun ActivityRailButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(vertical = 3.dp)
            .size(44.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (active) palette.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) Color.White else palette.textSecondary,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun FileExplorerSidebar(
    tree: FileNode?,
    expandedFolders: Set<String>,
    gitStatusMap: Map<String, GitChangeKind>,
    activeFilePath: String?,
    hasClipboard: Boolean,
    onRefresh: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onRequestNewFile: (String) -> Unit,
    onRequestNewFolder: (String) -> Unit,
    onRequestRename: (FileNode) -> Unit,
    onCopy: (String) -> Unit,
    onCut: (String) -> Unit,
    onPaste: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    val flatNodes = remember(tree, expandedFolders) {
        val list = mutableListOf<Pair<FileNode, Int>>()
        fun walk(node: FileNode, depth: Int) {
            node.children.forEach { child ->
                list += child to depth
                if (child.isDirectory && child.path in expandedFolders) {
                    walk(child, depth + 1)
                }
            }
        }
        if (tree != null) walk(tree, 0)
        list
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
        ) {
            Text(
                "Project Files",
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (tree != null) {
                IconButton(onClick = { onRequestNewFile(tree.path) }) {
                    Icon(Icons.Filled.NoteAdd, contentDescription = "New file", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { onRequestNewFolder(tree.path) }) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = "New folder", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh explorer", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
        HorizontalDivider(color = palette.borderSubtle)

        if (tree == null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp)) {
                Text("No project open.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(flatNodes, key = { it.first.path }) { (node, depth) ->
                    var menuOpen by remember { mutableStateOf(false) }
                    val isExpanded = node.path in expandedFolders
                    val isSelected = node.path == activeFilePath
                    val gitKind = gitStatusMap[node.relativePath]

                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSelected) palette.accentSoft else Color.Transparent)
                                .clickable {
                                    if (node.isDirectory) onToggleFolder(node.path) else onOpenFile(node.path)
                                }
                                .padding(start = (8 + depth * 14).dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                        ) {
                            if (node.isDirectory) {
                                Icon(
                                    if (isExpanded) Icons.Filled.ExpandMore else Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(14.dp),
                                )
                            } else {
                                Spacer(Modifier.width(14.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            FileTypeIcon(node.name, node.isDirectory, isExpanded, size = 16.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                node.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = when (gitKind) {
                                    GitChangeKind.MODIFIED -> palette.gitModified
                                    GitChangeKind.ADDED, GitChangeKind.UNTRACKED -> palette.gitAdded
                                    GitChangeKind.DELETED -> palette.gitDeleted
                                    GitChangeKind.CONFLICT -> palette.gitConflict
                                    null -> if (isSelected) palette.textPrimary else palette.textSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (gitKind != null) {
                                Text(
                                    gitKind.badge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (gitKind) {
                                        GitChangeKind.MODIFIED -> palette.gitModified
                                        GitChangeKind.ADDED -> palette.gitAdded
                                        GitChangeKind.UNTRACKED -> palette.gitUntracked
                                        GitChangeKind.DELETED -> palette.gitDeleted
                                        GitChangeKind.CONFLICT -> palette.gitConflict
                                    },
                                    modifier = Modifier.padding(end = 2.dp),
                                )
                            }
                            Icon(
                                Icons.Filled.MoreVert,
                                contentDescription = "Options for ${node.name}",
                                tint = palette.textMuted,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { menuOpen = true },
                            )
                        }

                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (node.isDirectory) {
                                DropdownMenuItem(text = { Text("New File") }, onClick = { menuOpen = false; onRequestNewFile(node.path) })
                                DropdownMenuItem(text = { Text("New Folder") }, onClick = { menuOpen = false; onRequestNewFolder(node.path) })
                                if (hasClipboard) {
                                    DropdownMenuItem(text = { Text("Paste Here") }, onClick = { menuOpen = false; onPaste(node.path) })
                                }
                            }
                            DropdownMenuItem(text = { Text("Rename") }, onClick = { menuOpen = false; onRequestRename(node) })
                            DropdownMenuItem(text = { Text("Copy") }, onClick = { menuOpen = false; onCopy(node.path) })
                            DropdownMenuItem(text = { Text("Cut / Move") }, onClick = { menuOpen = false; onCut(node.path) })
                            DropdownMenuItem(
                                text = { Text("Delete", color = palette.error) },
                                onClick = { menuOpen = false; onDelete(node.path) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectSearchSidebar(
    query: String,
    results: List<com.example.data.SearchMatchResult>,
    onQueryChange: (String) -> Unit,
    onSelectResult: (String, Int) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Search Workspace", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Find across files...", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("workspace_search_input"),
        )
        Text("${results.size} match(es)", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(results) { match ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSelectResult(match.filePath, match.lineNumber) }
                        .padding(vertical = 6.dp, horizontal = 6.dp),
                ) {
                    Text(
                        "${match.fileName}:${match.lineNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        match.linePreview,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun GitInspectorPanel(
    gitStatus: GitStatusSnapshot,
    isBusy: Boolean,
    hasAccount: Boolean,
    onInitRepo: () -> Unit,
    onOpenAuth: () -> Unit,
    onStage: (String) -> Unit,
    onUnstage: (String) -> Unit,
    onStageAll: () -> Unit,
    onUnstageAll: () -> Unit,
    onCommit: (String) -> Unit,
    onPull: () -> Unit,
    onPush: () -> Unit,
    onFetch: () -> Unit,
    onOpenBranches: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenRemote: () -> Unit,
    onViewDiff: (String?) -> Unit,
    onResolveConflict: (String, Boolean) -> Unit,
    onOpenFile: (String) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    var commitMessage by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header + status badge
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.AccountTree, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Git", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary, modifier = Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (gitStatus.isClean) palette.success.copy(alpha = 0.16f) else palette.warning.copy(alpha = 0.16f),
            ) {
                Text(
                    when {
                        !gitStatus.isGitRepo -> "No repo"
                        gitStatus.conflicts.isNotEmpty() -> "${gitStatus.conflicts.size} conflict"
                        gitStatus.isClean -> "Up to date"
                        else -> "${gitStatus.changes.size} changed"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (gitStatus.isClean) palette.success else palette.warning,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        if (!gitStatus.isGitRepo) {
            Text(
                "This project is not yet a Git repository. Initialize one to track changes, branch, and sync with GitHub.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
            Button(
                onClick = onInitRepo,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                modifier = Modifier.fillMaxWidth().testTag("git_init_button"),
            ) { Text("Initialize Repository") }
            OutlinedButton(onClick = onOpenAuth, modifier = Modifier.fillMaxWidth()) {
                Text(if (hasAccount) "GitHub Connected" else "Sign In to GitHub")
            }
            return@Column
        }

        // Changes Header + Stage All
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Changes (${gitStatus.changes.size})",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (gitStatus.changes.any { !it.isStaged }) {
                Text(
                    "Stage All",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    modifier = Modifier.clickable { onStageAll() }.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            } else if (gitStatus.changes.any { it.isStaged }) {
                Text(
                    "Unstage All",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    modifier = Modifier.clickable { onUnstageAll() }.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(gitStatus.changes, key = { "${it.relativePath}_${it.isStaged}" }) { ch ->
                val color = when (ch.kind) {
                    GitChangeKind.MODIFIED -> palette.gitModified
                    GitChangeKind.ADDED -> palette.gitAdded
                    GitChangeKind.DELETED -> palette.gitDeleted
                    GitChangeKind.UNTRACKED -> palette.gitUntracked
                    GitChangeKind.CONFLICT -> palette.gitConflict
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.elevatedBg)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(color.copy(alpha = 0.2f))
                                .clickable {
                                    if (ch.isStaged) onUnstage(ch.relativePath) else onStage(ch.relativePath)
                                },
                        ) {
                            Text(
                                if (ch.isStaged) "✓" else ch.kind.badge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = color,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            ch.relativePath,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).clickable { onOpenFile(ch.relativePath) },
                        )
                    }
                    if (ch.kind == GitChangeKind.CONFLICT) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                            TextButton(onClick = { onResolveConflict(ch.relativePath, true) }) { Text("Keep Ours", fontSize = 11.sp) }
                            TextButton(onClick = { onResolveConflict(ch.relativePath, false) }) { Text("Keep Theirs", fontSize = 11.sp) }
                        }
                    }
                }
            }
            if (gitStatus.changes.isEmpty()) {
                item {
                    Text(
                        "Working tree clean.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }

        // Commit Message + Button
        OutlinedTextField(
            value = commitMessage,
            onValueChange = { commitMessage = it },
            placeholder = { Text("Commit message...", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("git_commit_message_input"),
        )
        Button(
            onClick = {
                onCommit(commitMessage)
                commitMessage = ""
            },
            enabled = !isBusy && commitMessage.isNotBlank() && gitStatus.changes.any { it.isStaged },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.fillMaxWidth().testTag("git_commit_button"),
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Commit Changes")
        }

        // Pull / Push / Fetch Row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onPull,
                enabled = !isBusy && !gitStatus.remoteUrl.isNullOrBlank(),
                modifier = Modifier.weight(1f).testTag("git_pull_button"),
            ) {
                Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Pull", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onPush,
                enabled = !isBusy && !gitStatus.remoteUrl.isNullOrBlank(),
                modifier = Modifier.weight(1f).testTag("git_push_button"),
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Push", fontSize = 12.sp)
            }
        }

        HorizontalDivider(color = palette.borderSubtle)

        GitQuickRow(Icons.Filled.AccountTree, "Branches", gitStatus.currentBranch.ifBlank { "main" }, onOpenBranches)
        GitQuickRow(Icons.Filled.History, "History", "${gitStatus.commits.size}", onOpenHistory)
        GitQuickRow(Icons.Filled.Difference, "View Diff", "HEAD", { onViewDiff(null) })
        GitQuickRow(Icons.Filled.Link, "Remote", if (gitStatus.remoteUrl.isNullOrBlank()) "Configure" else "origin", onOpenRemote)
        GitQuickRow(Icons.Filled.Code, "Fetch", if (hasAccount) "Auth OK" else "Sign in", { if (hasAccount) onFetch() else onOpenAuth() })
    }
}

@Composable
private fun GitQuickRow(
    icon: ImageVector,
    label: String,
    badge: String,
    onClick: () -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
        Surface(shape = RoundedCornerShape(5.dp), color = palette.elevatedBg) {
            Text(badge, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = palette.textSecondary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }
    }
}
