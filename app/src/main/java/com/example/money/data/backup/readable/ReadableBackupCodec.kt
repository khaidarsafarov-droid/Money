package com.example.money.data.backup.readable

import android.content.Context
import com.example.money.data.backup.IosBackupBundleAdapter
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupFormatException
import com.example.money.domain.backup.BackupPreview
import com.example.money.export.ReadableBackupPdfWriter
import org.json.JSONObject
import org.json.JSONTokener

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
        val lowerName = fileName?.substringAfterLast('/')?.lowercase().orEmpty()
        if (lowerName.endsWith(".json") || looksLikeRawJson(bytes)) {
            return decodeRawJson(bytes)
        }
        return when (ReadableBackupFormat.detect(bytes, fileName)) {
            ReadableBackupFormat.PDF -> decodePdf(bytes)
            ReadableBackupFormat.TXT -> ReadableBackupTxtCodec.decode(bytes)
            ReadableBackupFormat.XLSX -> ReadableBackupXlsxCodec.decode(bytes)
        }
    }

    fun preview(bytes: ByteArray, fileName: String? = null): BackupPreview =
        ReadableBackupPayload.preview(decode(bytes, fileName))

    private fun looksLikeRawJson(bytes: ByteArray): Boolean {
        val start = if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) 3 else 0
        for (i in start until bytes.size) {
            val ch = bytes[i].toInt().toChar()
            if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r') continue
            return ch == '{'
        }
        return false
    }

    private fun decodeRawJson(bytes: ByteArray): BackupBundle {
        val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF").trim()
        val root = try {
            val tokener = JSONTokener(text)
            val obj = tokener.nextValue() as? JSONObject
                ?: throw BackupFormatException("JSON backup root must be an object")
            if (tokener.nextClean() != '\u0000') {
                throw BackupFormatException("JSON backup contains trailing content")
            }
            obj
        } catch (error: BackupFormatException) {
            throw error
        } catch (error: Exception) {
            throw BackupFormatException("Invalid JSON backup file", error)
        }
        return when {
            IosBackupBundleAdapter.isIosBackupJson(root) -> IosBackupBundleAdapter.convert(root)
            else -> ReadableBackupPayload.decodeJson(text)
        }
    }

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
