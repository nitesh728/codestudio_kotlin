package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeystoreGenRequest
import com.example.data.KeystoreInfoResult
import com.example.data.KeystoreMetadataEntity
import com.example.data.KeystoreSection
import com.example.ui.theme.CodeStudioThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KeystoreScreen(
    section: KeystoreSection,
    savedKeystores: List<KeystoreMetadataEntity>,
    currentInfo: KeystoreInfoResult?,
    lastPath: String?,
    isBusy: Boolean,
    statusMessage: String?,
    isError: Boolean,
    onBack: () -> Unit,
    onSelectSection: (KeystoreSection) -> Unit,
    onGenerate: (KeystoreGenRequest) -> Unit,
    onVerify: (filePath: String, storePassword: String, alias: String, keyPassword: String) -> Unit,
    onImportKeystore: () -> Unit,
    onExportKeystore: (String, String) -> Unit,
    onDeleteSaved: (KeystoreMetadataEntity) -> Unit,
    onDismissStatus: () -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    var showBackupHelp by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.appBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Top Header Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(palette.railBg)
                .border(1.dp, palette.borderSubtle)
                .padding(horizontal = 8.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("keystore_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text(
                "Keystore Manager",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Surface(shape = RoundedCornerShape(6.dp), color = palette.success.copy(alpha = 0.16f)) {
                Text(
                    "OFFLINE JKS / PKCS12",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.success,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = { showBackupHelp = true }) {
                Icon(Icons.Filled.Info, contentDescription = "Backup safety info", tint = palette.textSecondary)
            }
        }

        // Status Feedback Banner
        if (!statusMessage.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isError) palette.error.copy(alpha = 0.16f) else palette.success.copy(alpha = 0.14f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Icon(
                    if (isError) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (isError) palette.error else palette.success,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismissStatus) { Text("Dismiss") }
            }
        }

        // Main Split Layout: Left sub-nav + right workspace pane
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .width(208.dp)
                    .fillMaxHeight()
                    .background(palette.railBg)
                    .border(1.dp, palette.borderSubtle)
                    .padding(12.dp),
            ) {
                KeystoreNavItem(Icons.Filled.AddCircle, "Generate Keystore", section == KeystoreSection.GENERATE, "ks_nav_generate") {
                    onSelectSection(KeystoreSection.GENERATE)
                }
                KeystoreNavItem(Icons.Filled.Info, "View Info", section == KeystoreSection.VIEW_INFO, "ks_nav_info") {
                    onSelectSection(KeystoreSection.VIEW_INFO)
                }
                KeystoreNavItem(Icons.Filled.VerifiedUser, "Verify", section == KeystoreSection.VERIFY, "ks_nav_verify") {
                    onSelectSection(KeystoreSection.VERIFY)
                }
                KeystoreNavItem(Icons.Filled.FileUpload, "Import / Export", section == KeystoreSection.IMPORT_EXPORT, "ks_nav_io") {
                    onSelectSection(KeystoreSection.IMPORT_EXPORT)
                }
                KeystoreNavItem(Icons.Filled.ListAlt, "Saved (${savedKeystores.size})", section == KeystoreSection.SAVED, "ks_nav_saved") {
                    onSelectSection(KeystoreSection.SAVED)
                }

                Spacer(Modifier.weight(1f))

                // Persistent Backup Warning Card
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.warning.copy(alpha = 0.12f))
                        .border(1.dp, palette.warning.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = palette.warning, modifier = Modifier.size(16.dp))
                        Text("Backup Warning", style = MaterialTheme.typography.labelMedium, color = palette.warning, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Passwords are never stored or logged. Always export a secure backup of your .jks file.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(20.dp)) {
                when (section) {
                    KeystoreSection.GENERATE -> GenerateKeystorePane(isBusy = isBusy, onGenerate = onGenerate)
                    KeystoreSection.VIEW_INFO -> ViewKeystoreInfoPane(
                        info = currentInfo,
                        onExport = { info -> onExportKeystore(info.filePath, info.fileName) },
                    )
                    KeystoreSection.VERIFY -> VerifyKeystorePane(
                        savedKeystores = savedKeystores,
                        initialPath = lastPath ?: savedKeystores.firstOrNull()?.filePath.orEmpty(),
                        isBusy = isBusy,
                        onVerify = onVerify,
                    )
                    KeystoreSection.IMPORT_EXPORT -> ImportExportPane(
                        savedKeystores = savedKeystores,
                        onImport = onImportKeystore,
                        onExport = onExportKeystore,
                    )
                    KeystoreSection.SAVED -> SavedKeystoresPane(
                        saved = savedKeystores,
                        onExport = onExportKeystore,
                        onVerifyClick = { onSelectSection(KeystoreSection.VERIFY) },
                        onDelete = onDeleteSaved,
                    )
                }
            }
        }
    }

    if (showBackupHelp) {
        AlertDialog(
            onDismissRequest = { showBackupHelp = false },
            title = { Text("Android Signing Keystore Safety") },
            text = {
                Text(
                    "Code Studio generates genuine OpenJDK-compatible JKS (V2) and PKCS12 keystores locally using BouncyCastle RSA & X.509 v3 certificates.\n\n" +
                        "• Works 100% offline without Android SDK, Gradle, or terminal.\n" +
                        "• Passwords stay in ephemeral memory and are zeroed after use.\n" +
                        "• Losing your upload keystore or password can prevent updating your app on Google Play unless you contact Play Support for an upload key reset.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            },
            confirmButton = { TextButton(onClick = { showBackupHelp = false }) { Text("Got It") } },
        )
    }
}

@Composable
private fun KeystoreNavItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) palette.accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
    ) {
        Icon(icon, contentDescription = null, tint = if (active) palette.accent else palette.textSecondary, modifier = Modifier.size(19.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) palette.textPrimary else palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GenerateKeystorePane(
    isBusy: Boolean,
    onGenerate: (KeystoreGenRequest) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    var fileName by remember { mutableStateOf("release_key.jks") }
    var storePassword by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf("upload") }
    var keyPassword by remember { mutableStateOf("") }
    var validityYears by remember { mutableStateOf("25") }
    var format by remember { mutableStateOf("JKS") }
    var keySize by remember { mutableStateOf(2048) }

    var commonName by remember { mutableStateOf("") }
    var org by remember { mutableStateOf("") }
    var orgUnit by remember { mutableStateOf("Mobile") }
    var city by remember { mutableStateOf("") }
    var stateName by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("IN") }

    var showStorePwd by remember { mutableStateOf(false) }
    var showKeyPwd by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Text("Generate Android Keystore", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)

        BoxWithConstraints {
            val twoColumn = maxWidth >= 620.dp
            if (twoColumn) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Text("Keystore File & Credentials", style = MaterialTheme.typography.titleSmall, color = palette.accent)
                        OutlinedTextField(value = fileName, onValueChange = { fileName = it }, label = { Text("Keystore File Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("ks_filename_input"))
                        PasswordField("Keystore Password (min 6 chars)", storePassword, showStorePwd, { storePassword = it }, { showStorePwd = !showStorePwd }, "ks_store_pwd_input")
                        OutlinedTextField(value = alias, onValueChange = { alias = it }, label = { Text("Key Alias") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("ks_alias_input"))
                        PasswordField("Key Password (blank = same)", keyPassword, showKeyPwd, { keyPassword = it }, { showKeyPwd = !showKeyPwd }, "ks_key_pwd_input")
                        OutlinedTextField(
                            value = validityYears,
                            onValueChange = { validityYears = it.filter { c -> c.isDigit() } },
                            label = { Text("Validity (Years)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = format == "JKS", onClick = { format = "JKS" }, label = { Text("JKS") })
                            FilterChip(selected = format == "PKCS12", onClick = { format = "PKCS12" }, label = { Text("PKCS12") })
                            Spacer(Modifier.width(6.dp))
                            FilterChip(selected = keySize == 2048, onClick = { keySize = 2048 }, label = { Text("RSA 2048") })
                            FilterChip(selected = keySize == 4096, onClick = { keySize = 4096 }, label = { Text("RSA 4096") })
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Text("Certificate Details (X.509)", style = MaterialTheme.typography.titleSmall, color = palette.accent)
                        OutlinedTextField(value = commonName, onValueChange = { commonName = it }, label = { Text("First & Last Name (CN) *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("ks_cn_input"))
                        OutlinedTextField(value = org, onValueChange = { org = it }, label = { Text("Organisation (O)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = orgUnit, onValueChange = { orgUnit = it }, label = { Text("Organisational Unit (OU)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / Locality (L)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = stateName, onValueChange = { stateName = it }, label = { Text("State / Province (ST)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = country, onValueChange = { country = it.take(2).uppercase(Locale.ROOT) }, label = { Text("Country Code (C)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = fileName, onValueChange = { fileName = it }, label = { Text("Keystore File Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    PasswordField("Keystore Password", storePassword, showStorePwd, { storePassword = it }, { showStorePwd = !showStorePwd }, "ks_store_pwd_input")
                    OutlinedTextField(value = alias, onValueChange = { alias = it }, label = { Text("Key Alias") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    PasswordField("Key Password (blank = same)", keyPassword, showKeyPwd, { keyPassword = it }, { showKeyPwd = !showKeyPwd }, "ks_key_pwd_input")
                    OutlinedTextField(value = validityYears, onValueChange = { validityYears = it.filter { c -> c.isDigit() } }, label = { Text("Validity (Years)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = commonName, onValueChange = { commonName = it }, label = { Text("Owner Name (CN) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = org, onValueChange = { org = it }, label = { Text("Organisation (O)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City (L)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = stateName, onValueChange = { stateName = it }, label = { Text("State (ST)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = country, onValueChange = { country = it.take(2).uppercase(Locale.ROOT) }, label = { Text("Country (C)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Button(
            onClick = {
                onGenerate(
                    KeystoreGenRequest(
                        fileName = fileName,
                        storePassword = storePassword,
                        alias = alias,
                        keyPassword = keyPassword.ifEmpty { storePassword },
                        validityYears = validityYears.toIntOrNull() ?: 25,
                        keySizeBits = keySize,
                        format = format,
                        commonName = commonName,
                        organization = org,
                        organizationalUnit = orgUnit,
                        city = city,
                        state = stateName,
                        country = country,
                    )
                )
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("ks_generate_submit_button"),
        ) {
            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Generating RSA Key Pair...")
            } else {
                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Generate Keystore", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PasswordField(
    label: String,
    value: String,
    visible: Boolean,
    onChange: (String) -> Unit,
    onToggle: () -> Unit,
    tag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = onToggle) {
                Icon(if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle password visibility")
            }
        },
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

@Composable
private fun ViewKeystoreInfoPane(
    info: KeystoreInfoResult?,
    onExport: (KeystoreInfoResult) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    val clipboard = LocalClipboardManager.current
    val fmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    if (info == null) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                "Generate or verify a keystore to view its X.509 certificate details and SHA-1 / SHA-256 fingerprints.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(info.fileName, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                Text("${info.format} • Alias: ${info.selectedAlias} • ${info.publicKeyAlgorithm}", style = MaterialTheme.typography.bodySmall, color = palette.accent)
            }
            Button(onClick = { onExport(info) }, colors = ButtonDefaults.buttonColors(containerColor = palette.accent)) {
                Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export Backup")
            }
        }

        InfoCardRow("Subject DN", info.subjectDn)
        InfoCardRow("Issuer DN", info.issuerDn)
        InfoCardRow("Signature Algorithm", info.signatureAlgorithm)
        InfoCardRow("Serial Number", info.serialHex)
        InfoCardRow("Valid Period", "${fmt.format(Date(info.validFrom))}  →  ${fmt.format(Date(info.validUntil))}")
        InfoCardRow("SHA-1 Fingerprint", info.sha1, onCopy = { clipboard.setText(AnnotatedString(info.sha1)) })
        InfoCardRow("SHA-256 Fingerprint", info.sha256, onCopy = { clipboard.setText(AnnotatedString(info.sha256)) })
    }
}

@Composable
private fun InfoCardRow(
    label: String,
    value: String,
    onCopy: (() -> Unit)? = null,
) {
    val palette = CodeStudioThemeTokens.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.panelBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            Spacer(Modifier.height(2.dp))
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = palette.textPrimary)
        }
        if (onCopy != null) {
            IconButton(onClick = onCopy) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy $label", tint = palette.accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun VerifyKeystorePane(
    savedKeystores: List<KeystoreMetadataEntity>,
    initialPath: String,
    isBusy: Boolean,
    onVerify: (String, String, String, String) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    var selectedPath by remember(initialPath) { mutableStateOf(initialPath) }
    var storePwd by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf("") }
    var keyPwd by remember { mutableStateOf("") }
    var showStorePwd by remember { mutableStateOf(false) }
    var showKeyPwd by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("Verify Keystore & Alias", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
        if (savedKeystores.isNotEmpty()) {
            Text("Quick select saved keystore:", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                savedKeystores.take(4).forEach { entry ->
                    FilterChip(
                        selected = selectedPath == entry.filePath,
                        onClick = {
                            selectedPath = entry.filePath
                            alias = entry.alias
                        },
                        label = { Text(entry.fileName) },
                    )
                }
            }
        }
        OutlinedTextField(value = selectedPath, onValueChange = { selectedPath = it }, label = { Text("Keystore File Path") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        PasswordField("Keystore Password", storePwd, showStorePwd, { storePwd = it }, { showStorePwd = !showStorePwd }, "ks_verify_store_pwd")
        OutlinedTextField(value = alias, onValueChange = { alias = it }, label = { Text("Key Alias (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        PasswordField("Key Password (optional)", keyPwd, showKeyPwd, { keyPwd = it }, { showKeyPwd = !showKeyPwd }, "ks_verify_key_pwd")

        Button(
            onClick = { onVerify(selectedPath.trim(), storePwd, alias.trim(), keyPwd) },
            enabled = !isBusy && selectedPath.isNotBlank() && storePwd.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ks_verify_button"),
        ) {
            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Verify Keystore")
        }
    }
}

@Composable
private fun ImportExportPane(
    savedKeystores: List<KeystoreMetadataEntity>,
    onImport: () -> Unit,
    onExport: (String, String) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
        Text("Import / Export Keystores", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
        Button(
            onClick = onImport,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            Icon(Icons.Filled.FileUpload, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Import Existing Keystore (.jks / .keystore / .p12)")
        }
        HorizontalDivider(color = palette.borderSubtle)
        Text("Export Saved Keystores", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        if (savedKeystores.isEmpty()) {
            Text("No keystores generated yet.", color = palette.textMuted, style = MaterialTheme.typography.bodySmall)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(savedKeystores, key = { it.id }) { entry ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.panelBg)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.fileName, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                            Text("${entry.format} • alias: ${entry.alias}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        OutlinedButton(onClick = { onExport(entry.filePath, entry.fileName) }) {
                            Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedKeystoresPane(
    saved: List<KeystoreMetadataEntity>,
    onExport: (String, String) -> Unit,
    onVerifyClick: () -> Unit,
    onDelete: (KeystoreMetadataEntity) -> Unit,
) {
    val palette = CodeStudioThemeTokens.palette
    if (saved.isEmpty()) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text("No keystores saved yet. Use Generate Keystore to create one.", color = palette.textMuted)
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(saved, key = { it.id }) { entry ->
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.panelBg)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                    .padding(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Key, contentDescription = null, tint = palette.success, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(entry.fileName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary, modifier = Modifier.weight(1f))
                    Text(entry.format, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                }
                Text("Alias: ${entry.alias} • Exists: ${File(entry.filePath).exists()}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                Text("SHA-256: ${entry.sha256.take(42)}...", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = palette.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onVerifyClick) { Text("Verify") }
                    OutlinedButton(onClick = { onExport(entry.filePath, entry.fileName) }) { Text("Export") }
                    IconButton(onClick = { onDelete(entry) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete keystore", tint = palette.error)
                    }
                }
            }
        }
    }
}
