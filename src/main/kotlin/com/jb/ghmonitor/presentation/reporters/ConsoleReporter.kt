package com.jb.ghmonitor.presentation.reporters

import com.jb.ghmonitor.domain.model.MonitorEvent
import com.jb.ghmonitor.presentation.OutputFormatter
import com.jb.ghmonitor.presentation.reporters.Reporter

class ConsoleReporter : Reporter {

    override fun report(event: MonitorEvent) {
        println(OutputFormatter.format(event))
    }
}

