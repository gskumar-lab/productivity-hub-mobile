package com.productivityhub.mobile.sync

import com.productivityhub.mobile.data.AtomicFiles
import com.productivityhub.mobile.data.SuitePaths
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.RebaseCommand
import org.eclipse.jgit.api.RebaseResult
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.api.errors.TransportException
import org.eclipse.jgit.transport.URIish
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider
import java.io.File
import java.time.Instant

enum class ConflictChoice {
    KEEP_LOCAL,
    USE_REMOTE,
    ABORT,
}

sealed class SyncResult {
    data class Success(val message: String) : SyncResult()
    data class Conflict(val paths: List<String>) : SyncResult()
    data class Offline(val message: String) : SyncResult()
    data object NeedsConfig : SyncResult()
    data class Error(val message: String) : SyncResult()
}

/**
 * Pure-JVM Git synchronization engine powered by JGit.
 * Mirrors desktop GitSync behavior (auto-commit, fetch, pull --rebase, push, conflict resolution)
 * while keeping `state/` ignored locally.
 */
class GitSyncManager(private val paths: SuitePaths) {

    private val lock = Any()

    fun sync(config: GitSyncConfig): SyncResult = synchronized(lock) {
        if (!config.isConfigured) return SyncResult.NeedsConfig

        paths.ensureDirectories()
        ensureGitIgnore()

        val creds = credentialsFor(config)

        return try {
            val git = openOrInit(config, creds)
            git.use { repo ->
                ensureRemote(repo, config.remoteUrl)
                commitLocalChanges(repo)

                // Fetch remote refs
                repo.fetch()
                    .setRemote("origin")
                    .setCredentialsProvider(creds)
                    .call()

                val remoteRef = "refs/remotes/origin/${config.branch}"
                val hasRemoteBranch = repo.repository.findRef(remoteRef) != null

                if (hasRemoteBranch) {
                    val rebaseResult = repo.rebase()
                        .setUpstream(remoteRef)
                        .call()

                    if (rebaseResult.status == RebaseResult.Status.CONFLICTS ||
                        rebaseResult.status == RebaseResult.Status.STOPPED
                    ) {
                        val conflicts = rebaseResult.conflicts ?: emptyList()
                        appendLog("Sync conflict detected: ${conflicts.joinToString()}")
                        return SyncResult.Conflict(conflicts)
                    }

                    if (!rebaseResult.status.isSuccessful) {
                        return SyncResult.Error("Rebase failed: ${rebaseResult.status}")
                    }
                }

                // Push local commits to remote
                repo.push()
                    .setRemote("origin")
                    .add(config.branch)
                    .setCredentialsProvider(creds)
                    .call()

                appendLog("Sync succeeded")
                SyncResult.Success("Synced with ${config.branch}")
            }
        } catch (e: TransportException) {
            appendLog("Sync offline/transport error: ${e.message}")
            SyncResult.Offline(e.message ?: "Network unavailable")
        } catch (e: Exception) {
            appendLog("Sync error: ${e.message}")
            SyncResult.Error(e.message ?: "Unknown sync error")
        }
    }

    fun resolveConflict(config: GitSyncConfig, choice: ConflictChoice): SyncResult = synchronized(lock) {
        val gitDir = File(paths.suiteRoot, ".git")
        if (!gitDir.exists()) return SyncResult.Error("Repository not initialized")

        val creds = credentialsFor(config)
        return try {
            Git.open(paths.suiteRoot).use { repo ->
                when (choice) {
                    ConflictChoice.ABORT -> {
                        repo.rebase().setOperation(RebaseCommand.Operation.ABORT).call()
                        appendLog("Rebase aborted by user")
                        SyncResult.Success("Sync aborted; local state restored")
                    }
                    ConflictChoice.USE_REMOTE -> {
                        runCatching {
                            repo.rebase().setOperation(RebaseCommand.Operation.ABORT).call()
                        }
                        repo.reset()
                            .setMode(ResetCommand.ResetType.HARD)
                            .setRef("refs/remotes/origin/${config.branch}")
                            .call()
                        appendLog("Conflict resolved: used remote")
                        SyncResult.Success("Updated to remote version")
                    }
                    ConflictChoice.KEEP_LOCAL -> {
                        runCatching {
                            repo.rebase().setOperation(RebaseCommand.Operation.ABORT).call()
                        }
                        commitLocalChanges(repo)
                        repo.push()
                            .setRemote("origin")
                            .add(config.branch)
                            .setForce(true)
                            .setCredentialsProvider(creds)
                            .call()
                        appendLog("Conflict resolved: kept local and pushed")
                        SyncResult.Success("Kept local changes and pushed")
                    }
                }
            }
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: "Failed to resolve conflict")
        }
    }

    private fun openOrInit(
        config: GitSyncConfig,
        creds: UsernamePasswordCredentialsProvider?,
    ): Git {
        val gitDir = File(paths.suiteRoot, ".git")
        if (gitDir.exists()) {
            return Git.open(paths.suiteRoot)
        }

        // If suiteRoot has no data yet, try cloning directly; otherwise init and reconcile.
        val hasExistingFiles = paths.dataDir.listFiles()?.any { it.listFiles()?.isNotEmpty() == true } == true
        if (!hasExistingFiles) {
            val cloned = runCatching {
                Git.cloneRepository()
                    .setURI(config.remoteUrl)
                    .setDirectory(paths.suiteRoot)
                    .setBranch(config.branch)
                    .setCredentialsProvider(creds)
                    .call()
            }.getOrNull()
            if (cloned != null) {
                ensureGitIgnore()
                return cloned
            }
        }

        return Git.init()
            .setDirectory(paths.suiteRoot)
            .setInitialBranch(config.branch)
            .call()
    }

    private fun ensureRemote(git: Git, remoteUrl: String) {
        val stored = git.repository.config
        val current = stored.getString("remote", "origin", "url")
        if (current != remoteUrl) {
            git.remoteRemove().setRemoteName("origin").call()
            git.remoteAdd()
                .setName("origin")
                .setUri(URIish(remoteUrl))
                .call()
        }
    }

    private fun commitLocalChanges(git: Git) {
        git.add().addFilepattern(".").call()
        val status = git.status().call()
        if (!status.isClean) {
            git.commit()
                .setMessage("Mobile sync (${Instant.now()})")
                .setAuthor("Productivity Hub Mobile", "mobile@productivity-hub.local")
                .call()
        }
    }

    private fun ensureGitIgnore() {
        val ignoreFile = File(paths.suiteRoot, ".gitignore")
        val lines = AtomicFiles.readNonBlankLines(ignoreFile).toMutableList()
        if ("state/" !in lines) {
            lines.add("state/")
            AtomicFiles.writeLinesAtomically(ignoreFile, lines)
        }
    }

    private fun credentialsFor(config: GitSyncConfig): UsernamePasswordCredentialsProvider? {
        if (config.token.isBlank()) return null
        return UsernamePasswordCredentialsProvider(config.username, config.token)
    }

    private fun appendLog(message: String) {
        runCatching {
            AtomicFiles.appendLine(paths.syncLogFile, "[${Instant.now()}] $message")
        }
    }
}
