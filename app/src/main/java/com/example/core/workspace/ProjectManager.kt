package com.example.core.workspace

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.FileNode
import com.example.data.ProjectType
import com.example.data.SearchMatchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ProjectManager(private val context: Context) {

    val workspacesRoot: File
        get() = File(context.filesDir, "workspaces").apply { mkdirs() }

    fun detectProjectType(dir: File): ProjectType {
        if (!dir.isDirectory) return ProjectType.OTHER
        val names = dir.list()?.toSet() ?: emptySet()
        return when {
            "pubspec.yaml" in names -> ProjectType.FLUTTER
            "build.gradle.kts" in names || "build.gradle" in names || "settings.gradle.kts" in names ||
                "settings.gradle" in names || File(dir, "app/src/main/AndroidManifest.xml").exists() -> ProjectType.ANDROID
            "package.json" in names || "index.html" in names -> ProjectType.WEB
            "pyproject.toml" in names || "requirements.txt" in names -> ProjectType.PYTHON
            names.any { it.endsWith(".kt") || it.endsWith(".kts") } -> ProjectType.KOTLIN
            else -> ProjectType.OTHER
        }
    }

    /**
     * Imports a ZIP archive into workspacesRoot with strict path traversal protection (Zip Slip defense).
     * If the archive contains a single top-level directory, returns that folder as the project root.
     */
    suspend fun importZip(uri: Uri, preferredName: String? = null): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val baseName = sanitizeSegment(
                preferredName
                    ?.removeSuffix(".zip")
                    ?.removeSuffix(".ZIP")
                    ?: "imported_project_${System.currentTimeMillis()}"
            )
            val destRoot = uniqueChildDir(workspacesRoot, baseName)
            destRoot.mkdirs()

            val canonicalDest = destRoot.canonicalPath + File.separator
            var entryCount = 0
            var totalBytes = 0L

            context.contentResolver.openInputStream(uri)?.use { raw ->
                extractZipStream(raw, destRoot, canonicalDest) { count, bytes ->
                    entryCount = count
                    totalBytes = bytes
                }
            } ?: error("Could not open selected ZIP file.")

            if (entryCount == 0) {
                destRoot.deleteRecursively()
                error("ZIP archive appears to be empty.")
            }

            // Unwrap redundant single root folder (common for GitHub ZIP exports)
            val children = destRoot.listFiles()?.filter { it.name != "__MACOSX" } ?: emptyList()
            if (children.size == 1 && children[0].isDirectory) {
                val inner = children[0]
                val unwrapped = uniqueChildDir(workspacesRoot, sanitizeSegment(inner.name))
                if (inner.renameTo(unwrapped)) {
                    destRoot.deleteRecursively()
                    return@runCatching unwrapped
                }
            }
            destRoot
        }
    }

    private fun extractZipStream(
        inputStream: InputStream,
        destRoot: File,
        canonicalDest: String,
        onStats: (Int, Long) -> Unit,
    ) {
        var count = 0
        var totalBytes = 0L
        val buffer = ByteArray(16 * 1024)
        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name.startsWith("__MACOSX/") || name.endsWith(".DS_Store")) {
                    zis.closeEntry()
                    entry = zis.nextEntry
                    continue
                }
                count++
                if (count > MAX_ZIP_ENTRIES) {
                    error("ZIP archive exceeds maximum allowed file count ($MAX_ZIP_ENTRIES).")
                }
                val outFile = File(destRoot, name)
                val canonicalOut = outFile.canonicalPath
                if (!canonicalOut.startsWith(canonicalDest) && canonicalOut != destRoot.canonicalPath) {
                    error("Blocked unsafe path in ZIP archive: $name")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    BufferedOutputStream(FileOutputStream(outFile)).use { out ->
                        while (true) {
                            val read = zis.read(buffer)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes > MAX_ZIP_BYTES) {
                                error("ZIP archive exceeds maximum extracted size limit.")
                            }
                            out.write(buffer, 0, read)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        onStats(count, totalBytes)
    }

    /**
     * Exports a project directory as a ZIP archive written to the given SAF OutputStream.
     */
    suspend fun exportZip(projectDir: File, outputUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val outStream = context.contentResolver.openOutputStream(outputUri)
                ?: error("Unable to open destination file for export.")
            outStream.use { writeZip(projectDir, it) }
        }
    }

    private fun writeZip(rootDir: File, outStream: OutputStream) {
        val baseLen = rootDir.canonicalPath.length + 1
        ZipOutputStream(BufferedOutputStream(outStream)).use { zos ->
            rootDir.walkTopDown()
                .onEnter { dir ->
                    val n = dir.name
                    n != "build" && n != ".dart_tool" && n != "node_modules" && n != ".gradle"
                }
                .filter { it.isFile }
                .forEach { file ->
                    val rel = file.canonicalPath.drop(baseLen).replace(File.separatorChar, '/')
                    zos.putNextEntry(ZipEntry(rel))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
        }
    }

    /**
     * Imports a SAF folder tree into local workspace storage so JGit, terminal commands,
     * and fast file indexing work seamlessly offline.
     */
    suspend fun importSafFolder(treeUri: Uri): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val docRoot = DocumentFile.fromTreeUri(context, treeUri)
                ?: error("Cannot access selected folder.")
            val folderName = sanitizeSegment(docRoot.name ?: "project_${System.currentTimeMillis()}")
            val targetDir = uniqueChildDir(workspacesRoot, folderName)
            targetDir.mkdirs()
            copyDocTreeToLocal(docRoot, targetDir, targetDir.canonicalPath + File.separator)
            targetDir
        }
    }

    private fun copyDocTreeToLocal(docDir: DocumentFile, localDir: File, canonicalRoot: String) {
        for (child in docDir.listFiles()) {
            val rawName = child.name ?: continue
            val safeName = sanitizeSegment(rawName)
            val target = File(localDir, safeName)
            if (!target.canonicalPath.startsWith(canonicalRoot)) continue
            if (child.isDirectory) {
                if (rawName == "build" || rawName == ".dart_tool" || rawName == "node_modules") continue
                target.mkdirs()
                copyDocTreeToLocal(child, target, canonicalRoot)
            } else if (child.isFile) {
                context.contentResolver.openInputStream(child.uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }

    suspend fun createProject(name: String, type: ProjectType): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = sanitizeSegment(name.trim().ifEmpty { "my_project" })
            val dir = uniqueChildDir(workspacesRoot, safeName)
            dir.mkdirs()
            when (type) {
                ProjectType.FLUTTER -> seedFlutterTemplate(dir, safeName)
                ProjectType.ANDROID, ProjectType.KOTLIN -> seedAndroidTemplate(dir, safeName)
                ProjectType.WEB -> seedWebTemplate(dir, safeName)
                ProjectType.PYTHON -> seedPythonTemplate(dir, safeName)
                ProjectType.OTHER -> {
                    File(dir, "README.md").writeText("# $safeName\n\nCreated with Code Studio.\n")
                }
            }
            dir
        }
    }

    private fun seedFlutterTemplate(dir: File, name: String) {
        val pkgName = name.lowercase().replace(Regex("[^a-z0-9_]"), "_")
        File(dir, "lib/screens").mkdirs()
        File(dir, "assets").mkdirs()
        File(dir, "pubspec.yaml").writeText(
            """
            name: $pkgName
            description: A Flutter project created in Code Studio.
            publish_to: 'none'
            version: 1.0.0+1

            environment:
              sdk: ^3.5.0

            dependencies:
              flutter:
                sdk: flutter

            flutter:
              uses-material-design: true
            """.trimIndent() + "\n"
        )
        File(dir, "lib/main.dart").writeText(
            """
            import 'package:flutter/material.dart';
            import 'screens/home_screen.dart';

            void main() {
              runApp(const CodeStudioApp());
            }

            class CodeStudioApp extends StatelessWidget {
              const CodeStudioApp({super.key});

              @override
              Widget build(BuildContext context) {
                return MaterialApp(
                  title: '$name',
                  theme: ThemeData.dark(useMaterial3: true),
                  home: const HomeScreen(),
                );
              }
            }
            """.trimIndent() + "\n"
        )
        File(dir, "lib/screens/home_screen.dart").writeText(
            """
            import 'package:flutter/material.dart';

            class HomeScreen extends StatefulWidget {
              const HomeScreen({super.key});

              @override
              State<HomeScreen> createState() => _HomeScreenState();
            }

            class _HomeScreenState extends State<HomeScreen> {
              int _counter = 0;

              @override
              Widget build(BuildContext context) {
                return Scaffold(
                  appBar: AppBar(title: const Text('$name')),
                  body: Center(
                    child: Text('Count: ${'$'}_counter'),
                  ),
                  floatingActionButton: FloatingActionButton(
                    onPressed: () => setState(() => _counter++),
                    child: const Icon(Icons.add),
                  ),
                );
              }
            }
            """.trimIndent() + "\n"
        )
        File(dir, ".gitignore").writeText(".dart_tool/\nbuild/\n.packages\n")
        File(dir, "README.md").writeText("# $name\n\nFlutter starter project created with Code Studio.\n")
    }

    private fun seedAndroidTemplate(dir: File, name: String) {
        val pkgName = name.lowercase().replace(Regex("[^a-z0-9]"), "")
        val srcDir = File(dir, "app/src/main/java/com/example/$pkgName").apply { mkdirs() }
        File(dir, "app/src/main/res/values").mkdirs()
        File(dir, "settings.gradle.kts").writeText("rootProject.name = \"$name\"\ninclude(\":app\")\n")
        File(dir, "app/build.gradle.kts").writeText(
            """
            plugins {
                id("com.android.application")
                id("org.jetbrains.kotlin.android")
            }

            android {
                namespace = "com.example.$pkgName"
                compileSdk = 35
            }
            """.trimIndent() + "\n"
        )
        File(srcDir, "MainActivity.kt").writeText(
            """
            package com.example.$pkgName

            import android.os.Bundle
            import androidx.activity.ComponentActivity
            import androidx.activity.compose.setContent
            import androidx.compose.material3.MaterialTheme
            import androidx.compose.material3.Text

            class MainActivity : ComponentActivity() {
                override fun onCreate(savedInstanceState: Bundle?) {
                    super.onCreate(savedInstanceState)
                    setContent {
                        MaterialTheme {
                            Text("Hello from $name")
                        }
                    }
                }
            }
            """.trimIndent() + "\n"
        )
        File(dir, "app/src/main/res/values/strings.xml").writeText(
            "<resources>\n    <string name=\"app_name\">$name</string>\n</resources>\n"
        )
        File(dir, ".gitignore").writeText("build/\n.gradle/\nlocal.properties\n*.jks\n*.keystore\n")
        File(dir, "README.md").writeText("# $name\n\nAndroid Kotlin starter project.\n")
    }

    private fun seedWebTemplate(dir: File, name: String) {
        File(dir, "index.html").writeText(
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <title>$name</title>
              <link rel="stylesheet" href="style.css" />
            </head>
            <body>
              <h1>$name</h1>
              <script src="app.js"></script>
            </body>
            </html>
            """.trimIndent() + "\n"
        )
        File(dir, "style.css").writeText("body { font-family: sans-serif; padding: 2rem; }\n")
        File(dir, "app.js").writeText("console.log('$name ready');\n")
        File(dir, "README.md").writeText("# $name\n")
    }

    private fun seedPythonTemplate(dir: File, name: String) {
        File(dir, "main.py").writeText("def main():\n    print(\"Hello from $name\")\n\nif __name__ == \"__main__\":\n    main()\n")
        File(dir, "requirements.txt").writeText("# Add dependencies here\n")
        File(dir, ".gitignore").writeText("__pycache__/\n*.pyc\n.venv/\n")
        File(dir, "README.md").writeText("# $name\n")
    }

    suspend fun buildFileTree(projectDir: File): FileNode = withContext(Dispatchers.IO) {
        buildNodeRecursive(projectDir, projectDir.canonicalPath)
    }

    private fun buildNodeRecursive(file: File, rootCanonical: String): FileNode {
        val rel = if (file.canonicalPath == rootCanonical) {
            ""
        } else {
            file.canonicalPath.removePrefix(rootCanonical + File.separator).replace(File.separatorChar, '/')
        }
        val children = if (file.isDirectory) {
            file.listFiles()
                ?.filter { it.name != ".git" }
                ?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
                ?.map { buildNodeRecursive(it, rootCanonical) }
                ?: emptyList()
        } else {
            emptyList()
        }
        return FileNode(
            name = file.name,
            path = file.absolutePath,
            relativePath = rel,
            isDirectory = file.isDirectory,
            sizeBytes = if (file.isFile) file.length() else 0L,
            children = children,
        )
    }

    suspend fun readTextFile(file: File): Result<Pair<String, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            val isLarge = file.length() > LARGE_FILE_THRESHOLD_BYTES
            if (file.length() > MAX_EDITABLE_BYTES) {
                error("File is too large to open in editor (${file.length() / (1024 * 1024)} MB). Max is 4 MB.")
            }
            val text = file.readText(Charsets.UTF_8)
            text to isLarge
        }
    }

    suspend fun writeTextFile(file: File, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(content, Charsets.UTF_8)
        }
    }

    suspend fun createFile(parentDir: File, fileName: String, rootDir: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val target = resolveSafely(parentDir, fileName, rootDir)
            target.parentFile?.mkdirs()
            if (target.exists()) error("${target.name} already exists.")
            if (!target.createNewFile()) error("Failed to create file.")
            target
        }
    }

    suspend fun createFolder(parentDir: File, folderName: String, rootDir: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val target = resolveSafely(parentDir, folderName, rootDir)
            if (target.exists()) error("${target.name} already exists.")
            if (!target.mkdirs()) error("Failed to create folder.")
            target
        }
    }

    suspend fun renameEntry(file: File, newName: String, rootDir: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val parent = file.parentFile ?: error("Cannot rename root.")
            val target = resolveSafely(parent, newName, rootDir)
            if (target.exists()) error("A file or folder named '$newName' already exists.")
            if (!file.renameTo(target)) error("Rename failed.")
            target
        }
    }

    suspend fun deleteEntry(file: File, rootDir: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            verifyInside(file, rootDir)
            if (file.canonicalPath == rootDir.canonicalPath) error("Cannot delete project root.")
            if (!file.deleteRecursively()) error("Delete failed.")
        }
    }

    suspend fun copyOrMoveEntry(source: File, targetDir: File, move: Boolean, rootDir: File): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                verifyInside(source, rootDir)
                verifyInside(targetDir, rootDir)
                val dest = File(targetDir, source.name)
                if (dest.canonicalPath == source.canonicalPath) return@runCatching dest
                if (dest.canonicalPath.startsWith(source.canonicalPath + File.separator)) {
                    error("Cannot move/copy a folder into itself.")
                }
                val finalDest = if (dest.exists()) uniqueChild(targetDir, source.name) else dest
                if (move) {
                    if (!source.renameTo(finalDest)) {
                        source.copyRecursively(finalDest, overwrite = true)
                        source.deleteRecursively()
                    }
                } else {
                    source.copyRecursively(finalDest, overwrite = true)
                }
                finalDest
            }
        }

    suspend fun searchInProject(rootDir: File, query: String, maxResults: Int = 150): List<SearchMatchResult> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            val results = mutableListOf<SearchMatchResult>()
            val rootCanonical = rootDir.canonicalPath
            rootDir.walkTopDown()
                .onEnter { dir ->
                    val n = dir.name
                    n != ".git" && n != "build" && n != ".dart_tool" && n != "node_modules" && n != ".gradle"
                }
                .filter { it.isFile && it.length() in 1..1_000_000 && isLikelyTextFile(it.name) }
                .forEach { file ->
                    if (results.size >= maxResults) return@forEach
                    val rel = file.canonicalPath.removePrefix(rootCanonical + File.separator).replace(File.separatorChar, '/')
                    runCatching {
                        file.useLines { lines ->
                            lines.forEachIndexed { idx, line ->
                                if (results.size < maxResults && line.contains(query, ignoreCase = true)) {
                                    results += SearchMatchResult(
                                        filePath = file.absolutePath,
                                        relativePath = rel,
                                        fileName = file.name,
                                        lineNumber = idx + 1,
                                        linePreview = line.trim().take(160),
                                    )
                                }
                            }
                        }
                    }
                }
            results
        }

    private fun isLikelyTextFile(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        val binaryExts = setOf("png", "jpg", "jpeg", "webp", "gif", "ico", "pdf", "zip", "jar", "apk", "aab", "jks", "keystore", "p12", "so", "dex", "ttf", "otf", "woff", "woff2", "mp3", "mp4", "wav")
        return ext !in binaryExts
    }

    private fun resolveSafely(parent: File, relativeName: String, rootDir: File): File {
        val clean = relativeName.trim()
        if (clean.isEmpty()) error("Name cannot be empty.")
        val candidate = File(parent, clean)
        verifyInside(candidate, rootDir)
        return candidate
    }

    private fun verifyInside(target: File, rootDir: File) {
        val rootPath = rootDir.canonicalPath
        val targetPath = target.canonicalPath
        if (targetPath != rootPath && !targetPath.startsWith(rootPath + File.separator)) {
            error("Path escapes project workspace.")
        }
    }

    fun sanitizeSegment(raw: String): String {
        val cleaned = raw.replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1F]"), "_").trim().trim('.')
        return cleaned.ifEmpty { "item" }
    }

    private fun uniqueChildDir(parent: File, baseName: String): File {
        var candidate = File(parent, baseName)
        var counter = 1
        while (candidate.exists()) {
            candidate = File(parent, "${baseName}_$counter")
            counter++
        }
        return candidate
    }

    private fun uniqueChild(parent: File, name: String): File {
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var candidate = File(parent, "${stem}_copy$ext")
        var counter = 2
        while (candidate.exists()) {
            candidate = File(parent, "${stem}_copy$counter$ext")
            counter++
        }
        return candidate
    }

    companion object {
        private const val MAX_ZIP_ENTRIES = 10_000
        private const val MAX_ZIP_BYTES = 250L * 1024 * 1024
        const val LARGE_FILE_THRESHOLD_BYTES = 128L * 1024
        const val MAX_EDITABLE_BYTES = 4L * 1024 * 1024
    }
}
