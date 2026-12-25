package com.example.core.terminal

import com.example.core.git.GitManager
import com.example.data.TerminalLineKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

/**
 * Genuine Android-compatible shell execution backend.
 * - Executes real file/shell commands via /system/bin/sh (ProcessBuilder).
 * - Dispatches `git ...` commands directly to the embedded JGit engine so real Git
 *   operations work without requiring a native Android git binary.
 * - Never simulates output.
 */
class TerminalEngine(
    private val gitManager: GitManager,
) {
    private val activeProcesses = ConcurrentHashMap<String, Process>()

    data class ExecutionResult(
        val newWorkingDir: String,
        val updatedEnv: Map<String, String>,
        val clearScreen: Boolean = false,
        val gitChanged: Boolean = false,
        val filesChanged: Boolean = false,
    )

    suspend fun execute(
        sessionId: String,
        rawCommand: String,
        workingDir: File,
        envVars: Map<String, String>,
        githubToken: String?,
        authorName: String,
        authorEmail: String,
        onLine: (String, TerminalLineKind) -> Unit,
    ): ExecutionResult = withContext(Dispatchers.IO) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return@withContext ExecutionResult(workingDir.absolutePath, envVars)

        val tokens = tokenizeCommand(cmd)
        val head = tokens.firstOrNull().orEmpty().lowercase()

        when (head) {
            "clear", "cls" -> ExecutionResult(workingDir.absolutePath, envVars, clearScreen = true)

            "help" -> {
                onLine(
                    buildString {
                        appendLine("Code Studio Terminal — Real Android shell + embedded JGit")
                        appendLine("Built-ins: cd <dir>, pwd, export KEY=VAL, env, clear, help")
                        appendLine("Git (JGit): git init, status, add, commit -m, log, branch, checkout [-b], merge, fetch, pull, push, diff, remote, clone")
                        appendLine("Shell (/system/bin/sh): ls, cat, mkdir, touch, rm, cp, mv, find, grep, wc, head, tail, echo, uname, etc.")
                        append("Note: Android/Flutter SDK builds are intentionally excluded.")
                    },
                    TerminalLineKind.SYSTEM,
                )
                ExecutionResult(workingDir.absolutePath, envVars)
            }

            "pwd" -> {
                onLine(workingDir.absolutePath, TerminalLineKind.OUTPUT)
                ExecutionResult(workingDir.absolutePath, envVars)
            }

            "cd" -> {
                val targetArg = tokens.getOrNull(1)
                val targetDir = when {
                    targetArg.isNullOrBlank() || targetArg == "~" -> workingDir
                    targetArg.startsWith("/") -> File(targetArg)
                    else -> File(workingDir, targetArg)
                }.canonicalFile
                if (targetDir.exists() && targetDir.isDirectory) {
                    ExecutionResult(targetDir.absolutePath, envVars)
                } else {
                    onLine("cd: no such directory: ${targetArg ?: ""}", TerminalLineKind.ERROR)
                    ExecutionResult(workingDir.absolutePath, envVars)
                }
            }

            "export" -> {
                val assignment = cmd.removePrefix("export").trim()
                val eq = assignment.indexOf('=')
                if (eq > 0) {
                    val key = assignment.substring(0, eq).trim()
                    val valStr = assignment.substring(eq + 1).trim().trim('"', '\'')
                    val nextEnv = envVars.toMutableMap().apply { put(key, valStr) }
                    onLine("Set $key", TerminalLineKind.SYSTEM)
                    ExecutionResult(workingDir.absolutePath, nextEnv)
                } else {
                    onLine("usage: export KEY=VALUE", TerminalLineKind.ERROR)
                    ExecutionResult(workingDir.absolutePath, envVars)
                }
            }

            "env" -> {
                val merged = LinkedHashMap<String, String>()
                merged.putAll(System.getenv())
                merged.putAll(envVars)
                merged.forEach { (k, v) ->
                    val redacted = if (k.contains("TOKEN", true) || k.contains("PASS", true) || k.contains("SECRET", true)) {
                        "********"
                    } else v
                    onLine("$k=$redacted", TerminalLineKind.OUTPUT)
                }
                ExecutionResult(workingDir.absolutePath, envVars)
            }

            "git" -> {
                val output = gitManager.executeCli(
                    projectDir = workingDir,
                    args = tokens.drop(1),
                    token = githubToken,
                    authorName = authorName,
                    authorEmail = authorEmail,
                )
                val isErr = output.startsWith("error:") || output.startsWith("fatal:")
                output.lines().forEach { line ->
                    onLine(line, if (isErr) TerminalLineKind.ERROR else TerminalLineKind.OUTPUT)
                }
                ExecutionResult(
                    newWorkingDir = workingDir.absolutePath,
                    updatedEnv = envVars,
                    gitChanged = true,
                    filesChanged = tokens.getOrNull(1) in setOf("pull", "checkout", "merge", "clone", "init"),
                )
            }

            else -> {
                val shell = if (File("/system/bin/sh").exists()) "/system/bin/sh" else "sh"
                val filesMutated = head in setOf("mkdir", "touch", "rm", "cp", "mv", "tee", "chmod")
                runCatching {
                    val pb = ProcessBuilder(shell, "-c", cmd)
                        .directory(workingDir)
                        .redirectErrorStream(false)
                    pb.environment().putAll(envVars)
                    pb.environment()["PWD"] = workingDir.absolutePath
                    pb.environment()["TERM"] = "xterm-256color"

                    val process = pb.start()
                    activeProcesses[sessionId] = process

                    val errThread = Thread {
                        runCatching {
                            BufferedReader(InputStreamReader(process.errorStream)).useLines { lines ->
                                lines.forEach { onLine(it, TerminalLineKind.ERROR) }
                            }
                        }
                    }.apply { start() }

                    BufferedReader(InputStreamReader(process.inputStream)).useLines { lines ->
                        lines.forEach { onLine(it, TerminalLineKind.OUTPUT) }
                    }

                    errThread.join(1000)
                    val exitCode = process.waitFor()
                    activeProcesses.remove(sessionId)
                    if (exitCode != 0 && exitCode != 143 && exitCode != 137) {
                        onLine("[exit code $exitCode]", TerminalLineKind.SYSTEM)
                    }
                }.onFailure { ex ->
                    activeProcesses.remove(sessionId)
                    onLine("Execution error: ${ex.message}", TerminalLineKind.ERROR)
                }
                ExecutionResult(
                    newWorkingDir = workingDir.absolutePath,
                    updatedEnv = envVars,
                    filesChanged = filesMutated,
                )
            }
        }
    }

    fun terminate(sessionId: String): Boolean {
        val process = activeProcesses.remove(sessionId) ?: return false
        runCatching { process.destroyForcibly() }
        return true
    }

    private fun tokenizeCommand(input: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var inSingle = false
        var inDouble = false
        var escape = false
        for (ch in input) {
            when {
                escape -> {
                    current.append(ch)
                    escape = false
                }
                ch == '\\' && !inSingle -> escape = true
                ch == '\'' && !inDouble -> inSingle = !inSingle
                ch == '"' && !inSingle -> inDouble = !inDouble
                ch.isWhitespace() && !inSingle && !inDouble -> {
                    if (current.isNotEmpty()) {
                        tokens += current.toString()
                        current.setLength(0)
                    }
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty()) tokens += current.toString()
        return tokens
    }
}
