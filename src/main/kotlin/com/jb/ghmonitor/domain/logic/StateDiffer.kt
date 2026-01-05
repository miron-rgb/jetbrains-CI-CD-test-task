package com.jb.ghmonitor.domain.logic

import com.jb.ghmonitor.domain.model.*

/**
 * Compares an old state of workflow runs with a new state to detect and generate MonitorEvents.
 * This class is responsible for the core business logic of identifying changes.
 */
class StateDiffer {

    /**
     * Diffs the old and new states of workflow runs to produce a chronological list of events.
     *
     * @param oldState A map of previous workflow runs, keyed by their ID.
     * @param newState A list of current workflow runs.
     * @return A sorted list of detected MonitorEvents.
     */
    fun diff(
        oldState: Map<Long, WorkflowRun>,
        newState: List<WorkflowRun>
    ): List<MonitorEvent> {
        val events = mutableListOf<MonitorEvent>()

        for (newRun in newState) {
            val oldRun = oldState[newRun.id]

            if (oldRun == null) {
                if (newRun.status == GitHubStatus.QUEUED) {
                    events.add(RunQueued(newRun, newRun.createdAt))
                } else if (newRun.status == GitHubStatus.IN_PROGRESS) {
                    val earliestJobStart = newRun.jobs.mapNotNull { it.startedAt }.minOrNull()
                    val rawStartTime = newRun.runStartedAt ?: earliestJobStart ?: newRun.updatedAt

                    val startTime = if (earliestJobStart != null && rawStartTime > earliestJobStart) {
                        earliestJobStart
                    } else {
                        rawStartTime
                    }

                    events.add(RunStarted(newRun, startTime))
                } else if (newRun.status == GitHubStatus.COMPLETED) {
                    events.add(RunCompleted(newRun, newRun.updatedAt))
                }

                for (job in newRun.jobs) {
                    checkJobEvents(null, job, newRun, events)
                }

            } else {
                if (oldRun.status != newRun.status) {
                    if (isPreStartState(oldRun.status) &&
                        (newRun.status == GitHubStatus.IN_PROGRESS || newRun.status == GitHubStatus.COMPLETED)) {

                        val earliestJobStart = newRun.jobs.mapNotNull { it.startedAt }.minOrNull()
                        val rawStartTime = newRun.runStartedAt ?: earliestJobStart ?: newRun.updatedAt

                        val startTime = if (earliestJobStart != null && rawStartTime > earliestJobStart) {
                            earliestJobStart
                        } else {
                            rawStartTime
                        }

                        events.add(RunStarted(newRun, startTime))
                    }

                    if (newRun.status == GitHubStatus.COMPLETED) {
                        events.add(RunCompleted(newRun, newRun.updatedAt))
                    }
                }

                val oldJobsMap = oldRun.jobs.associateBy { it.id }
                for (newJob in newRun.jobs) {
                    val oldJob = oldJobsMap[newJob.id]
                    checkJobEvents(oldJob, newJob, newRun, events)
                }
            }
        }

        return events.sortedWith(
            compareBy<MonitorEvent> { it.timestamp }
                .thenBy { getEventPriority(it) }
        )
    }

    private fun getEventPriority(event: MonitorEvent): Int {
        return when (event) {
            is RunQueued -> 0
            is RunStarted -> 1
            is JobStarted -> 2
            is StepStarted -> 3
            is StepCompleted -> 4
            is JobCompleted -> 5
            is RunCompleted -> 6
        }
    }

    fun isPreStartState(status: GitHubStatus): Boolean {
        return status == GitHubStatus.QUEUED ||
               status == GitHubStatus.REQUESTED ||
               status == GitHubStatus.PENDING ||
               status == GitHubStatus.UNKNOWN
    }

    /**
     * Inspects a single Job (and its steps) for status changes.
     *
     * @param oldJob The job state from the previous cycle (can be null if it's a new job).
     * @param newJob The current job state.
     * @param run The parent workflow run (needed for context in events).
     * @param events The mutable list to append new events to.
     */
    private fun checkJobEvents(
        oldJob: Job?,
        newJob: Job,
        run: WorkflowRun,
        events: MutableList<MonitorEvent>
    ) {
        if (hasStarted(oldJob?.status, newJob.status)) {
            val time = newJob.startedAt ?: run.updatedAt
            events.add(JobStarted(run, newJob, time))
        }

        if (hasCompleted(oldJob?.status, newJob.status)) {
            val time = newJob.completedAt ?: run.updatedAt
            events.add(JobCompleted(run, newJob, time))
        }

        val oldStepsMap = oldJob?.steps?.associateBy { it.number } ?: emptyMap()

        for (newStep in newJob.steps) {
            val oldStep = oldStepsMap[newStep.number]

            if (hasStarted(oldStep?.status, newStep.status)) {
                val time = newStep.startedAt ?: newJob.startedAt ?: run.updatedAt
                events.add(StepStarted(run, newJob, newStep, time))
            }

            if (hasCompleted(oldStep?.status, newStep.status)) {
                val time = newStep.completedAt ?: newJob.completedAt ?: run.updatedAt
                events.add(StepCompleted(run, newJob, newStep, time))
            }
        }
    }

    private fun hasStarted(oldStatus: GitHubStatus?, newStatus: GitHubStatus): Boolean {
        val wasStarted = oldStatus == GitHubStatus.IN_PROGRESS || oldStatus == GitHubStatus.COMPLETED
        val isStarted = newStatus == GitHubStatus.IN_PROGRESS || newStatus == GitHubStatus.COMPLETED
        return !wasStarted && isStarted
    }

    private fun hasCompleted(oldStatus: GitHubStatus?, newStatus: GitHubStatus): Boolean {
        val wasCompleted = oldStatus == GitHubStatus.COMPLETED
        val isCompleted = newStatus == GitHubStatus.COMPLETED
        return !wasCompleted && isCompleted
    }
}
