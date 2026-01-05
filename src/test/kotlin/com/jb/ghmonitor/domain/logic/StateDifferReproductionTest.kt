package com.jb.ghmonitor.domain.logic

import com.jb.ghmonitor.domain.model.*
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.seconds

class StateDifferReproductionTest {

    private val differ = StateDiffer()
    private val now = Clock.System.now()

    @Test
    fun `should emit RunStarted when new run is IN_PROGRESS and old state is empty`() {
        val runStartedAt = now.minus(10.seconds)
        val jobStartedAt = now.minus(5.seconds)

        val newRun = WorkflowRun(
            id = 1,
            name = "Test Workflow",
            status = GitHubStatus.IN_PROGRESS,
            conclusion = null,
            htmlUrl = "url",
            branch = "main",
            commitSha = "sha",
            createdAt = now.minus(20.seconds),
            updatedAt = now,
            runStartedAt = runStartedAt,
            jobs = listOf(
                Job(
                    id = 101,
                    name = "build",
                    status = GitHubStatus.IN_PROGRESS,
                    conclusion = null,
                    startedAt = jobStartedAt,
                    completedAt = null,
                    steps = emptyList()
                )
            )
        )

        val events = differ.diff(emptyMap(), listOf(newRun))

        events.forEach { println(it) }

        assertEquals(2, events.size)
        assertTrue(events[0] is RunStarted, "First event should be RunStarted")
        assertTrue(events[1] is JobStarted, "Second event should be JobStarted")
    }

    @Test
    fun `should emit RunStarted when new run is IN_PROGRESS and old state has completed runs`() {
        val completedRun = WorkflowRun(
            id = 1,
            name = "Completed Workflow",
            status = GitHubStatus.COMPLETED,
            conclusion = GitHubConclusion.SUCCESS,
            htmlUrl = "url/1",
            branch = "main",
            commitSha = "sha1",
            createdAt = now.minus(1.seconds),
            updatedAt = now.minus(1.seconds),
            runStartedAt = now.minus(2.seconds),
            jobs = emptyList()
        )

        val oldState = mapOf(completedRun.id to completedRun)

        val runStartedAt = now.minus(10.seconds)
        val jobStartedAt = now.minus(5.seconds)

        val newRun = WorkflowRun(
            id = 2,
            name = "New Active Workflow",
            status = GitHubStatus.IN_PROGRESS,
            conclusion = null,
            htmlUrl = "url/2",
            branch = "main",
            commitSha = "sha2",
            createdAt = now.minus(20.seconds),
            updatedAt = now,
            runStartedAt = runStartedAt,
            jobs = listOf(
                Job(
                    id = 101,
                    name = "build",
                    status = GitHubStatus.IN_PROGRESS,
                    conclusion = null,
                    startedAt = jobStartedAt,
                    completedAt = null,
                    steps = emptyList()
                )
            )
        )

        val newState = listOf(completedRun, newRun)

        val events = differ.diff(oldState, newState)

        events.forEach { println(it) }

        assertEquals(2, events.size)
        assertTrue(events[0] is RunStarted, "First event should be RunStarted")
        assertEquals(2L, (events[0] as RunStarted).run.id)

        assertTrue(events[1] is JobStarted, "Second event should be JobStarted")
    }
}
