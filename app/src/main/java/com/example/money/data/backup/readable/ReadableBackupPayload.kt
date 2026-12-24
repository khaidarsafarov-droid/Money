package com.example.money.data.backup.readable

import com.example.money.data.backup.BackupBundleCodec
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupFormatException
import com.example.money.domain.backup.BackupPreview

internal object ReadableBackupPayload {
    const val BEGIN_MARKER = "-----BEGIN MONEY READABLE BACKUP-----"
    const val END_MARKER = "-----END MONEY READABLE BACKUP-----"

    private val codec = BackupBundleCodec()

    fun encodeJson(bundle: BackupBundle): String =
        codec.encode(bundle).toString(Charsets.UTF_8)

    fun decodeJson(json: String): BackupBundle =
        codec.decode(json.toByteArray(Charsets.UTF_8))

    fun preview(bundle: BackupBundle): BackupPreview {
        val canonical = codec.canonicalize(bundle)
        return BackupPreview(
            formatVersion = canonical.manifest.formatVersion,
            createdAtEpochMillis = canonical.manifest.createdAtEpochMillis,
            appVersionName = canonical.manifest.appVersionName,
            recordCounts = canonical.manifest.recordCounts,
            contentSha256 = canonical.manifest.contentSha256,
            hasVisionImage = canonical.visionImage != null,
        )
    }

    fun wrapRestoreBlock(json: String): String = buildString {
        appendLine(BEGIN_MARKER)
        appendLine(json)
        append(END_MARKER)
    }

    fun extractRestoreJson(text: String): String {
        val start = text.indexOf(BEGIN_MARKER)
        val end = text.indexOf(END_MARKER)
        if (start < 0 || end < 0 || end <= start) {
            throw BackupFormatException("Readable backup is missing the restore block")
        }
        return text.substring(start + BEGIN_MARKER.length, end).trim()
    }

    fun extractRestoreJson(bytes: ByteArray): String =
        extractRestoreJson(bytes.toString(Charsets.UTF_8))
}
