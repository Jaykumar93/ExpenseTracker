package com.tide.security

import com.tide.domain.repo.TransactionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Builds CSV and JSON exports of all payments. The caller writes the text to a file the user
 * picks through the Storage Access Framework (which can be Google Drive). Raw SMS text is never included.
 */
class DataExporter @Inject constructor(
    private val transactions: TransactionRepository,
) {
    suspend fun buildCsv(): String = ExportFormat.csv(transactions.observeAll().first())

    suspend fun buildJson(): String =
        ExportFormat.json(transactions.observeAll().first(), exportedAtMillis = System.currentTimeMillis())
}
