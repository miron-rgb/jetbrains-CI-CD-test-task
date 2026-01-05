package com.jb.ghmonitor.domain.model

import kotlinx.datetime.Instant

enum class GitHubStatus(val value: String) {
    QUEUED("queued"),
    IN_PROGRESS("in_progress"),
    COMPLETED("completed"),
    WAITING("waiting"),
    REQUESTED("requested"),
    PENDING("pending"),
    UNKNOWN("unknown");

    companion object {
        fun fromString(value: String?): GitHubStatus {
            return entries.find { it.value.equals(value, ignoreCase = true) } ?: UNKNOWN
        }
    }
}

enum class GitHubConclusion(val value: String) {
    SUCCESS("success"),
    FAILURE("failure"),
    NEUTRAL("neutral"),
    CANCELLED("cancelled"),
    SKIPPED("skipped"),
    TIMED_OUT("timed_out"),
    ACTION_REQUIRED("action_required"),
    UNKNOWN("unknown");

    companion object {
        fun fromString(value: String?): GitHubConclusion? {
            if (value == null) return null
            return entries.find { it.value.equals(value, ignoreCase = true) } ?: UNKNOWN
        }
    }
}

data class WorkflowRun(
    val id: Long,
    val name: String,
    val status: GitHubStatus,
    val conclusion: GitHubConclusion?,
    val htmlUrl: String,
    val branch: String,
    val commitSha: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val runStartedAt: Instant?,
    val jobs: List<Job> = emptyList()
)

data class Job(
    val id: Long,
    val name: String,
    val status: GitHubStatus,
    val conclusion: GitHubConclusion?,
    val startedAt: Instant?,
    val completedAt: Instant?,
    val steps: List<Step> = emptyList()
)

data class Step(
    val name: String,
    val status: GitHubStatus,
    val conclusion: GitHubConclusion?,
    val number: Int,
    val startedAt: Instant?,
    val completedAt: Instant?
)
