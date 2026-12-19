package com.productivityhub.mobile.sync

import com.productivityhub.mobile.data.SuitePaths
import com.productivityhub.mobile.data.TasksRepository
import org.eclipse.jgit.api.Git
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GitSyncManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun syncsTasksBetweenTwoClientsViaBareRemote() {
        val bareDir = tempFolder.newFolder("remote.git")
        Git.init().setDirectory(bareDir).setBare(true).setInitialBranch("main").call().close()
        val remoteUrl = bareDir.toURI().toString()
        val config = GitSyncConfig(remoteUrl = remoteUrl, branch = "main")

        // Client A pushes initial task
        val clientAPaths = SuitePaths(tempFolder.newFolder("clientA"))
        val clientARepo = TasksRepository(clientAPaths)
        clientARepo.addTask("Buy milk +Errands")
        val resA = GitSyncManager(clientAPaths).sync(config)
        assertTrue(resA is SyncResult.Success)

        // Client B clones and sees task, adds another, and syncs
        val clientBPaths = SuitePaths(tempFolder.newFolder("clientB"))
        val resB = GitSyncManager(clientBPaths).sync(config)
        assertTrue(resB is SyncResult.Success)

        val clientBTasks = TasksRepository(clientBPaths)
        assertEquals(1, clientBTasks.loadTasks().size)
        assertEquals("Buy milk +Errands", clientBTasks.loadTasks()[0].raw)

        clientBTasks.addTask("Call dentist @phone")
        assertTrue(GitSyncManager(clientBPaths).sync(config) is SyncResult.Success)

        // Client A pulls Client B's new task
        assertTrue(GitSyncManager(clientAPaths).sync(config) is SyncResult.Success)
        assertEquals(2, clientARepo.loadTasks().size)

        // Ensure state/ is ignored
        val gitignore = File(clientAPaths.suiteRoot, ".gitignore").readText()
        assertTrue(gitignore.contains("state/"))
    }
}
