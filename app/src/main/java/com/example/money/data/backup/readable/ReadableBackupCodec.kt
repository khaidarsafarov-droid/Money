package com.example.money.data.backup.readable

import android.content.Context
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupFormatException
import com.example.money.domain.backup.BackupPreview
import com.example.money.export.ReadableBackupPdfWriter

class ReadableBackupCodec(
    private val context: Context,
) {
    fun encode(bundle: BackupBundle, format: ReadableBackupFormat): ByteArray =
        when (format) {
            ReadableBackupFormat.PDF -> ReadableBackupPdfWriter.encode(context, bundle)
            ReadableBackupFormat.TXT -> ReadableBackupTxtCodec.encode(bundle)
            ReadableBackupFormat.XLSX -> ReadableBackupXlsxCodec.encode(bundle)
        }

    fun decode(bytes: ByteArray, fileName: String? = null): BackupBundle {
        if (bytes.isEmpty()) {
            throw BackupFormatException("Backup file is empty")
        }
        return when (ReadableBackupFormat.detect(bytes, fileName)) {
            ReadableBackupFormat.PDF -> decodePdf(bytes)
            ReadableBackupFormat.TXT -> ReadableBackupTxtCodec.decode(bytes)
            ReadableBackupFormat.XLSX -> ReadableBackupXlsxCodec.decode(bytes)
        }
    }

    fun preview(bytes: ByteArray, fileName: String? = null): BackupPreview =
        ReadableBackupPayload.preview(decode(bytes, fileName))

    private fun decodePdf(bytes: ByteArray): BackupBundle {
        val latin = bytes.toString(Charsets.ISO_8859_1)
        if (!latin.contains(ReadableBackupPayload.BEGIN_MARKER)) {
            throw BackupFormatException("PDF backup does not contain readable restore data")
        }
        val extracted = ReadableBackupPayload.extractRestoreJson(latin)
        val json = extracted.toByteArray(Charsets.ISO_8859_1).toString(Charsets.UTF_8)
        return ReadableBackupPayload.decodeJson(json)
    }
}
