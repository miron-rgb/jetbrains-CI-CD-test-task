package com.jb.ghmonitor.presentation.reporters

interface ProcessExecutor {
    fun execute(command: List<String>, env: Map<String, String> = emptyMap())
}

class SystemProcessExecutor : ProcessExecutor {
    override fun execute(command: List<String>, env: Map<String, String>) {
        try {
            val pb = ProcessBuilder(command)
            if (env.isNotEmpty()) {
                pb.environment().putAll(env)
            }
            pb.start()
        } catch (e: Exception) {
            System.err.println("Failed to execute process: ${e.message}")
        }
    }
}

