package com.example.money.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.money.R
import com.example.money.domain.model.Debtor
import com.example.money.domain.util.DebtHistoryStatementEngine
import java.io.File

object DebtHistoryShare {
    fun sharePersonHistory(context: Context, allDebts: List<Debtor>, selected: Debtor) {
        val debts = DebtHistoryStatementEngine.debtsForPerson(allDebts, selected)
        share(context, selected.name, debts)
    }

    fun shareContactHistory(
        context: Context,
        allDebts: List<Debtor>,
        lookupKey: String,
        displayName: String,
    ) {
        val debts = DebtHistoryStatementEngine.debtsForContact(allDebts, lookupKey)
        share(context, displayName, debts)
    }

    fun writeStatementFile(
        context: Context,
        personName: String,
        debts: List<Debtor>,
        generatedAt: Long = System.currentTimeMillis(),
    ): File {
        val statement = DebtHistoryStatementEngine.build(personName, debts, generatedAt)
        val formatted = DebtHistoryStatementFormatter.format(context, statement)
        val directory = File(context.cacheDir, "debt_statements")
        val file = File(directory, DebtHistoryFileNames.statementFileName(personName, generatedAt))
        DebtHistoryPdfWriter.write(context, file, formatted)
        return file
    }

    private fun share(context: Context, personName: String, debts: List<Debtor>) {
        val file = writeStatementFile(context, personName, debts)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.debt_share_history_subject, personName))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.debt_share_history)),
        )
    }
}
