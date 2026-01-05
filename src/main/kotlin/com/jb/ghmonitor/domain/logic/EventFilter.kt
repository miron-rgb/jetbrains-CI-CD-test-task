package com.jb.ghmonitor.domain.logic

import com.jb.ghmonitor.domain.model.*

class EventFilter(
    private val branchPattern: String? = null,
    private val eventTypes: List<String> = emptyList(),
    private val statuses: List<String> = emptyList(),
    private val conclusions: List<String> = emptyList()
) {
    fun matches(event: MonitorEvent): Boolean {
        if (branchPattern != null) {
            val regex = Regex(branchPattern)
            if (!regex.containsMatchIn(event.run.branch)) return false
        }

        if (eventTypes.isNotEmpty()) {
            val typeName = event::class.simpleName.orEmpty()
            if (eventTypes.none { typeName.startsWith(it, ignoreCase = true) }) return false
        }

        if (statuses.isNotEmpty()) {
            val eventStatus = getStatus(event)
            if (eventStatus == null || statuses.none { it.equals(eventStatus, ignoreCase = true) }) return false
        }

        if (conclusions.isNotEmpty()) {
            val eventConclusion = getConclusion(event)
            if (eventConclusion == null || conclusions.none { it.equals(eventConclusion, ignoreCase = true) }) return false
        }

        return true
    }

    private fun getStatus(event: MonitorEvent): String? = when (event) {
        is RunQueued -> event.run.status.value
        is RunStarted -> event.run.status.value
        is RunCompleted -> event.run.status.value
        is JobStarted -> event.job.status.value
        is JobCompleted -> event.job.status.value
        is StepStarted -> event.step.status.value
        is StepCompleted -> event.step.status.value
    }

    private fun getConclusion(event: MonitorEvent): String? = when (event) {
        is RunQueued -> event.run.conclusion?.value
        is RunStarted -> event.run.conclusion?.value
        is RunCompleted -> event.run.conclusion?.value
        is JobStarted -> event.job.conclusion?.value
        is JobCompleted -> event.job.conclusion?.value
        is StepStarted -> event.step.conclusion?.value
        is StepCompleted -> event.step.conclusion?.value
    }
}

