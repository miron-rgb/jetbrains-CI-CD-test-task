package com.jb.ghmonitor.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WorkflowRunsResponse(
    @SerialName("workflow_runs") val workflowRuns: List<WorkflowRunDto>
)

@Serializable
data class WorkflowRunDto(
    val id: Long,
    val name: String,
    val status: String?,
    val conclusion: String?,
    @SerialName("html_url") val htmlUrl: String,
    @SerialName("head_branch") val headBranch: String,
    @SerialName("head_sha") val headSha: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("run_started_at") val runStartedAt: String? = null
)

@Serializable
data class JobsResponse(
    val jobs: List<JobDto>
)

@Serializable
data class JobDto(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    @SerialName("started_at") val startedAt: String?,
    @SerialName("completed_at") val completedAt: String?,
    val steps: List<StepDto> = emptyList()
)

@Serializable
data class StepDto(
    val name: String,
    val status: String,
    val conclusion: String?,
    val number: Int,
    @SerialName("started_at") val startedAt: String?,
    @SerialName("completed_at") val completedAt: String?
)
