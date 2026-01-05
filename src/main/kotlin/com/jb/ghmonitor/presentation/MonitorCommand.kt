package com.jb.ghmonitor.presentation

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.jb.ghmonitor.domain.MonitorService
import kotlinx.coroutines.runBlocking

class MonitorCommand : CliktCommand(
    name = "gh-monitor",
    help = "Monitor GitHub workflow runs"
) {
    private val repo by option(help = "Repository in format owner/repo").required()
    private val token by option(help = "GitHub Personal Access Token").required()

    override fun run() {
        // Validation
        val parts = repo.split("/")
        if (parts.size != 2) {
            echo("Invalid repository format. Use owner/repo", err = true)
            return
        }
        val owner = parts[0]
        val repoName = parts[1]

        echo("Starting monitor for $owner/$repoName...")

        runBlocking {
            val app = com.jb.ghmonitor.AppCompositionRoot(token)
            val monitorService = app.monitorService

            monitorService.monitor(owner, repoName).collect { event ->
                echo(OutputFormatter.format(event))
            }
        }
    }
}

