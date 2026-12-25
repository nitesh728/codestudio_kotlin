package com.example.core.git

import com.example.data.GitBranchInfo
import com.example.data.GitChangeKind
import com.example.data.GitCommitInfo
import com.example.data.GitFileChange
import com.example.data.GitStatusSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.eclipse.jgit.api.CreateBranchCommand
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.MergeCommand
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.diff.DiffFormatter
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ProgressMonitor
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.lib.TextProgressMonitor
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.storage.file.FileRepositoryBuilder
import org.eclipse.jgit.transport.URIish
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider
import org.eclipse.jgit.treewalk.CanonicalTreeParser
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.StringWriter
import java.net.URI

class GitManager {

    private fun openRepo(projectDir: File): Git {
        val gitDir = File(projectDir, ".git")
        val repo: Repository = FileRepositoryBuilder()
            .setGitDir(gitDir)
            .readEnvironment()
            .build()
        return Git(repo)
    }

    fun isGitRepo(projectDir: File): Boolean = File(projectDir, ".git").isDirectory

    suspend fun initRepo(projectDir: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.init().setDirectory(projectDir).call().close()
        }
    }

    suspend fun cloneRepository(
        remoteUrl: String,
        targetDir: File,
        token: String?,
        onProgress: (String) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = validateHttpsGitUrl(remoteUrl)
            targetDir.parentFile?.mkdirs()
            val monitor = object : ProgressMonitor {
                override fun start(totalTasks: Int) = onProgress("Starting clone...")
                override fun beginTask(title: String?, totalWork: Int) {
                    if (!title.isNullOrBlank()) onProgress(title)
                }
                override fun update(completed: Int) {}
                override fun endTask() {}
                override fun isCancelled(): Boolean = false
            }
            val cmd = Git.cloneRepository()
                .setURI(cleanUrl)
                .setDirectory(targetDir)
                .setProgressMonitor(monitor)
            if (!token.isNullOrBlank()) {
                cmd.setCredentialsProvider(UsernamePasswordCredentialsProvider("x-access-token", token))
            }
            cmd.call().close()
            targetDir
        }
    }

    suspend fun getStatus(projectDir: File): GitStatusSnapshot = withContext(Dispatchers.IO) {
        if (!isGitRepo(projectDir)) return@withContext GitStatusSnapshot(isGitRepo = false)
        runCatching {
            openRepo(projectDir).use { git ->
                val repo = git.repository
                val branch = repo.branch ?: "HEAD"
                val status = git.status().call()
                val remoteUrl = repo.config.getString("remote", "origin", "url")

                val changes = mutableListOf<GitFileChange>()
                val statusMap = mutableMapOf<String, GitChangeKind>()

                fun put(path: String, kind: GitChangeKind, staged: Boolean) {
                    changes += GitFileChange(path, kind, staged)
                    // Conflict > Modified > Added > Deleted > Untracked priority
                    val existing = statusMap[path]
                    if (existing == null || kind == GitChangeKind.CONFLICT) {
                        statusMap[path] = kind
                    }
                }

                status.conflicting.sorted().forEach { put(it, GitChangeKind.CONFLICT, false) }
                status.added.sorted().forEach { put(it, GitChangeKind.ADDED, true) }
                status.changed.sorted().forEach { put(it, GitChangeKind.MODIFIED, true) }
                status.removed.sorted().forEach { put(it, GitChangeKind.DELETED, true) }
                status.modified.sorted().forEach { put(it, GitChangeKind.MODIFIED, false) }
                status.missing.sorted().forEach { put(it, GitChangeKind.DELETED, false) }
                status.untracked.sorted().forEach { put(it, GitChangeKind.UNTRACKED, false) }

                val branches = runCatching {
                    val local = git.branchList().call().map { ref ->
                        val short = Repository.shortenRefName(ref.name)
                        GitBranchInfo(name = short, isCurrent = short == branch, isRemote = false)
                    }
                    local.ifEmpty { listOf(GitBranchInfo(branch, isCurrent = true)) }
                }.getOrDefault(listOf(GitBranchInfo(branch, isCurrent = true)))

                val commits = runCatching {
                    val hasHead = repo.resolve(Constants.HEAD) != null
                    if (!hasHead) {
                        emptyList()
                    } else {
                        git.log().setMaxCount(50).call().map { c ->
                            GitCommitInfo(
                                shortId = c.name.take(7),
                                fullId = c.name,
                                author = c.authorIdent?.name ?: "Unknown",
                                email = c.authorIdent?.emailAddress ?: "",
                                timestampMs = c.commitTime.toLong() * 1000L,
                                message = c.shortMessage.orEmpty(),
                            )
                        }
                    }
                }.getOrDefault(emptyList())

                var ahead = 0
                var behind = 0
                runCatching {
                    val tracking = org.eclipse.jgit.lib.BranchTrackingStatus.of(repo, branch)
                    if (tracking != null) {
                        ahead = tracking.aheadCount
                        behind = tracking.behindCount
                    }
                }

                GitStatusSnapshot(
                    isGitRepo = true,
                    currentBranch = branch,
                    remoteUrl = remoteUrl,
                    aheadCount = ahead,
                    behindCount = behind,
                    changes = changes.sortedBy { it.relativePath.lowercase() },
                    branches = branches,
                    commits = commits,
                    conflicts = status.conflicting.sorted(),
                    fileStatusMap = statusMap,
                )
            }
        }.getOrDefault(GitStatusSnapshot(isGitRepo = true, currentBranch = "unknown"))
    }

    suspend fun stageFile(projectDir: File, relativePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            openRepo(projectDir).use { git ->
                val f = File(projectDir, relativePath)
                if (f.exists()) {
                    git.add().addFilepattern(relativePath).call()
                } else {
                    git.rm().addFilepattern(relativePath).call()
                }
            }
            Unit
        }
    }

    suspend fun unstageFile(projectDir: File, relativePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            openRepo(projectDir).use { git ->
                val hasHead = git.repository.resolve(Constants.HEAD) != null
                if (hasHead) {
                    git.reset().addPath(relativePath).call()
                } else {
                    git.rm().setCached(true).addFilepattern(relativePath).call()
                }
            }
            Unit
        }
    }

    suspend fun stageAll(projectDir: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            openRepo(projectDir).use { git ->
                git.add().addFilepattern(".").call()
                git.add().setUpdate(true).addFilepattern(".").call()
            }
            Unit
        }
    }

    suspend fun unstageAll(projectDir: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            openRepo(projectDir).use { git ->
                val hasHead = git.repository.resolve(Constants.HEAD) != null
                if (hasHead) {
                    git.reset().setMode(ResetCommand.ResetType.MIXED).call()
                } else {
                    val status = git.status().call()
                    val rm = git.rm().setCached(true)
                    status.added.forEach { rm.addFilepattern(it) }
                    if (status.added.isNotEmpty()) rm.call()
                }
            }
            Unit
        }
    }

    suspend fun commit(
        projectDir: File,
        message: String,
        authorName: String,
        authorEmail: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = message.trim()
            if (trimmed.isEmpty()) error("Commit message cannot be empty.")
            openRepo(projectDir).use { git ->
                val rev = git.commit()
                    .setMessage(trimmed)
                    .setAuthor(authorName.ifBlank { "Code Studio User" }, authorEmail.ifBlank { "user@codestudio.local" })
                    .setCommitter(authorName.ifBlank { "Code Studio User" }, authorEmail.ifBlank { "user@codestudio.local" })
                    .call()
                rev.name.take(7)
            }
        }
    }

    suspend fun setRemoteUrl(projectDir: File, remoteName: String = "origin", url: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanUrl = validateHttpsGitUrl(url)
                openRepo(projectDir).use { git ->
                    val existing = git.remoteList().call().any { it.name == remoteName }
                    if (existing) {
                        git.remoteSetUrl().setRemoteName(remoteName).setRemoteUri(URIish(cleanUrl)).call()
                    } else {
                        git.remoteAdd().setName(remoteName).setUri(URIish(cleanUrl)).call()
                    }
                }
                Unit
            }
        }

    suspend fun fetch(projectDir: File, token: String?): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            openRepo(projectDir).use { git ->
                val cmd = git.fetch().setRemote("origin")
                if (!token.isNullOrBlank()) {
                    cmd.setCredentialsProvider(UsernamePasswordCredentialsProvider("x-access-token", token))
                }
                val result = cmd.call()
                if (result.trackingRefUpdates.isEmpty()) "Fetched origin (already up to date)."
                else "Fetched ${result.trackingRefUpdates.size} update(s) from origin."
            }
        }
    }

    suspend fun pull(projectDir: File, token: String?): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            openRepo(projectDir).use { git ->
                val cmd = git.pull().setRemote("origin")
                if (!token.isNullOrBlank()) {
                    cmd.setCredentialsProvider(UsernamePasswordCredentialsProvider("x-access-token", token))
                }
                val res = cmd.call()
                when {
                    res.isSuccessful -> "Pull successful (${res.mergeResult?.mergeStatus ?: "OK"})."
                    res.mergeResult?.conflicts?.isNotEmpty() == true ->
                        "Merge conflicts detected in ${res.mergeResult.conflicts.keys.joinToString(", ")}."
                    else -> "Pull finished: ${res.mergeResult?.mergeStatus ?: "check remote"}"
                }
            }
        }
    }

    suspend fun push(projectDir: File, token: String?): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (token.isNullOrBlank()) {
                error("Sign in with GitHub first to push commits.")
            }
            openRepo(projectDir).use { git ->
                val branch = git.repository.branch ?: "main"
                val results = git.push()
                    .setRemote("origin")
                    .setCredentialsProvider(UsernamePasswordCredentialsProvider("x-access-token", token))
                    .call()
                val summary = results.flatMap { it.remoteUpdates }
                    .joinToString("; ") { "${it.remoteName}: ${it.status}" }
                summary.ifBlank { "Pushed $branch to origin." }
            }
        }
    }

    suspend fun createBranch(projectDir: File, branchName: String, checkout: Boolean = true): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safe = branchName.trim()
                if (safe.isEmpty() || safe.contains(" ")) error("Invalid branch name.")
                openRepo(projectDir).use { git ->
                    git.branchCreate().setName(safe).call()
                    if (checkout) {
                        git.checkout().setName(safe).call()
                    }
                }
            }
        }

    suspend fun switchBranch(projectDir: File, branchName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            openRepo(projectDir).use { git ->
                git.checkout()
                    .setName(branchName)
                    .setUpstreamMode(CreateBranchCommand.SetupUpstreamMode.TRACK)
                    .call()
            }
            Unit
        }
    }

    suspend fun deleteBranch(projectDir: File, branchName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            openRepo(projectDir).use { git ->
                if (git.repository.branch == branchName) {
                    error("Cannot delete the currently checked out branch.")
                }
                git.branchDelete().setBranchNames(branchName).setForce(true).call()
            }
            Unit
        }
    }

    suspend fun mergeBranch(projectDir: File, branchName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            openRepo(projectDir).use { git ->
                val ref = git.repository.resolve(branchName) ?: error("Branch '$branchName' not found.")
                val res = git.merge()
                    .include(ref)
                    .setFastForward(MergeCommand.FastForwardMode.FF)
                    .call()
                if (res.conflicts?.isNotEmpty() == true) {
                    "Conflicts in: ${res.conflicts.keys.joinToString(", ")}"
                } else {
                    "Merge result: ${res.mergeStatus}"
                }
            }
        }
    }

    suspend fun getDiff(projectDir: File, relativePath: String? = null): String = withContext(Dispatchers.IO) {
        if (!isGitRepo(projectDir)) return@withContext ""
        runCatching {
            openRepo(projectDir).use { git ->
                val out = ByteArrayOutputStream()
                val formatter = DiffFormatter(out).apply { setRepository(git.repository) }
                val headId = git.repository.resolve(Constants.HEAD)
                if (headId != null) {
                    val reader = git.repository.newObjectReader()
                    val walk = RevWalk(git.repository)
                    val commit = walk.parseCommit(headId)
                    val oldTree = CanonicalTreeParser().apply { reset(reader, commit.tree.id) }
                    val diff = git.diff().setOldTree(oldTree).let { d ->
                        if (relativePath != null) d.setPathFilter(org.eclipse.jgit.treewalk.filter.PathFilter.create(relativePath)) else d
                    }.call()
                    diff.forEach { formatter.format(it) }
                    walk.close()
                    reader.close()
                }
                formatter.close()
                out.toString("UTF-8")
            }
        }.getOrDefault("")
    }

    /**
     * Resolves conflict markers (<<<<<<< / ======= / >>>>>>>) in a file and stages it.
     */
    suspend fun resolveConflict(projectDir: File, relativePath: String, keepOurs: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(projectDir, relativePath)
                if (!file.exists()) error("File not found.")
                val lines = file.readLines()
                val resolved = mutableListOf<String>()
                var mode = 0 // 0=normal, 1=ours, 2=theirs
                for (line in lines) {
                    when {
                        line.startsWith("<<<<<<<") -> mode = 1
                        line.startsWith("=======") && mode == 1 -> mode = 2
                        line.startsWith(">>>>>>>") && mode == 2 -> mode = 0
                        mode == 0 -> resolved += line
                        mode == 1 && keepOurs -> resolved += line
                        mode == 2 && !keepOurs -> resolved += line
                    }
                }
                file.writeText(resolved.joinToString("\n") + "\n")
                openRepo(projectDir).use { it.add().addFilepattern(relativePath).call() }
                Unit
            }
        }

    /**
     * Executes raw JGit commands dispatched from the integrated terminal.
     */
    suspend fun executeCli(
        projectDir: File,
        args: List<String>,
        token: String?,
        authorName: String,
        authorEmail: String,
    ): String {
        val sub = args.firstOrNull()?.lowercase() ?: return gitUsage()
        return when (sub) {
            "status" -> {
                val s = getStatus(projectDir)
                if (!s.isGitRepo) return "fatal: not a git repository (.git missing). Run 'git init'."
                buildString {
                    appendLine("On branch ${s.currentBranch}")
                    if (!s.remoteUrl.isNullOrBlank()) appendLine("Remote origin: ${s.remoteUrl}")
                    if (s.aheadCount > 0 || s.behindCount > 0) {
                        appendLine("Ahead ${s.aheadCount}, Behind ${s.behindCount}")
                    }
                    val staged = s.changes.filter { it.isStaged }
                    val unstaged = s.changes.filter { !it.isStaged && it.kind != GitChangeKind.UNTRACKED }
                    val untracked = s.changes.filter { it.kind == GitChangeKind.UNTRACKED }
                    if (staged.isNotEmpty()) {
                        appendLine("\nChanges to be committed:")
                        staged.forEach { appendLine("  ${it.kind.badge}  ${it.relativePath}") }
                    }
                    if (unstaged.isNotEmpty()) {
                        appendLine("\nChanges not staged for commit:")
                        unstaged.forEach { appendLine("  ${it.kind.badge}  ${it.relativePath}") }
                    }
                    if (untracked.isNotEmpty()) {
                        appendLine("\nUntracked files:")
                        untracked.forEach { appendLine("  ?  ${it.relativePath}") }
                    }
                    if (s.isClean) appendLine("\nnothing to commit, working tree clean")
                }.trimEnd()
            }
            "init" -> initRepo(projectDir).fold(
                onSuccess = { "Initialized empty Git repository in ${projectDir.name}/.git/" },
                onFailure = { "error: ${it.message}" },
            )
            "add" -> {
                val target = args.getOrNull(1) ?: return "usage: git add <file|.>"
                val res = if (target == "." || target == "-A") stageAll(projectDir) else stageFile(projectDir, target)
                res.fold(onSuccess = { "Staged $target" }, onFailure = { "error: ${it.message}" })
            }
            "commit" -> {
                val mIdx = args.indexOf("-m")
                val msg = if (mIdx >= 0 && mIdx + 1 < args.size) {
                    args.drop(mIdx + 1).joinToString(" ").trim('"', '\'')
                } else return "usage: git commit -m \"message\""
                commit(projectDir, msg, authorName, authorEmail).fold(
                    onSuccess = { "[committed $it] $msg" },
                    onFailure = { "error: ${it.message}" },
                )
            }
            "log" -> {
                val s = getStatus(projectDir)
                if (!s.isGitRepo) return "fatal: not a git repository."
                if (s.commits.isEmpty()) return "No commits yet."
                s.commits.take(15).joinToString("\n") {
                    "${it.shortId}  ${it.author}  ${it.message}"
                }
            }
            "branch" -> {
                val newName = args.getOrNull(1)
                if (newName == "-d" || newName == "-D") {
                    val toDelete = args.getOrNull(2) ?: return "usage: git branch -d <name>"
                    return deleteBranch(projectDir, toDelete).fold(
                        onSuccess = { "Deleted branch $toDelete" },
                        onFailure = { "error: ${it.message}" },
                    )
                }
                if (newName != null) {
                    return createBranch(projectDir, newName, checkout = false).fold(
                        onSuccess = { "Created branch $newName" },
                        onFailure = { "error: ${it.message}" },
                    )
                }
                val s = getStatus(projectDir)
                if (!s.isGitRepo) return "fatal: not a git repository."
                s.branches.joinToString("\n") { (if (it.isCurrent) "* " else "  ") + it.name }
            }
            "checkout" -> {
                if (args.getOrNull(1) == "-b") {
                    val b = args.getOrNull(2) ?: return "usage: git checkout -b <branch>"
                    createBranch(projectDir, b, checkout = true).fold(
                        onSuccess = { "Switched to a new branch '$b'" },
                        onFailure = { "error: ${it.message}" },
                    )
                } else {
                    val b = args.getOrNull(1) ?: return "usage: git checkout <branch>"
                    switchBranch(projectDir, b).fold(
                        onSuccess = { "Switched to branch '$b'" },
                        onFailure = { "error: ${it.message}" },
                    )
                }
            }
            "merge" -> {
                val b = args.getOrNull(1) ?: return "usage: git merge <branch>"
                mergeBranch(projectDir, b).fold(onSuccess = { it }, onFailure = { "error: ${it.message}" })
            }
            "fetch" -> fetch(projectDir, token).fold(onSuccess = { it }, onFailure = { "error: ${it.message}" })
            "pull" -> pull(projectDir, token).fold(onSuccess = { it }, onFailure = { "error: ${it.message}" })
            "push" -> push(projectDir, token).fold(onSuccess = { it }, onFailure = { "error: ${it.message}" })
            "diff" -> getDiff(projectDir, args.getOrNull(1)).ifBlank { "(no diff against HEAD)" }
            "remote" -> {
                val action = args.getOrNull(1)
                if ((action == "add" || action == "set-url") && args.size >= 4) {
                    setRemoteUrl(projectDir, args[2], args[3]).fold(
                        onSuccess = { "Remote '${args[2]}' set to ${args[3]}" },
                        onFailure = { "error: ${it.message}" },
                    )
                } else {
                    val url = getStatus(projectDir).remoteUrl
                    if (url.isNullOrBlank()) "(no remotes configured)" else "origin\t$url (fetch/push)"
                }
            }
            "clone" -> {
                val url = args.getOrNull(1) ?: return "usage: git clone <https://github.com/owner/repo.git>"
                val name = args.getOrNull(2) ?: url.trimEnd('/').substringAfterLast('/').removeSuffix(".git")
                val dest = File(projectDir.parentFile ?: projectDir, name.replace(Regex("[^a-zA-Z0-9._-]"), "_"))
                cloneRepository(url, dest, token).fold(
                    onSuccess = { "Cloned into ${it.absolutePath}" },
                    onFailure = { "error: ${it.message}" },
                )
            }
            else -> gitUsage()
        }
    }

    private fun gitUsage(): String =
        "Supported JGit commands: init, status, add, commit -m, log, branch, checkout [-b], merge, fetch, pull, push, diff, remote [-v|add|set-url], clone"

    private fun validateHttpsGitUrl(raw: String): String {
        val trimmed = raw.trim()
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: error("Invalid repository URL.")
        val scheme = uri.scheme?.lowercase()
        if (scheme != "https") {
            error("Only HTTPS repository URLs are supported.")
        }
        val host = uri.host?.lowercase() ?: error("Missing host in repository URL.")
        if (host == "localhost" || host == "127.0.0.1" || host == "169.254.169.254") {
            error("Loopback and link-local hosts are not allowed.")
        }
        return trimmed
    }

    // Unused imports suppressor helper not needed
    @Suppress("unused")
    private val _unused = Pair(TextProgressMonitor(StringWriter()), Unit)
}
