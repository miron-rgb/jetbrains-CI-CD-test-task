package com.jb.ghmonitor.presentation.reporters

import com.jb.ghmonitor.domain.model.*

class DesktopNotificationReporter(
    private val executor: ProcessExecutor = SystemProcessExecutor()
) : Reporter {
    override fun report(event: MonitorEvent) {
        val title = "GitHub Actions: ${event.run.name}"
        val message = formatMessage(event)

        sendNotification(title, message)
    }

    private fun formatMessage(event: MonitorEvent): String {
        return when (event) {
            is RunQueued -> "Run Queued on ${event.run.branch}"
            is RunStarted -> "Run Started on ${event.run.branch}"
            is RunCompleted -> "Run ${event.run.conclusion?.value ?: "Finished"} (${event.run.branch})"
            is JobStarted -> "Job Started: ${event.job.name}"
            is JobCompleted -> "Job ${event.job.conclusion?.value ?: "Finished"}: ${event.job.name}"
            is StepStarted -> "Step Started: ${event.step.name}"
            is StepCompleted -> "Step ${event.step.conclusion?.value ?: "Finished"}: ${event.step.name}"
        }
    }

    private fun sendNotification(title: String, message: String) {
        val os = System.getProperty("os.name").lowercase()
        val command = when {
            os.contains("linux") -> listOf("notify-send", title, message)
            os.contains("mac") -> listOf("osascript", "-e", "display notification \"$message\" with title \"$title\"")
            else -> return
        }

        executor.execute(command)
    }
}

