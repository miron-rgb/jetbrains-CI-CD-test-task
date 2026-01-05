package com.jb.ghmonitor.domain.logic

import com.jb.ghmonitor.domain.model.*
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class StateDifferTest {

    private val differ = StateDiffer()
    private val now = Clock.System.now()

    @Test
    fun `should emit RunQueued with correct timestamp for new queued run`() {
        val newRun = createRun(id = 1, status = GitHubStatus.QUEUED, createdAt = now)

        val events = differ.diff(emptyMap(), listOf(newRun))

        assertEquals(1, events.size)
        val event = assertIs<RunQueued>(events.first())
        assertEquals(newRun.id, event.run.id)
        assertEquals(now, event.timestamp)
    }

    @Test
    fun `should emit RunStarted with runStartedAt timestamp`() {
        val startedAt = now.minus(1.minutes)
        val newRun = createRun(
            id = 1,
            status = GitHubStatus.IN_PROGRESS,
            runStartedAt = startedAt,
            updatedAt = now
        )

        val events = differ.diff(emptyMap(), listOf(newRun))

        assertEquals(1, events.size)
        val event = assertIs<RunStarted>(events.first())
        assertEquals(startedAt, event.timestamp, "Should use runStartedAt if available")
    }

    @Test
    fun `should emit RunStarted with updatedAt timestamp if runStartedAt is missing`() {
        val updatedAt = now
        val newRun = createRun(
            id = 1,
            status = GitHubStatus.IN_PROGRESS,
            runStartedAt = null,
            updatedAt = updatedAt
        )

        val events = differ.diff(emptyMap(), listOf(newRun))

        assertEquals(1, events.size)
        val event = assertIs<RunStarted>(events.first())
        assertEquals(updatedAt, event.timestamp)
    }

    @Test
    fun `should emit RunCompleted with conclusion and correct timestamp`() {
        val newRun = createRun(
            id = 1,
            status = GitHubStatus.COMPLETED,
            conclusion = GitHubConclusion.SUCCESS,
            updatedAt = now
        )

        val events = differ.diff(emptyMap(), listOf(newRun))

        assertEquals(1, events.size)
        val event = assertIs<RunCompleted>(events.first())
        assertEquals(GitHubConclusion.SUCCESS, event.run.conclusion)
        assertEquals(now, event.timestamp)
    }

    @Test
    fun `should emit JobStarted when job appears for the first time in existing run`() {
        val oldRun = createRun(id = 1, status = GitHubStatus.IN_PROGRESS)
        val jobStartedAt = now.plus(10.seconds)

        val newRun = createRun(id = 1, status = GitHubStatus.IN_PROGRESS, jobs = listOf(
            createJob(id = 101, status = GitHubStatus.IN_PROGRESS, startedAt = jobStartedAt)
        ))

        val events = differ.diff(mapOf(oldRun.id to oldRun), listOf(newRun))

        assertEquals(1, events.size)
        val event = assertIs<JobStarted>(events.first())
        assertEquals(101, event.job.id)
        assertEquals(jobStartedAt, event.timestamp)
    }

    @Test
    fun `should emit StepStarted and StepCompleted when a step finishes instantly`() {
        val stepStartedAt = now.plus(5.seconds)
        val stepCompletedAt = now.plus(10.seconds)

        val oldJob = createJob(id = 101, status = GitHubStatus.IN_PROGRESS, steps = listOf(
            createStep(number = 1, status = GitHubStatus.QUEUED)
        ))
        val oldRun = createRun(id = 1, status = GitHubStatus.IN_PROGRESS, jobs = listOf(oldJob))

        val newJob = createJob(id = 101, status = GitHubStatus.IN_PROGRESS, steps = listOf(
            createStep(
                number = 1,
                status = GitHubStatus.COMPLETED,
                conclusion = GitHubConclusion.SUCCESS,
                startedAt = stepStartedAt,
                completedAt = stepCompletedAt
            )
        ))
        val newRun = createRun(id = 1, status = GitHubStatus.IN_PROGRESS, jobs = listOf(newJob))

        val events = differ.diff(mapOf(oldRun.id to oldRun), listOf(newRun))

        assertEquals(2, events.size, "Should contain start and complete events")

        val startEvent = assertIs<StepStarted>(events[0])
        assertEquals("Test Step", startEvent.step.name)
        assertEquals(stepStartedAt, startEvent.timestamp)

        val completeEvent = assertIs<StepCompleted>(events[1])
        assertEquals("Test Step", completeEvent.step.name)
        assertEquals(stepCompletedAt, completeEvent.timestamp)
    }

    @Test
    fun `should ignore RunStarted duplicate when transitioning from WAITING to IN_PROGRESS`() {
        val oldRun = createRun(id = 1, status = GitHubStatus.WAITING)
        val newRun = createRun(id = 1, status = GitHubStatus.IN_PROGRESS)

        val events = differ.diff(mapOf(oldRun.id to oldRun), listOf(newRun))

        assertTrue(events.isEmpty(), "Should not re-emit start event for waiting->in_progress transition")
    }

    @Test
    fun `should sort events chronologically`() {
        val time1 = now
        val time2 = now.plus(5.seconds)
        val time3 = now.plus(10.seconds)

        val job = createJob(id = 10, status = GitHubStatus.IN_PROGRESS, startedAt = time2, steps = listOf(
            createStep(number = 1, status = GitHubStatus.IN_PROGRESS, startedAt = time3)
        ))

        val newRun = createRun(
            id = 1,
            status = GitHubStatus.IN_PROGRESS,
            runStartedAt = time1,
            jobs = listOf(job)
        )

        val events = differ.diff(emptyMap(), listOf(newRun))

        assertEquals(3, events.size)

        assertIs<RunStarted>(events[0])
        assertEquals(time1, events[0].timestamp)

        assertIs<JobStarted>(events[1])
        assertEquals(time2, events[1].timestamp)

        assertIs<StepStarted>(events[2])
        assertEquals(time3, events[2].timestamp)
    }

    @Test
    fun `should handle no changes gracefully`() {
        val job = createJob(id = 101, status = GitHubStatus.IN_PROGRESS)
        val run = createRun(id = 1, status = GitHubStatus.IN_PROGRESS, jobs = listOf(job))

        val events = differ.diff(mapOf(run.id to run), listOf(run))

        assertTrue(events.isEmpty(), "Should not emit events if nothing changed")
    }

    @Test
    fun `should handle ignored status transitions`() {
        val oldRun = createRun(id = 1, status = GitHubStatus.PENDING)
        val newRun = createRun(id = 1, status = GitHubStatus.QUEUED)

        val events = differ.diff(mapOf(oldRun.id to oldRun), listOf(newRun))

        assertTrue(events.isEmpty(), "Should ignore non-start/complete transitions")
    }

    @Test
    fun `should handle job status unchanged but step status changed`() {
        val oldStep = createStep(number = 1, status = GitHubStatus.IN_PROGRESS)
        val oldJob = createJob(id = 101, status = GitHubStatus.IN_PROGRESS, steps = listOf(oldStep))
        val oldRun = createRun(id = 1, status = GitHubStatus.IN_PROGRESS, jobs = listOf(oldJob))

        val newStep = createStep(number = 1, status = GitHubStatus.COMPLETED, conclusion = GitHubConclusion.SUCCESS, completedAt = now)
        val newJob = createJob(id = 101, status = GitHubStatus.IN_PROGRESS, steps = listOf(newStep))
        val newRun = createRun(id = 1, status = GitHubStatus.IN_PROGRESS, jobs = listOf(newJob))

        val events = differ.diff(mapOf(oldRun.id to oldRun), listOf(newRun))

        assertEquals(1, events.size)
        assertIs<StepCompleted>(events[0])
    }

    @Test
    fun `should handle unknown status transitions gracefully`() {
        val oldRun = createRun(id = 1, status = GitHubStatus.UNKNOWN)
        val newRun = createRun(id = 1, status = GitHubStatus.UNKNOWN)

        val events = differ.diff(mapOf(oldRun.id to oldRun), listOf(newRun))

        assertTrue(events.isEmpty())
    }

    @Test
    fun `should handle offline catchup (Queued to Completed transition)`() {
        val oldRun = createRun(id = 1, status = GitHubStatus.QUEUED)

        val newRun = createRun(
            id = 1,
            status = GitHubStatus.COMPLETED,
            conclusion = GitHubConclusion.SUCCESS,
            runStartedAt = now.minus(1.minutes),
            updatedAt = now
        )

        val events = differ.diff(mapOf(oldRun.id to oldRun), listOf(newRun))

        assertEquals(2, events.size)
        assertIs<RunStarted>(events[0])
        assertIs<RunCompleted>(events[1])
    }

    private fun createRun(
        id: Long,
        status: GitHubStatus,
        jobs: List<Job> = emptyList(),
        runStartedAt: Instant? = null,
        createdAt: Instant = now,
        updatedAt: Instant = now,
        conclusion: GitHubConclusion? = null
    ): WorkflowRun {
        return WorkflowRun(
            id = id,
            name = "Test Workflow",
            status = status,
            conclusion = conclusion,
            htmlUrl = "url",
            branch = "main",
            commitSha = "sha",
            createdAt = createdAt,
            updatedAt = updatedAt,
            runStartedAt = runStartedAt,
            jobs = jobs
        )
    }

    private fun createJob(
        id: Long,
        status: GitHubStatus,
        steps: List<Step> = emptyList(),
        startedAt: Instant? = null
    ): Job {
        return Job(
            id = id,
            name = "Test Job",
            status = status,
            conclusion = null,
            startedAt = startedAt,
            completedAt = null,
            steps = steps
        )
    }

    private fun createStep(
        number: Int,
        status: GitHubStatus,
        conclusion: GitHubConclusion? = null,
        startedAt: Instant? = null,
        completedAt: Instant? = null
    ): Step {
        return Step(
            name = "Test Step",
            status = status,
            conclusion = conclusion,
            number = number,
            startedAt = startedAt,
            completedAt = completedAt
        )
    }
}
