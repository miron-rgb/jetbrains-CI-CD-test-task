package com.jb.ghmonitor.data.repository

import com.jb.ghmonitor.data.model.StoredJob
import com.jb.ghmonitor.data.model.StoredState
import com.jb.ghmonitor.data.model.StoredStep
import com.jb.ghmonitor.data.model.StoredWorkflowRun
import com.jb.ghmonitor.domain.StateRepository
import com.jb.ghmonitor.domain.model.Job
import com.jb.ghmonitor.domain.model.Step
import com.jb.ghmonitor.domain.model.WorkflowRun
import com.jb.ghmonitor.domain.model.GitHubStatus
import com.jb.ghmonitor.domain.model.GitHubConclusion
import kotlinx.datetime.Instant
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.absolutePathString
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

class FileSystemStateRepository(
    private val storageDir: Path = Paths.get(System.getProperty("user.home"), ".gh-monitor")
) : StateRepository {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    init {
        if (!storageDir.exists()) {
            Files.createDirectories(storageDir)
        }
    }

    override suspend fun loadState(repoKey: String): Map<Long, WorkflowRun> {
        val file = getFile(repoKey)
        println("Checking state file: ${file.absolutePathString()}")

        if (!file.exists()) {
            println("State file not found. Starting fresh.")
            return emptyMap()
        }

        return try {
            val content = file.readText()
            if (content.isBlank()) {
                println("State file is empty.")
                return emptyMap()
            }

            val storedState = json.decodeFromString<StoredState>(content)
            println("Successfully loaded state for ${storedState.runs.size} runs.")
            storedState.runs.mapValues { it.value.toDomain() }
        } catch (e: Exception) {
            System.err.println("Warning: Failed to load state from ${file.absolutePathString()}: ${e.message}")
            emptyMap()
        }
    }

    override suspend fun saveState(repoKey: String, state: Map<Long, WorkflowRun>) {
        val file = getFile(repoKey)
        val tempFile = file.resolveSibling(file.fileName.toString() + ".tmp")

        try {
            val storedState = StoredState(state.mapValues { it.value.toStored() })
            val content = json.encodeToString(storedState)

            tempFile.writeText(content)
            Files.move(tempFile, file, java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
        } catch (e: Exception) {
            System.err.println("Error saving state: ${e.message}")
        }
    }

    private fun getFile(repoKey: String): Path {
        val sanitizedKey = repoKey.replace("/", "_").replace("\\", "_")
        return storageDir.resolve("state_$sanitizedKey.json")
    }

    // Mappers

    private fun StoredWorkflowRun.toDomain(): WorkflowRun = WorkflowRun(
        id = id,
        name = name,
        status = GitHubStatus.fromString(status),
        conclusion = GitHubConclusion.fromString(conclusion),
        htmlUrl = htmlUrl,
        branch = branch,
        commitSha = commitSha,
        createdAt = Instant.parse(createdAt),
        updatedAt = Instant.parse(updatedAt),
        runStartedAt = runStartedAt?.let { Instant.parse(it) },
        jobs = jobs.map { it.toDomain() }
    )

    private fun StoredJob.toDomain(): Job = Job(
        id = id,
        name = name,
        status = GitHubStatus.fromString(status),
        conclusion = GitHubConclusion.fromString(conclusion),
        startedAt = startedAt?.let { Instant.parse(it) },
        completedAt = completedAt?.let { Instant.parse(it) },
        steps = steps.map { it.toDomain() }
    )

    private fun StoredStep.toDomain(): Step = Step(
        name = name,
        status = GitHubStatus.fromString(status),
        conclusion = GitHubConclusion.fromString(conclusion),
        number = number,
        startedAt = startedAt?.let { Instant.parse(it) },
        completedAt = completedAt?.let { Instant.parse(it) }
    )

    private fun WorkflowRun.toStored(): StoredWorkflowRun = StoredWorkflowRun(
        id = id,
        name = name,
        status = status.value,
        conclusion = conclusion?.value,
        htmlUrl = htmlUrl,
        branch = branch,
        commitSha = commitSha,
        createdAt = createdAt.toString(),
        updatedAt = updatedAt.toString(),
        runStartedAt = runStartedAt?.toString(),
        jobs = jobs.map { it.toStored() }
    )

    private fun Job.toStored(): StoredJob = StoredJob(
        id = id,
        name = name,
        status = status.value,
        conclusion = conclusion?.value,
        startedAt = startedAt?.toString(),
        completedAt = completedAt?.toString(),
        steps = steps.map { it.toStored() }
    )

    private fun Step.toStored(): StoredStep = StoredStep(
        name = name,
        status = status.value,
        conclusion = conclusion?.value,
        number = number,
        startedAt = startedAt?.toString(),
        completedAt = completedAt?.toString()
    )
}
