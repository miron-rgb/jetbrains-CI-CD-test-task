package com.jb.ghmonitor.domain.model

import kotlinx.datetime.Instant

sealed class MonitorEvent {
    abstract val timestamp: Instant
}

data class RunQueued(
    val run: WorkflowRun,
    override val timestamp: Instant
) : MonitorEvent()

data class RunStarted(
    val run: WorkflowRun,
    override val timestamp: Instant
) : MonitorEvent()

data class RunCompleted(
    val run: WorkflowRun,
    override val timestamp: Instant
) : MonitorEvent()

data class JobStarted(
    val run: WorkflowRun,
    val job: Job,
    override val timestamp: Instant
) : MonitorEvent()

data class JobCompleted(
    val run: WorkflowRun,
    val job: Job,
    override val timestamp: Instant
) : MonitorEvent()

data class StepStarted(
    val run: WorkflowRun,
    val job: Job,
    val step: Step,
    override val timestamp: Instant
) : MonitorEvent()

data class StepCompleted(
    val run: WorkflowRun,
    val job: Job,
    val step: Step,
    override val timestamp: Instant
) : MonitorEvent()




