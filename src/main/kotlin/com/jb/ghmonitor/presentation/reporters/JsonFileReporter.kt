package com.jb.ghmonitor.presentation.reporters

import com.jb.ghmonitor.domain.model.MonitorEvent
import com.jb.ghmonitor.domain.model.RunQueued
import com.jb.ghmonitor.domain.model.RunStarted
import com.jb.ghmonitor.domain.model.RunCompleted
import com.jb.ghmonitor.domain.model.JobStarted
import com.jb.ghmonitor.domain.model.JobCompleted
import com.jb.ghmonitor.domain.model.StepStarted
import com.jb.ghmonitor.domain.model.StepCompleted
import com.jb.ghmonitor.presentation.reporters.Reporter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class JsonFileReporter(private val file: File) : Reporter {

    private val json = Json { encodeDefaults = true }

    init {
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            file.createNewFile()
        }
    }

    override fun report(event: MonitorEvent) {
        val dto = event.toDto()
        val line = json.encodeToString(dto)
        file.appendText("$line\n")
    }

    private fun MonitorEvent.toDto(): ReportEventDto {
        return when (this) {
            is RunQueued -> ReportEventDto("RunQueued", timestamp.toString(), runId = run.id, runName = run.name, branch = run.branch)
            is RunStarted -> ReportEventDto("RunStarted", timestamp.toString(), runId = run.id, runName = run.name, branch = run.branch)
            is RunCompleted -> ReportEventDto("RunCompleted", timestamp.toString(), runId = run.id, runName = run.name, branch = run.branch, conclusion = run.conclusion?.value)
            is JobStarted -> ReportEventDto("JobStarted", timestamp.toString(), runId = run.id, runName = run.name, jobId = job.id, jobName = job.name)
            is JobCompleted -> ReportEventDto("JobCompleted", timestamp.toString(), runId = run.id, runName = run.name, jobId = job.id, jobName = job.name, conclusion = job.conclusion?.value)
            is StepStarted -> ReportEventDto("StepStarted", timestamp.toString(), runId = run.id, runName = run.name, jobId = job.id, jobName = job.name, stepName = step.name, stepNumber = step.number)
            is StepCompleted -> ReportEventDto("StepCompleted", timestamp.toString(), runId = run.id, runName = run.name, jobId = job.id, jobName = job.name, stepName = step.name, stepNumber = step.number, conclusion = step.conclusion?.value)
        }
    }
}

@Serializable
data class ReportEventDto(
    val event: String,
    val timestamp: String,
    @SerialName("run_id") val runId: Long,
    @SerialName("run_name") val runName: String,
    val branch: String? = null,
    @SerialName("job_id") val jobId: Long? = null,
    @SerialName("job_name") val jobName: String? = null,
    @SerialName("step_name") val stepName: String? = null,
    @SerialName("step_number") val stepNumber: Int? = null,
    val conclusion: String? = null
)

