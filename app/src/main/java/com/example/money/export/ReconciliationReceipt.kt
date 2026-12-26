package com.example.money.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.money.R
import com.example.money.domain.model.Debtor
import com.example.money.domain.util.Formatters
import java.io.File
import java.io.FileOutputStream
import java.text.DateFormat
import java.util.Date

object ReconciliationReceipt {
    fun share(
        context: Context,
        debtor: Debtor,
        shopName: String?,
        premium: Boolean,
    ) {
        val file = writePng(context, debtor, shopName, premium)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.receipt_share_subject, debtor.name))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.receipt_share_title)))
    }

    fun writePng(
        context: Context,
        debtor: Debtor,
        shopName: String?,
        premium: Boolean,
    ): File {
        val width = 1080
        val lineHeight = 52
        val events = buildEvents(context, debtor)
        val height = (420 + events.size * lineHeight).coerceAtLeast(1400)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 48f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 34f
        }
        val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 30f
        }
        var y = 90f
        val header = if (premium && !shopName.isNullOrBlank()) shopName else context.getString(R.string.app_name)
        canvas.drawText(header, 64f, y, title)
        y += 70f
        canvas.drawText(context.getString(R.string.receipt_title), 64f, y, title)
        y += 60f
        canvas.drawText(debtor.name, 64f, y, body)
        y += 50f
        canvas.drawText(
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date()),
            64f,
            y,
            muted,
        )
        y += 70f
        events.forEach { line ->
            canvas.drawText(line, 64f, y, body)
            y += lineHeight
        }
        y += 30f
        canvas.drawText(
            context.getString(
                R.string.receipt_balance,
                Formatters.currencyFromCents(debtor.remainingAmountCents, debtor.currency),
            ),
            64f,
            y,
            title,
        )
        if (!premium) {
            canvas.drawText(
                context.getString(R.string.receipt_free_footer),
                64f,
                (height - 64).toFloat(),
                muted,
            )
        }
        val directory = File(context.cacheDir, "reconciliation_receipts").apply { mkdirs() }
        val file = File(directory, "receipt-${debtor.id}-${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
        bitmap.recycle()
        return file
    }

    private fun buildEvents(context: Context, debtor: Debtor): List<String> {
        val rows = mutableListOf<Pair<Long, String>>()
        val initialCents = (debtor.targetAmountCents - debtor.advances.sumOf { it.amountCents }).coerceAtLeast(0L)
        rows += debtor.dateGiven to context.getString(
            R.string.receipt_event_added,
            Formatters.currencyFromCents(initialCents, debtor.currency),
        )
        debtor.advances.forEach { advance ->
            rows += advance.givenAt to context.getString(
                R.string.receipt_event_added,
                Formatters.currencyFromCents(advance.amountCents, advance.currency),
            )
        }
        debtor.paymentHistory.forEach { payment ->
            rows += payment.paidAt to context.getString(
                R.string.receipt_event_paid,
                Formatters.currencyFromCents(payment.amountCents, payment.currency),
            )
        }
        return rows.sortedBy { it.first }.map { (at, text) ->
            "${DateFormat.getDateInstance(DateFormat.SHORT).format(Date(at))}  $text"
        }
    }
}
