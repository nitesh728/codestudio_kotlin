package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppScreen
import com.example.data.ProjectEntity
import com.example.data.ThemeMode
import com.example.ui.components.AboutDialog
import com.example.ui.components.CloneRepoDialog
import com.example.ui.components.GitHubAuthDialog
import com.example.ui.components.NewProjectDialog
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KeystoreScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CodeStudioTheme
import com.example.ui.theme.CodeStudioThemeTokens
import com.example.viewmodel.CodeStudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CodeStudioApp()
        }
    }
}

@Composable
private fun CodeStudioApp(vm: CodeStudioViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val recentProjects by vm.recentProjects.collectAsStateWithLifecycle()
    val savedKeystores by vm.savedKeystores.collectAsStateWithLifecycle()

    val isDark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showCloneDialog by remember { mutableStateOf(false) }
    var showGitHubAuthDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var pendingExportProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var pendingExportKeystorePath by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    // SAF Launchers
    val openFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            vm.importSafFolder(uri)
        }
    }

    val importZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val displayName = queryDisplayName(context, uri)
            vm.importZip(uri, displayName)
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val project = pendingExportProject
        if (uri != null) {
            if (project != null) vm.exportProjectZip(project, uri)
            else vm.exportActiveProjectZip(uri)
        }
        pendingExportProject = null
    }

    val importKeystoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = queryDisplayName(context, uri) ?: "imported.jks"
            vm.importKeystoreFile(uri, name)
        }
    }

    val exportKeystoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val path = pendingExportKeystorePath
        if (uri != null && path != null) {
            vm.exportKeystoreFile(path, uri)
        }
        pendingExportKeystorePath = null
    }

    // Predictive Back handling for non-Home destinations
    BackHandler(enabled = state.currentScreen != AppScreen.HOME) {
        vm.navigateTo(AppScreen.HOME)
    }

    CodeStudioTheme(darkTheme = isDark) {
        val palette = CodeStudioThemeTokens.palette
        Box(modifier = Modifier.fillMaxSize().background(palette.appBg)) {
            when (state.currentScreen) {
                AppScreen.HOME -> HomeScreen(
                    recentProjects = recentProjects,
                    activeProject = state.activeProject,
                    githubAccount = state.githubAccount,
                    onOpenFolder = { openFolderLauncher.launch(null) },
                    onImportZip = { importZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
                    onCloneGitHub = {
                        if (state.githubAccount != null) vm.loadGitHubRepos()
                        showCloneDialog = true
                    },
                    onNewProject = { showNewProjectDialog = true },
                    onOpenKeystore = { vm.navigateTo(AppScreen.KEYSTORE) },
                    onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                    onOpenEditor = { vm.navigateTo(AppScreen.EDITOR) },
                    onOpenAbout = { showAboutDialog = true },
                    onOpenGitHubAuth = { showGitHubAuthDialog = true },
                    onSelectRecent = { vm.openRecentProject(it) },
                    onExportRecent = { proj ->
                        pendingExportProject = proj
                        exportZipLauncher.launch("${proj.name}.zip")
                    },
                    onRemoveRecent = { vm.removeRecentProject(it) },
                )

                AppScreen.EDITOR -> EditorScreen(
                    state = state,
                    settings = settings,
                    onNavigateHome = { vm.navigateTo(AppScreen.HOME) },
                    onOpenKeystore = { vm.navigateTo(AppScreen.KEYSTORE) },
                    onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                    onOpenGitHubAuth = { showGitHubAuthDialog = true },
                    onExportZip = {
                        pendingExportProject = state.activeProject
                        exportZipLauncher.launch("${state.activeProject?.name ?: "project"}.zip")
                    },
                    onSelectSidebarTab = { vm.setSidebarTab(it) },
                    onToggleRightGitPanel = { vm.toggleRightGitPanel() },
                    onToggleBottomPanel = { vm.toggleBottomPanel() },
                    onToggleBottomExpanded = { vm.toggleBottomExpanded() },
                    onSelectBottomTab = { vm.setBottomPanelTab(it) },
                    onRefreshTree = { vm.refreshFileTree() },
                    onToggleFolder = { vm.toggleFolderExpanded(it) },
                    onOpenFile = { path, line -> vm.openFile(path, line) },
                    onCreateFile = { dir, name -> vm.createFileInProject(dir, name) },
                    onCreateFolder = { dir, name -> vm.createFolderInProject(dir, name) },
                    onRenameEntry = { path, newName -> vm.renameEntry(path, newName) },
                    onDeleteEntry = { vm.deleteEntry(it) },
                    onCopyFile = { vm.setClipboardFile(it, isCut = false) },
                    onCutFile = { vm.setClipboardFile(it, isCut = true) },
                    onPasteInto = { vm.pasteClipboardInto(it) },
                    onSelectTab = { vm.selectTab(it) },
                    onCloseTab = { vm.closeTab(it) },
                    onContentChange = { text, cursor -> vm.updateActiveTabContent(text, cursor) },
                    onToggleFold = { vm.toggleFoldLine(it) },
                    onSave = { vm.saveActiveFile() },
                    onUndo = { vm.undoActiveTab() },
                    onRedo = { vm.redoActiveTab() },
                    onFormat = { vm.formatActiveFile() },
                    onToggleFindBar = { vm.toggleFindBar(it) },
                    onFindQueryChange = { vm.updateFindQuery(it) },
                    onReplaceQueryChange = { vm.updateReplaceQuery(it) },
                    onReplaceAll = { vm.replaceAllInActiveTab() },
                    onJumpHandled = { vm.clearJumpToLine() },
                    onJumpToLine = { vm.jumpToLine(it) },
                    onSearchProject = { vm.searchProject(it) },
                    onGitInit = { vm.initGitRepo() },
                    onGitStage = { vm.stageFile(it) },
                    onGitUnstage = { vm.unstageFile(it) },
                    onGitStageAll = { vm.stageAll() },
                    onGitUnstageAll = { vm.unstageAll() },
                    onGitCommit = { vm.commitChanges(it) },
                    onGitPull = { vm.pullChanges() },
                    onGitPush = { vm.pushChanges() },
                    onGitFetch = { vm.fetchChanges() },
                    onGitCreateBranch = { vm.createBranch(it) },
                    onGitSwitchBranch = { vm.switchBranch(it) },
                    onGitDeleteBranch = { vm.deleteBranch(it) },
                    onGitMergeBranch = { vm.mergeBranch(it) },
                    onGitSetRemote = { vm.setRemoteOrigin(it) },
                    onGitViewDiff = { vm.viewDiff(it) },
                    onGitClearDiff = { vm.clearDiffPreview() },
                    onGitResolveConflict = { path, ours -> vm.resolveConflict(path, ours) },
                    onSelectTerminal = { vm.selectTerminalSession(it) },
                    onNewTerminal = { vm.createNewTerminalSession() },
                    onCloseTerminal = { vm.closeTerminalSession(it) },
                    onRunCommand = { vm.runTerminalCommand(it) },
                    onClearTerminal = { vm.clearActiveTerminal() },
                    onTerminateProcess = { vm.terminateActiveTerminalProcess() },
                    onSetEnvVar = { k, v -> vm.setTerminalEnvVar(k, v) },
                )

                AppScreen.KEYSTORE -> KeystoreScreen(
                    section = state.keystoreSection,
                    savedKeystores = savedKeystores,
                    currentInfo = state.keystoreInfo,
                    lastPath = state.lastGeneratedKeystorePath,
                    isBusy = state.keystoreBusy,
                    statusMessage = state.keystoreStatusMessage,
                    isError = state.keystoreIsError,
                    onBack = {
                        vm.navigateTo(if (state.activeProject != null) AppScreen.EDITOR else AppScreen.HOME)
                    },
                    onSelectSection = { vm.setKeystoreSection(it) },
                    onGenerate = { vm.generateKeystore(it) },
                    onVerify = { path, storePwd, alias, keyPwd ->
                        vm.inspectAndVerifyKeystore(path, storePwd, alias, keyPwd)
                    },
                    onImportKeystore = {
                        importKeystoreLauncher.launch(arrayOf("*/*"))
                    },
                    onExportKeystore = { path, name ->
                        pendingExportKeystorePath = path
                        exportKeystoreLauncher.launch(name)
                    },
                    onDeleteSaved = { vm.deleteKeystoreEntry(it) },
                    onDismissStatus = { vm.clearKeystoreMessage() },
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    githubAccount = state.githubAccount,
                    workspaceRoot = vm.projectManager.workspacesRoot.absolutePath,
                    onBack = {
                        vm.navigateTo(if (state.activeProject != null) AppScreen.EDITOR else AppScreen.HOME)
                    },
                    onThemeChange = { vm.setThemeMode(it) },
                    onEditorFontSizeChange = { vm.setEditorFontSize(it) },
                    onTabSizeChange = { vm.setTabSize(it) },
                    onWordWrapChange = { vm.setWordWrap(it) },
                    onAutoSaveChange = { vm.setAutoSave(it) },
                    onShowLineNumbersChange = { vm.setShowLineNumbers(it) },
                    onShowMinimapChange = { vm.setShowMinimap(it) },
                    onTerminalFontSizeChange = { vm.setTerminalFontSize(it) },
                    onOpenGitHubAuth = { showGitHubAuthDialog = true },
                    onClearRecentProjects = { vm.clearRecentProjects() },
                )
            }

            // Busy progress scrim
            if (state.isBusy) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.panelBg)
                            .padding(24.dp),
                    ) {
                        CircularProgressIndicator(color = palette.accent)
                        Text(state.busyMessage.ifBlank { "Working..." }, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = palette.elevatedBg,
                    contentColor = palette.textPrimary,
                )
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onCreate = { name, type ->
                showNewProjectDialog = false
                vm.createProject(name, type)
            },
        )
    }
    if (showCloneDialog) {
        CloneRepoDialog(
            account = state.githubAccount,
            repos = state.githubRepos,
            onOpenAuth = { showGitHubAuthDialog = true },
            onClone = { url, name ->
                showCloneDialog = false
                vm.cloneRepository(url, name)
            },
            onDismiss = { showCloneDialog = false },
        )
    }
    if (showGitHubAuthDialog) {
        GitHubAuthDialog(
            account = state.githubAccount,
            deviceState = state.oauthDeviceState,
            initialClientId = vm.credentialStore.getOAuthClientId(),
            onSignInPat = { token -> vm.signInGitHubWithPat(token) },
            onStartOAuth = { id -> vm.startGitHubDeviceOAuth(id) },
            onCancelOAuth = { vm.cancelGitHubOAuth() },
            onSignOut = { vm.signOutGitHub() },
            onDismiss = { showGitHubAuthDialog = false },
        )
    }
    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
