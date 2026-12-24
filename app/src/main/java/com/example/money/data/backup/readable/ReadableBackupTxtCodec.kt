package com.example.money.data.backup.readable

import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupFormatException

object ReadableBackupTxtCodec {
    fun encode(bundle: BackupBundle): ByteArray {
        val json = ReadableBackupPayload.encodeJson(bundle)
        val text = buildString {
            append(ReadableBackupHumanText.render(bundle))
            appendLine()
            appendLine("=== ВОССТАНОВЛЕНИЕ ===")
            appendLine("Служебный блок ниже нужен приложению, чтобы вернуть данные. Его не нужно править.")
            appendLine()
            append(ReadableBackupPayload.wrapRestoreBlock(json))
            appendLine()
        }
        return text.toByteArray(Charsets.UTF_8)
    }

    fun decode(bytes: ByteArray): BackupBundle {
        if (bytes.isEmpty()) {
            throw BackupFormatException("Backup file is empty")
        }
        val text = bytes.toString(Charsets.UTF_8)
        return ReadableBackupPayload.decodeJson(ReadableBackupPayload.extractRestoreJson(text))
    }
}
