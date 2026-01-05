package com.jb.ghmonitor.domain

import com.jb.ghmonitor.domain.logic.StateDiffer
import com.jb.ghmonitor.domain.model.MonitorEvent
import com.jb.ghmonitor.domain.model.WorkflowRun
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class MonitorService(
    private val gitHubRepository: GitHubRepository,
    private val stateRepository: StateRepository,
    private val differ: StateDiffer,
    private val pollInterval: Duration = 10.seconds
) {

    fun monitor(owner: String, repo: String): Flow<MonitorEvent> = flow {
        val repoKey = "$owner/$repo"

        // Load previous state or empty if first time
        var previousState = stateRepository.loadState(repoKey)

        if (previousState.isEmpty()) {
            try {
                val currentRuns = gitHubRepository.getWorkflowRuns(owner, repo)
                previousState = currentRuns.associateBy { it.id }
                stateRepository.saveState(repoKey, previousState)
            } catch (e: Exception) {
                throw e
            }
        }

        while (true) {
            try {
                val currentRunsList = gitHubRepository.getWorkflowRuns(owner, repo)
                val currentState = currentRunsList.associateBy { it.id }

                val events = differ.diff(previousState, currentRunsList)

                if (events.isNotEmpty()) {
                    events.forEach { emit(it) }
                }

                stateRepository.saveState(repoKey, currentState)
                previousState = currentState
            } catch (e: Exception) {
                System.err.println("Error fetching data: ${e.message}")
            }

            delay(pollInterval)
        }
    }
}




