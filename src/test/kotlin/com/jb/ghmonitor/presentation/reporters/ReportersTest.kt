package com.jb.ghmonitor.presentation.reporters

import com.jb.ghmonitor.domain.model.*
import kotlinx.datetime.Clock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReportersTest {

    class MockProcessExecutor : ProcessExecutor {
        var lastCommand: List<String>? = null
        var lastEnv: Map<String, String>? = null

        override fun execute(command: List<String>, env: Map<String, String>) {
            lastCommand = command
            lastEnv = env
        }
    }

    private val now = Clock.System.now()

    @Test
    fun `ShellHookReporter should populate environment variables`() {
        val mockExecutor = MockProcessExecutor()
        val reporter = ShellHookReporter("echo test", mockExecutor)

        val run = WorkflowRun(
            1, "Test Run", GitHubStatus.IN_PROGRESS, null, "", "main", "sha", now, now, now
        )
        val event = RunStarted(run, now)

        reporter.report(event)

        assertEquals(listOf("bash", "-c", "echo test"), mockExecutor.lastCommand)
        val env = mockExecutor.lastEnv!!
        assertEquals("RunStarted", env["GH_EVENT_TYPE"])
        assertEquals("1", env["GH_RUN_ID"])
        assertEquals("Test Run", env["GH_RUN_NAME"])
        assertEquals("main", env["GH_BRANCH"])
        assertEquals("in_progress", env["GH_RUN_STATUS"])
    }

    @Test
    fun `DesktopNotificationReporter should execute correct command on Linux`() {
        val os = System.getProperty("os.name").lowercase()
        if (!os.contains("linux")) {
            println("Skipping Linux notification test on $os")
            return
        }

        val mockExecutor = MockProcessExecutor()
        val reporter = DesktopNotificationReporter(mockExecutor)

        val run = WorkflowRun(
            1, "Test Run", GitHubStatus.COMPLETED, GitHubConclusion.SUCCESS, "", "main", "sha", now, now, now
        )
        val event = RunCompleted(run, now)

        reporter.report(event)

        val cmd = mockExecutor.lastCommand
        assertTrue(cmd != null)
        assertEquals("notify-send", cmd!![0])
        assertTrue(cmd[1].contains("GitHub Actions: Test Run"))
        assertTrue(cmd[2].contains("Run success (main)"))
    }
}

