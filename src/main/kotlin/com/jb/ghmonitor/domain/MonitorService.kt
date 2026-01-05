package com.jb.ghmonitor.domain

import com.jb.ghmonitor.domain.logic.StateDiffer
import com.jb.ghmonitor.domain.model.MonitorEvent
import com.jb.ghmonitor.domain.model.WorkflowRun
import com.jb.ghmonitor.domain.model.GitHubStatus
import com.jb.ghmonitor.domain.model.RunStarted
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.datetime.Instant

class MonitorService(
    private val gitHubRepository: GitHubRepository,
    private val stateRepository: StateRepository,
    private val differ: StateDiffer,
    private val pollInterval: Duration = 10.seconds
) {

    fun monitor(owner: String, repo: String): Flow<MonitorEvent> = flow {
        val repoKey = "$owner/$repo"

        var previousState = stateRepository.loadState(repoKey)

        if (previousState.isEmpty()) {
            try {
                val rawRuns = gitHubRepository.getWorkflowRuns(owner, repo)
                val normalizedRuns = rawRuns.map { normalizeRunStatus(it) }
                previousState = normalizedRuns.filter { it.status == GitHubStatus.COMPLETED }
                    .associateBy { it.id }
                stateRepository.saveState(repoKey, previousState)
            } catch (e: Exception) {
                throw e
            }
        }

        val notifiedStarts = mutableSetOf<Pair<Long, Instant?>>()
        var isFirstIteration = true

        while (true) {
            try {
                val rawRunsList = gitHubRepository.getWorkflowRuns(owner, repo)
                val normalizedRunsList = rawRunsList.map { normalizeRunStatus(it) }

                val effectiveRunsList = normalizedRunsList.map { newRun ->
                    val oldRun = previousState[newRun.id]
                    mergeWithPreviousState(newRun, oldRun)
                }

                val currentRunsMap = effectiveRunsList.associateBy { it.id }

                val mergedState = previousState.filterValues {
                    it.status == GitHubStatus.IN_PROGRESS || it.status == GitHubStatus.QUEUED || it.status == GitHubStatus.PENDING
                } + currentRunsMap

                val stateForDiff = if (isFirstIteration) {
                    previousState.filterValues {
                        it.status == GitHubStatus.COMPLETED
                    }
                } else {
                    previousState
                }

                val events = differ.diff(stateForDiff, effectiveRunsList)

                if (events.isNotEmpty()) {
                    events.forEach { event ->
                        if (event is RunStarted) {
                            val key = event.run.id to event.timestamp
                            if (!notifiedStarts.contains(key)) {
                                notifiedStarts.add(key)
                                emit(event)
                            }
                        } else {
                            emit(event)
                        }
                    }
                }

                stateRepository.saveState(repoKey, mergedState)
                previousState = mergedState
                isFirstIteration = false
            } catch (e: Exception) {
                System.err.println("Error fetching data: ${e.message}")
            }

            delay(pollInterval)
        }
    }

    private fun normalizeRunStatus(run: WorkflowRun): WorkflowRun {
        if (run.status == GitHubStatus.IN_PROGRESS || run.status == GitHubStatus.COMPLETED) {
            return run
        }

        val hasStartedJobs = run.jobs.any { job ->
            job.status == GitHubStatus.IN_PROGRESS || job.status == GitHubStatus.COMPLETED
        }

        if (hasStartedJobs) {
            return run.copy(status = GitHubStatus.IN_PROGRESS)
        }

        return run
    }

    private fun mergeWithPreviousState(newRun: WorkflowRun, oldRun: WorkflowRun?): WorkflowRun {
        if (oldRun == null) return newRun

        if (oldRun.runStartedAt != newRun.runStartedAt && newRun.runStartedAt != null) {
             return newRun
        }

        if ((oldRun.status == GitHubStatus.IN_PROGRESS || oldRun.status == GitHubStatus.COMPLETED) &&
            differ.isPreStartState(newRun.status)) {
            return newRun.copy(status = oldRun.status)
        }

        return newRun
    }
}




