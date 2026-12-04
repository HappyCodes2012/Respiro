package com.happy.codes.respiro.data.log

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.happy.codes.respiro.core.database.R
import com.happy.codes.respiro.domain.LogCsv
import com.happy.codes.respiro.di.IoDispatcher
import com.happy.codes.respiro.domain.repository.LogExporter
import com.happy.codes.respiro.domain.repository.LogRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

/** Writes the whole log to a CSV in the app's cache and opens the share sheet for it (Pro). */
class AndroidLogExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val log: LogRepository,
    @IoDispatcher private val io: CoroutineDispatcher,
) : LogExporter {
    override suspend fun share() {
        val csv = LogCsv.build(log.all.first())
        val file = withContext(io) {
            File(context.cacheDir, "exports").apply { mkdirs() }
                .resolve("respiro-log-${LocalDate.now()}.csv")
                .apply { writeText(csv) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/csv")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.export_subject))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, context.getString(R.string.export_chooser)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
