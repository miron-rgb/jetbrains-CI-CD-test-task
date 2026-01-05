package com.jb.ghmonitor.domain.model

import kotlinx.datetime.Instant

sealed class MonitorEvent {
    abstract val timestamp: Instant
    abstract val run: WorkflowRun
}

data class RunQueued(
    override val run: WorkflowRun,
    override val timestamp: Instant
) : MonitorEvent()

data class RunStarted(
    override val run: WorkflowRun,
    override val timestamp: Instant
) : MonitorEvent()

data class RunCompleted(
    override val run: WorkflowRun,
    override val timestamp: Instant
) : MonitorEvent()

data class JobStarted(
    override val run: WorkflowRun,
    val job: Job,
    override val timestamp: Instant
) : MonitorEvent()

data class JobCompleted(
    override val run: WorkflowRun,
    val job: Job,
    override val timestamp: Instant
) : MonitorEvent()

data class StepStarted(
    override val run: WorkflowRun,
    val job: Job,
    val step: Step,
    override val timestamp: Instant
) : MonitorEvent()

data class StepCompleted(
    override val run: WorkflowRun,
    val job: Job,
    val step: Step,
    override val timestamp: Instant
) : MonitorEvent()




