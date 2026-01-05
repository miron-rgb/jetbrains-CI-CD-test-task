package com.jb.ghmonitor.domain

import com.jb.ghmonitor.domain.model.WorkflowRun

interface GitHubRepository {
    suspend fun getWorkflowRuns(owner: String, repo: String): List<WorkflowRun>
}

interface StateRepository {
    suspend fun loadState(repoKey: String): Map<Long, WorkflowRun>
    suspend fun saveState(repoKey: String, state: Map<Long, WorkflowRun>)
}




