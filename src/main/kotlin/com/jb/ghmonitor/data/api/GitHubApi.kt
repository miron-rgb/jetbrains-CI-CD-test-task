package com.jb.ghmonitor.data.api

import com.jb.ghmonitor.data.model.JobsResponse
import com.jb.ghmonitor.data.model.WorkflowRunsResponse
import retrofit2.http.GET
import retrofit2.http.Path

interface GitHubApi {
    @GET("repos/{owner}/{repo}/actions/runs?per_page=100")
    suspend fun getWorkflowRuns(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): WorkflowRunsResponse

    @GET("repos/{owner}/{repo}/actions/runs/{run_id}/jobs")
    suspend fun getJobs(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): JobsResponse
}

