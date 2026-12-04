package com.happy.codes.respiro.core.domain.repository

/** Hands the whole log to the platform as a CSV (Pro). */
interface LogExporter {
    suspend fun share()
}
