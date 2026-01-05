package com.jb.ghmonitor.presentation.reporters

import com.jb.ghmonitor.domain.model.*
import java.io.File

class ShellHookReporter(
    private val command: String,
    private val executor: ProcessExecutor = SystemProcessExecutor()
) : Reporter {
    override fun report(event: MonitorEvent) {
        val os = System.getProperty("os.name").lowercase()
        val shell = if (os.contains("win")) "powershell.exe" else "bash"
        val arg = if (os.contains("win")) "-Command" else "-c"

        val env = mutableMapOf<String, String>()
        env["GH_EVENT_TYPE"] = event::class.simpleName ?: "Unknown"
        env["GH_TIMESTAMP"] = event.timestamp.toString()
        env["GH_RUN_ID"] = event.run.id.toString()
        env["GH_RUN_NAME"] = event.run.name
        env["GH_BRANCH"] = event.run.branch
        env["GH_RUN_STATUS"] = event.run.status.value
        env["GH_RUN_CONCLUSION"] = event.run.conclusion?.value ?: ""

        when (event) {
            is JobStarted -> {
                env["GH_JOB_ID"] = event.job.id.toString()
                env["GH_JOB_NAME"] = event.job.name
                env["GH_JOB_STATUS"] = event.job.status.value
            }
            is JobCompleted -> {
                env["GH_JOB_ID"] = event.job.id.toString()
                env["GH_JOB_NAME"] = event.job.name
                env["GH_JOB_STATUS"] = event.job.status.value
                env["GH_JOB_CONCLUSION"] = event.job.conclusion?.value ?: ""
            }
            is StepStarted -> {
                env["GH_JOB_ID"] = event.job.id.toString()
                env["GH_JOB_NAME"] = event.job.name
                env["GH_STEP_NAME"] = event.step.name
                env["GH_STEP_NUMBER"] = event.step.number.toString()
                env["GH_STEP_STATUS"] = event.step.status.value
            }
            is StepCompleted -> {
                env["GH_JOB_ID"] = event.job.id.toString()
                env["GH_JOB_NAME"] = event.job.name
                env["GH_STEP_NAME"] = event.step.name
                env["GH_STEP_NUMBER"] = event.step.number.toString()
                env["GH_STEP_STATUS"] = event.step.status.value
                env["GH_STEP_CONCLUSION"] = event.step.conclusion?.value ?: ""
            }
            else -> {}
        }

        executor.execute(listOf(shell, arg, command), env)
    }
}

