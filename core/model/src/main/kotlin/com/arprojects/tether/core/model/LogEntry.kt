package com.arprojects.tether.core.model

/** [atMillis] memakai jam dinding, agar bisa dicocokkan dengan log di VPS. */
data class LogEntry(val atMillis: Long, val message: String)
