package com.jb.ghmonitor.data.model

import kotlinx.serialization.Serializable

@Serializable
data class StoredState(
    val runs: Map<Long, StoredWorkflowRun>
)

@Serializable
data class StoredWorkflowRun(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val htmlUrl: String,
    val branch: String,
    val commitSha: String,
    val createdAt: String,
    val updatedAt: String,
    val runStartedAt: String? = null,
    val jobs: List<StoredJob> = emptyList()
)

@Serializable
data class StoredJob(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val startedAt: String?,
    val completedAt: String?,
    val steps: List<StoredStep> = emptyList()
)

@Serializable
data class StoredStep(
    val name: String,
    val status: String,
    val conclusion: String?,
    val number: Int,
    val startedAt: String?,
    val completedAt: String?
)
