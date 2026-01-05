package com.jb.ghmonitor.presentation.reporters

import com.jb.ghmonitor.domain.model.MonitorEvent

interface Reporter {
    fun report(event: MonitorEvent)
}

