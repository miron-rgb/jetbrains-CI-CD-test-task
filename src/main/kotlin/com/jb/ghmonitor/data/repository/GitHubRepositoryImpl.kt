package com.jb.ghmonitor.data.repository

import com.jb.ghmonitor.data.api.GitHubApi
import com.jb.ghmonitor.data.model.JobDto
import com.jb.ghmonitor.data.model.StepDto
import com.jb.ghmonitor.data.model.WorkflowRunDto
import com.jb.ghmonitor.domain.GitHubRepository
import com.jb.ghmonitor.domain.model.Job
import com.jb.ghmonitor.domain.model.Step
import com.jb.ghmonitor.domain.model.WorkflowRun
import com.jb.ghmonitor.domain.model.GitHubStatus
import com.jb.ghmonitor.domain.model.GitHubConclusion
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.datetime.Instant

class GitHubRepositoryImpl(
    private val api: GitHubApi
) : GitHubRepository {

    override suspend fun getWorkflowRuns(owner: String, repo: String): List<WorkflowRun> = coroutineScope {
        val runsDto = api.getWorkflowRuns(owner, repo).workflowRuns

        val runsWithJobs = runsDto.map { runDto ->
            async {
                val jobsResponse = api.getJobs(owner, repo, runDto.id)
                runDto.toDomain(jobsResponse.jobs)
            }
        }.awaitAll()

        runsWithJobs
    }

    private fun WorkflowRunDto.toDomain(jobs: List<JobDto>): WorkflowRun {
        return WorkflowRun(
            id = id,
            name = name,
            status = GitHubStatus.fromString(status),
            conclusion = GitHubConclusion.fromString(conclusion),
            htmlUrl = htmlUrl,
            branch = headBranch,
            commitSha = headSha,
            createdAt = Instant.parse(createdAt),
            updatedAt = Instant.parse(updatedAt),
            runStartedAt = runStartedAt?.let { Instant.parse(it) },
            jobs = jobs.map { it.toDomain() }
        )
    }

    private fun JobDto.toDomain(): Job {
        return Job(
            id = id,
            name = name,
            status = GitHubStatus.fromString(status),
            conclusion = GitHubConclusion.fromString(conclusion),
            startedAt = startedAt?.let { Instant.parse(it) },
            completedAt = completedAt?.let { Instant.parse(it) },
            steps = steps.map { it.toDomain() }
        )
    }

    private fun StepDto.toDomain(): Step {
        return Step(
            name = name,
            status = GitHubStatus.fromString(status),
            conclusion = GitHubConclusion.fromString(conclusion),
            number = number,
            startedAt = startedAt?.let { Instant.parse(it) },
            completedAt = completedAt?.let { Instant.parse(it) }
        )
    }
}
