package com.jb.ghmonitor.domain.logic

import com.jb.ghmonitor.domain.model.*
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EventFilterTest {

    private val now = Clock.System.now()

    @Test
    fun `should match everything when filters are empty`() {
        val filter = EventFilter()
        val event = createRunEvent(GitHubStatus.IN_PROGRESS, branch = "main")
        assertTrue(filter.matches(event))
    }

    @Test
    fun `should filter by branch pattern`() {
        val filter = EventFilter(branchPattern = "^feature/.*")

        assertTrue(filter.matches(createRunEvent(GitHubStatus.IN_PROGRESS, branch = "feature/abc")))
        assertFalse(filter.matches(createRunEvent(GitHubStatus.IN_PROGRESS, branch = "main")))
    }

    @Test
    fun `should filter by event type`() {
        val filter = EventFilter(eventTypes = listOf("Run", "JobCompleted"))

        assertTrue(filter.matches(createRunEvent(GitHubStatus.IN_PROGRESS)))
        assertTrue(filter.matches(createJobCompletedEvent()))

        assertFalse(filter.matches(createJobStartedEvent()))
    }

    @Test
    fun `should filter by status`() {
        val filter = EventFilter(statuses = listOf("queued", "completed"))

        assertTrue(filter.matches(createRunEvent(GitHubStatus.QUEUED)))
        assertTrue(filter.matches(createRunEvent(GitHubStatus.COMPLETED)))

        assertFalse(filter.matches(createRunEvent(GitHubStatus.IN_PROGRESS)))
    }

    @Test
    fun `should filter by conclusion`() {
        val filter = EventFilter(conclusions = listOf("success"))

        assertTrue(filter.matches(createRunEvent(GitHubStatus.COMPLETED, conclusion = GitHubConclusion.SUCCESS)))
        assertFalse(filter.matches(createRunEvent(GitHubStatus.COMPLETED, conclusion = GitHubConclusion.FAILURE)))

        assertFalse(filter.matches(createRunEvent(GitHubStatus.IN_PROGRESS, conclusion = null)))
    }

    @Test
    fun `should combine filters (AND logic)`() {
        val filter = EventFilter(
            branchPattern = "main",
            eventTypes = listOf("Run"),
            statuses = listOf("completed")
        )

        val matchingEvent = createRunEvent(GitHubStatus.COMPLETED, branch = "main")
        assertTrue(filter.matches(matchingEvent))

        assertFalse(filter.matches(createRunEvent(GitHubStatus.COMPLETED, branch = "dev")))

        assertFalse(filter.matches(createRunEvent(GitHubStatus.IN_PROGRESS, branch = "main")))

        assertFalse(filter.matches(createJobCompletedEvent(branch = "main")))
    }

    private fun createRunEvent(
        status: GitHubStatus,
        conclusion: GitHubConclusion? = null,
        branch: String = "main"
    ): MonitorEvent {
        val run = createRun(status, conclusion, branch)
        return when (status) {
            GitHubStatus.QUEUED -> RunQueued(run, now)
            GitHubStatus.IN_PROGRESS -> RunStarted(run, now)
            GitHubStatus.COMPLETED -> RunCompleted(run, now)
            else -> RunStarted(run, now)
        }
    }

    private fun createJobStartedEvent(branch: String = "main"): MonitorEvent {
        val run = createRun(GitHubStatus.IN_PROGRESS, null, branch)
        val job = createJob(GitHubStatus.IN_PROGRESS, null)
        return JobStarted(run, job, now)
    }

    private fun createJobCompletedEvent(branch: String = "main"): MonitorEvent {
        val run = createRun(GitHubStatus.IN_PROGRESS, null, branch)
        val job = createJob(GitHubStatus.COMPLETED, GitHubConclusion.SUCCESS)
        return JobCompleted(run, job, now)
    }

    private fun createRun(status: GitHubStatus, conclusion: GitHubConclusion?, branch: String): WorkflowRun {
        return WorkflowRun(
            id = 1, name = "Test", status = status, conclusion = conclusion,
            htmlUrl = "", branch = branch, commitSha = "", createdAt = now, updatedAt = now, runStartedAt = now
        )
    }

    private fun createJob(status: GitHubStatus, conclusion: GitHubConclusion?): Job {
        return Job(
            id = 101, name = "Test Job", status = status, conclusion = conclusion,
            startedAt = now, completedAt = now
        )
    }
}

