package com.example.money.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.money.R
import com.example.money.data.backup.readable.ReadableBackupFormat
import java.io.File

object ReadableBackupShare {
    fun cacheFile(context: Context, fileName: String): File {
        val directory = File(context.cacheDir, "readable_backups")
        directory.mkdirs()
        return File(directory, fileName)
    }

    fun open(context: Context, file: File, format: ReadableBackupFormat) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, format.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.backup_open_action)),
        )
    }

    fun share(context: Context, file: File, format: ReadableBackupFormat) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.backup_share_action)),
        )
    }
}
