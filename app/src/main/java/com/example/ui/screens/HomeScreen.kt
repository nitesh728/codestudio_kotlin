package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppScreen
import com.example.data.GitHubAccount
import com.example.data.ProjectEntity
import com.example.data.ProjectType
import com.example.ui.components.CodeStudioLogoMark
import com.example.ui.components.HeroStudioIllustration
import com.example.ui.theme.CodeStudioThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    recentProjects: List<ProjectEntity>,
    activeProject: ProjectEntity?,
    githubAccount: GitHubAccount?,
    onOpenFolder: () -> Unit,
    onImportZip: () -> Unit,
    onCloneGitHub: () -> Unit,
    onNewProject: () -> Unit,
    onOpenKeystore: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenGitHubAuth: () -> Unit,
    onSelectRecent: (ProjectEntity) -> Unit,
    onExportRecent: (ProjectEntity) -> Unit,
    onRemoveRecent: (ProjectEntity) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.appBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Left compact tablet Navigation Rail
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(76.dp)
                .fillMaxHeight()
                .background(palette.railBg)
                .border(width = 1.dp, color = palette.borderSubtle)
                .padding(vertical = 14.dp, horizontal = 8.dp),
        ) {
            CodeStudioLogoMark(size = 36.dp)
            Spacer(Modifier.height(22.dp))
            HomeRailItem(
                icon = Icons.Filled.Home,
                label = "Home",
                active = true,
                onClick = {},
                tag = "rail_home",
            )
            if (activeProject != null) {
                Spacer(Modifier.height(8.dp))
                HomeRailItem(
                    icon = Icons.Filled.Code,
                    label = "Editor",
                    active = false,
                    onClick = onOpenEditor,
                    tag = "rail_editor",
                )
            }
            Spacer(Modifier.height(8.dp))
            HomeRailItem(
                icon = Icons.Filled.Key,
                label = "Keys",
                active = false,
                onClick = onOpenKeystore,
                tag = "rail_keystore",
            )
            Spacer(Modifier.height(8.dp))
            HomeRailItem(
                icon = Icons.Filled.Settings,
                label = "Settings",
                active = false,
                onClick = onOpenSettings,
                tag = "rail_settings",
            )
            Spacer(Modifier.weight(1f))
            HomeRailItem(
                icon = Icons.Filled.Info,
                label = "About",
                active = false,
                onClick = onOpenAbout,
                tag = "rail_about",
            )
        }

        // Main dashboard content
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                            palette.appBg,
                        ),
                    )
                ),
        ) {
            val isWide = maxWidth >= 700.dp
            val cardsPerRow = if (isWide) 3 else 2

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = if (isWide) 28.dp else 18.dp, vertical = 20.dp)
                    .widthIn(max = 1120.dp),
            ) {
                // Top brand header row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Code Studio",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.accentSoft,
                        ) {
                            Text(
                                "TABLET IDE",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = onOpenGitHubAuth,
                            modifier = Modifier.testTag("home_github_button"),
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                githubAccount?.let { "@${it.login}" } ?: "GitHub",
                                maxLines = 1,
                            )
                        }
                        Button(
                            onClick = onNewProject,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.testTag("home_new_project_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Project")
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Hero Welcome Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                colors = if (palette.isDark) {
                                    listOf(Color(0xFF1E1A3B), Color(0xFF14132A), Color(0xFF281D52))
                                } else {
                                    listOf(Color(0xFFECE7FF), Color(0xFFE3ECFF), Color(0xFFD8D0FF))
                                }
                            )
                        )
                        .border(1.dp, palette.accentBorder.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Welcome to Code Studio",
                                style = MaterialTheme.typography.displaySmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Edit Flutter, Android & Kotlin projects, sync with GitHub, run shell & Git commands, and generate genuine .jks signing keystores offline.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textSecondary,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onImportZip,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                ) {
                                    Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import Project ZIP")
                                }
                                if (activeProject != null) {
                                    OutlinedButton(onClick = onOpenEditor) {
                                        Text("Resume ${activeProject.name}")
                                    }
                                }
                            }
                        }
                        if (isWide) {
                            Spacer(Modifier.width(16.dp))
                            HeroStudioIllustration(
                                modifier = Modifier
                                    .width(280.dp)
                                    .height(165.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // 2x3 Action Cards Grid
                val actions = listOf(
                    DashboardAction("Open Project", "Browse folder via SAF", Icons.Filled.FolderOpen, Color(0xFF4FC3F7), "card_open_project", onOpenFolder),
                    DashboardAction("Import ZIP", "Extract project archive", Icons.Filled.Unarchive, Color(0xFF9E7BFF), "card_import_zip", onImportZip),
                    DashboardAction("Clone from GitHub", "Get remote repository", Icons.Filled.CloudDownload, Color(0xFF60A5FA), "card_clone_github", onCloneGitHub),
                    DashboardAction("Keystore Manager", "Generate & verify .jks", Icons.Filled.Key, Color(0xFF3DD68C), "card_keystore", onOpenKeystore),
                    DashboardAction("New Project", "Flutter, Android or Web", Icons.Filled.Add, Color(0xFFF5B041), "card_new_project", onNewProject),
                    DashboardAction("Settings", "Theme, fonts & editor", Icons.Filled.Settings, Color(0xFFCBD5E1), "card_settings", onOpenSettings),
                )

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    actions.chunked(cardsPerRow).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                            rowItems.forEach { action ->
                                ActionTileCard(
                                    action = action,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(cardsPerRow - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(26.dp))

                // Recent Projects section
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Text(
                        "Recent Projects",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "(${recentProjects.size})",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (recentProjects.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.panelBg)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                            .padding(24.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(34.dp))
                            Text(
                                "No projects yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                            )
                            Text(
                                "Import a Flutter/Android ZIP, open a folder from storage, clone from GitHub, or create a starter project above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                } else {
                    val dateFmt = SimpleDateFormat("MMM d, HH:mm", Locale.US)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recentProjects.forEach { proj ->
                            val badgeColor = when (proj.projectType) {
                                ProjectType.FLUTTER -> Color(0xFF40C4FF)
                                ProjectType.ANDROID -> Color(0xFF3DD68C)
                                ProjectType.KOTLIN -> Color(0xFFB388FF)
                                ProjectType.WEB -> Color(0xFFFFB74D)
                                ProjectType.PYTHON -> Color(0xFF66BB6A)
                                ProjectType.OTHER -> palette.textSecondary
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.panelBg)
                                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                                    .clickable { onSelectRecent(proj) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("recent_project_${proj.name}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(badgeColor.copy(alpha = 0.16f)),
                                ) {
                                    Icon(Icons.Filled.Code, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            proj.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = badgeColor.copy(alpha = 0.15f),
                                        ) {
                                            Text(
                                                proj.projectType.label,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = badgeColor,
                                            )
                                        }
                                    }
                                    Text(
                                        "${proj.path} • ${dateFmt.format(Date(proj.lastOpenedAt))}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = { onExportRecent(proj) }) {
                                    Icon(Icons.Filled.Archive, contentDescription = "Export ZIP", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onRemoveRecent(proj) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove from recents", tint = palette.error.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class DashboardAction(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val testTag: String,
    val onClick: () -> Unit,
)

@Composable
private fun ActionTileCard(
    action: DashboardAction,
    modifier: Modifier = Modifier,
) {
    val palette = CodeStudioThemeTokens.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(118.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.panelBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = action.onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag(action.testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(action.tint.copy(alpha = 0.16f)),
        ) {
            Icon(action.icon, contentDescription = action.title, tint = action.tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            action.title,
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            action.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeRailItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val palette = CodeStudioThemeTokens.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) palette.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) Color.White else palette.textSecondary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) Color.White else palette.textSecondary,
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}
