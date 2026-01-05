package com.jb.ghmonitor.presentation

import com.jb.ghmonitor.domain.model.*
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

object OutputFormatter {

    // ANSI Colors
    private const val RESET = "\u001B[0m"
    private const val GREEN = "\u001B[32m"
    private const val RED = "\u001B[31m"
    private const val YELLOW = "\u001B[33m"
    private const val BLUE = "\u001B[34m"
    private const val CYAN = "\u001B[36m"
    private const val GRAY = "\u001B[90m"
    private const val BOLD = "\u001B[1m"

    fun format(event: MonitorEvent): String {
        val time = formatTime(event.timestamp)
        val (statusTag, color) = getStatusTag(event)

        val status = "$color${statusTag.padEnd(8)}$RESET"

        return when (event) {
            is RunQueued -> {
                "$time $status ${BOLD}Workflow Queued:$RESET ${event.run.name} ${formatBranch(event.run)}"
            }
            is RunStarted -> {
                "$time $status ${BOLD}Workflow Started:$RESET ${event.run.name} ${formatBranch(event.run)}"
            }
            is RunCompleted -> {
                "$time $status ${BOLD}Workflow Completed:$RESET ${event.run.name} ${formatBranch(event.run)}"
            }
            is JobStarted -> {
                "$time $status   Job: ${event.job.name} ${formatBranch(event.run)}"
            }
            is JobCompleted -> {
                "$time $status   Job: ${event.job.name} ${formatBranch(event.run)}"
            }
            is StepStarted -> {
                "$time $status     Step: ${event.step.name} ${formatBranch(event.run)}"
            }
            is StepCompleted -> {
                "$time $status     Step: ${event.step.name} ${formatBranch(event.run)}"
            }
        }
    }

    private fun formatTime(instant: Instant): String {
        val local = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        return "$GRAY[${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}:${local.second.toString().padStart(2, '0')}]$RESET"
    }

    private fun formatBranch(run: WorkflowRun): String {
        return "$GRAY(${run.branch} @ ${run.commitSha.take(7)})$RESET"
    }

    private fun getStatusTag(event: MonitorEvent): Pair<String, String> {
        return when (event) {
            is RunQueued -> "[WAIT]" to YELLOW
            is RunStarted -> "[RUN]" to BLUE
            is RunCompleted -> {
                if (event.run.conclusion == GitHubConclusion.SUCCESS) "[OK]" to GREEN else "[FAIL]" to RED
            }
            is JobStarted -> "[RUN]" to BLUE
            is JobCompleted -> {
                if (event.job.conclusion == GitHubConclusion.SUCCESS) "[OK]" to GREEN else "[FAIL]" to RED
            }
            is StepStarted -> "..." to CYAN
            is StepCompleted -> {
                if (event.step.conclusion == GitHubConclusion.SUCCESS) "[OK]" to GREEN else "[FAIL]" to RED
            }
        }
    }
}
