package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceCodeResponse
import com.example.data.GitBranchInfo
import com.example.data.GitCommitInfo
import com.example.data.GitHubAccount
import com.example.data.GitHubRepo
import com.example.data.ProjectType
import com.example.ui.theme.CodeStudioThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, ProjectType) -> Unit,
) {
    var name by remember { mutableStateOf("my_app") }
    var selectedType by remember { mutableStateOf(ProjectType.FLUTTER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input"),
                )
                Text("Project Template", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf(ProjectType.FLUTTER, ProjectType.ANDROID, ProjectType.WEB).forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ProjectType.PYTHON, ProjectType.OTHER).forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(if (type == ProjectType.OTHER) "Blank" else type.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, selectedType) },
                modifier = Modifier.testTag("confirm_create_project_button"),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initialValue: String = "",
    confirmLabel: String = "Confirm",
    placeholder: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                placeholder = if (placeholder.isNotEmpty()) ({ Text(placeholder) }) else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("dialog_text_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(value.trim()) },
                enabled = value.trim().isNotEmpty(),
                modifier = Modifier.testTag("dialog_confirm_button"),
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun GitHubAuthDialog(
    account: GitHubAccount?,
    deviceState: DeviceCodeResponse?,
    initialClientId: String,
    onSignInPat: (String) -> Unit,
    onStartOAuth: (String) -> Unit,
    onCancelOAuth: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var pat by remember { mutableStateOf("") }
    var showPat by remember { mutableStateOf(false) }
    var clientId by remember(initialClientId) { mutableStateOf(initialClientId) }
    val palette = CodeStudioThemeTokens.palette

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("GitHub Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (account != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.elevatedBg)
                            .padding(12.dp),
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = palette.success)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(account.name, fontWeight = FontWeight.SemiBold)
                            Text("@${account.login}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                    Text(
                        "Your token is encrypted with the Android Keystore (AES-256-GCM) and excluded from cloud backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                } else {
                    TabRow(selectedTabIndex = tabIndex) {
                        Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Access Token") })
                        Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("OAuth Device") })
                    }
                    if (tabIndex == 0) {
                        Text(
                            "Enter a GitHub Personal Access Token (repo & read:user scope). Stored encrypted on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                        OutlinedTextField(
                            value = pat,
                            onValueChange = { pat = it },
                            label = { Text("GitHub Token") },
                            placeholder = { Text("ghp_... or github_pat_...") },
                            singleLine = true,
                            visualTransformation = if (showPat) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPat = !showPat }) {
                                    Icon(
                                        if (showPat) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle token visibility",
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("github_pat_input"),
                        )
                    } else {
                        if (deviceState != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.elevatedBg)
                                    .padding(14.dp),
                            ) {
                                Text("Open ${deviceState.verificationUri}", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    deviceState.userCode,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text("Waiting for GitHub approval...", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        } else {
                            Text(
                                "Enter your GitHub OAuth App Client ID (with Device Flow enabled) to authorize via browser.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                            OutlinedTextField(
                                value = clientId,
                                onValueChange = { clientId = it },
                                label = { Text("OAuth Client ID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                account != null -> Button(
                    onClick = {
                        onSignOut()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.error),
                ) { Text("Sign Out") }
                tabIndex == 0 -> Button(
                    onClick = { onSignInPat(pat) },
                    enabled = pat.trim().length > 8,
                    modifier = Modifier.testTag("github_signin_button"),
                ) { Text("Sign In") }
                deviceState != null -> TextButton(onClick = onCancelOAuth) { Text("Cancel Flow") }
                else -> Button(
                    onClick = { onStartOAuth(clientId) },
                    enabled = clientId.trim().isNotEmpty(),
                ) { Text("Start OAuth") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun CloneRepoDialog(
    account: GitHubAccount?,
    repos: List<GitHubRepo>,
    onOpenAuth: () -> Unit,
    onClone: (String, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }
    val palette = CodeStudioThemeTokens.palette

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clone from GitHub") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Repository HTTPS URL") },
                    placeholder = { Text("https://github.com/owner/repo.git") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("clone_url_input"),
                )
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Folder name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                HorizontalDivider(color = palette.borderSubtle)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (account != null) "Your Repositories (@${account.login})" else "Sign in to browse your repos",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                    if (account == null) {
                        TextButton(onClick = onOpenAuth) { Text("Sign In") }
                    }
                }
                if (repos.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(repos, key = { it.fullName }) { repo ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        url = repo.cloneUrl
                                        customName = repo.name
                                    }
                                    .padding(vertical = 8.dp, horizontal = 8.dp),
                            ) {
                                Icon(
                                    if (repo.isPrivate) Icons.Filled.Lock else Icons.Filled.Public,
                                    contentDescription = null,
                                    tint = if (repo.isPrivate) palette.warning else palette.info,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(repo.fullName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (repo.language.isNotBlank()) {
                                        Text(repo.language, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                    }
                                }
                                Icon(Icons.Filled.CloudDownload, contentDescription = "Select repo", tint = palette.accent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onClone(url.trim(), customName.trim().ifEmpty { null }) },
                enabled = url.trim().startsWith("https://"),
                modifier = Modifier.testTag("confirm_clone_button"),
            ) { Text("Clone") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun BranchesDialog(
    branches: List<GitBranchInfo>,
    onSwitch: (String) -> Unit,
    onCreate: (String) -> Unit,
    onMerge: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newBranch by remember { mutableStateOf("") }
    val palette = CodeStudioThemeTokens.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Git Branches") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newBranch,
                        onValueChange = { newBranch = it },
                        label = { Text("New branch name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            onCreate(newBranch.trim())
                            newBranch = ""
                        },
                        enabled = newBranch.trim().isNotEmpty(),
                    ) { Text("Create") }
                }
                HorizontalDivider(color = palette.borderSubtle)
                LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                    items(branches, key = { it.name }) { branch ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (branch.isCurrent) palette.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable(enabled = !branch.isCurrent) { onSwitch(branch.name) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = (if (branch.isCurrent) "● " else "") + branch.name,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = if (branch.isCurrent) palette.accent else palette.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (!branch.isCurrent) {
                                TextButton(onClick = { onMerge(branch.name) }) { Text("Merge", fontSize = 12.sp) }
                                TextButton(onClick = { onDelete(branch.name) }) {
                                    Text("Delete", fontSize = 12.sp, color = palette.error)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
fun CommitHistoryDialog(
    commits: List<GitCommitInfo>,
    onDismiss: () -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    val fmt = remember { SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Commit History (${commits.size})") },
        text = {
            if (commits.isEmpty()) {
                Text("No commits recorded in this repository yet.", color = palette.textSecondary)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 320.dp),
                ) {
                    items(commits, key = { it.fullId }) { c ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.elevatedBg)
                                .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    c.shortId,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    fmt.format(Date(c.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(c.message, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(c.author, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val palette = CodeStudioThemeTokens.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CodeStudioLogoMark(size = 28.dp)
                Text("About Code Studio")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Version 1.0 • Native Android Tablet IDE", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                Text(
                    "Built for editing Android, Flutter, and multi-language projects on tablets with genuine JGit version control, Android shell execution, and offline JKS/PKCS12 signing keystore generation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.elevatedBg)
                        .padding(10.dp),
                ) {
                    Text(
                        "Package: com.nitesh728.codeeditor\nAPK/AAB compilation & SDK management are intentionally excluded.",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = palette.textSecondary,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
