package com.example.myapplication.util

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.ui.viewmodel.AnalyticsPeriod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object CsvExportHelper {

    private const val TAG = "CsvExportHelper"
    const val CSV_HEADER = "ID,Date,Title,Type,Category,Amount,Notes"

    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    private val dailyFileFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    private val monthlyFileFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)

    private val UTF8_BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    /**
     * Formats a list of [TransactionEntity] records into an Excel-compatible RFC 4180 CSV string
     * with headers: ID,Date,Title,Type,Category,Amount,Notes.
     */
    fun formatTransactionsToCsv(
        transactions: List<TransactionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val builder = StringBuilder()
        builder.append(CSV_HEADER).append("\r\n")

        transactions.forEach { transaction ->
            val formattedDate = Instant.ofEpochMilli(transaction.dateTimestamp)
                .atZone(zoneId)
                .format(dateTimeFormatter)
            val formattedAmount = String.format(Locale.US, "%.2f", transaction.amount)

            val row = listOf(
                transaction.id.toString(),
                formattedDate,
                escapeCsvField(transaction.title),
                escapeCsvField(transaction.type),
                escapeCsvField(transaction.category),
                formattedAmount,
                escapeCsvField(transaction.notes),
            ).joinToString(separator = ",")

            builder.append(row).append("\r\n")
        }

        return builder.toString()
    }

    /**
     * Escapes a single CSV value according to RFC 4180 / Excel conventions.
     * Wraps values containing commas, quotes, or line breaks in double quotes and doubles
     * any embedded quote characters.
     */
    fun escapeCsvField(value: String): String {
        val requiresQuoting = value.any { char ->
            char == ',' || char == '"' || char == '\n' || char == '\r'
        }
        return if (requiresQuoting) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    /**
     * Generates a descriptive default filename for the exported CSV report, e.g.
     * `BudgetPulse_Report_2026.csv`, `BudgetPulse_Report_2026-11.csv`, or
     * `BudgetPulse_Report_2026-11-26.csv`.
     */
    fun buildDefaultFileName(
        period: AnalyticsPeriod? = null,
        dateMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val localDate = Instant.ofEpochMilli(dateMillis).atZone(zoneId).toLocalDate()
        val suffix = when (period) {
            AnalyticsPeriod.DAILY -> localDate.format(dailyFileFormatter)
            AnalyticsPeriod.MONTHLY -> localDate.format(monthlyFileFormatter)
            AnalyticsPeriod.YEARLY, null -> localDate.year.toString()
        }
        return "BudgetPulse_Report_$suffix.csv"
    }

    /**
     * Writes the formatted CSV content to the given document [Uri] on [Dispatchers.IO].
     * Prepends a UTF-8 BOM so Microsoft Excel detects UTF-8 encoding automatically.
     */
    suspend fun writeCsvToUri(
        context: Context,
        uri: Uri,
        transactions: List<TransactionEntity>,
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val csvContent = formatTransactionsToCsv(transactions)
            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: throw IOException("Unable to open destination file for writing.")

            outputStream.use { stream ->
                stream.write(UTF8_BOM)
                stream.write(csvContent.toByteArray(Charsets.UTF_8))
                stream.flush()
            }

            Log.d(TAG, "Successfully exported ${transactions.size} transactions to $uri")
            Result.success(transactions.size)
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to export transactions to CSV", exception)
            Result.failure(exception)
        }
    }
}
