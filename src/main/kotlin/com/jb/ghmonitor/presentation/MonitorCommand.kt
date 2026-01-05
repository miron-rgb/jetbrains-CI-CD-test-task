package com.jb.ghmonitor.presentation

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.jb.ghmonitor.AppCompositionRoot
import com.jb.ghmonitor.domain.model.*
import com.jb.ghmonitor.domain.logic.EventFilter
import com.jb.ghmonitor.presentation.reporters.ConsoleReporter
import com.jb.ghmonitor.presentation.reporters.JsonFileReporter
import com.jb.ghmonitor.presentation.reporters.Reporter
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.runBlocking
import java.io.File

import com.github.ajalt.clikt.parameters.options.flag
import com.jb.ghmonitor.presentation.reporters.DesktopNotificationReporter
import com.jb.ghmonitor.presentation.reporters.ShellHookReporter

class MonitorCommand : CliktCommand(
    name = "gh-monitor",
    help = "Monitor GitHub workflow runs"
) {
    private val repo by option(help = "Repository in format owner/repo").required()
    private val token by option(help = "GitHub Personal Access Token").required()
    private val jsonLog by option(help = "Path to output JSON log file (optional)")
    private val branchPattern by option(help = "Regex pattern to filter by branch name")
    private val eventType by option(help = "Filter by event type (Run, Job, Step)").multiple()
    private val status by option(help = "Filter by status (queued, in_progress, completed)").multiple()
    private val conclusion by option(help = "Filter by conclusion (success, failure, etc)").multiple()
    private val notify by option(help = "Enable desktop notifications").flag()
    private val hook by option(help = "Shell command to execute on event")

    override fun run() {
        val parts = repo.split("/")
        if (parts.size != 2) {
            echo("Invalid repository format. Use owner/repo", err = true)
            return
        }
        val owner = parts[0]
        val repoName = parts[1]

        val reporters = mutableListOf<Reporter>()
        reporters.add(ConsoleReporter())

        jsonLog?.let { path ->
            try {
                reporters.add(JsonFileReporter(File(path)))
                echo("Logging JSON events to $path")
            } catch (e: Exception) {
                echo("Failed to initialize JSON log: ${e.message}", err = true)
            }
        }

        if (notify) {
            reporters.add(DesktopNotificationReporter())
            echo("Desktop notifications enabled")
        }

        hook?.let { cmd ->
            reporters.add(ShellHookReporter(cmd))
            echo("Shell hook enabled: $cmd")
        }

        echo("Starting monitor for $owner/$repoName...")

        val filter = EventFilter(branchPattern, eventType, status, conclusion)

        runBlocking {
            val app = AppCompositionRoot(token)
            val monitorService = app.monitorService

            monitorService.monitor(owner, repoName)
                .filter { filter.matches(it) }
                .collect { event ->
                    reporters.forEach { it.report(event) }
                }
        }
    }
}
