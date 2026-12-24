package com.example.money.data.backup

import com.example.money.data.backup.readable.ReadableBackupPayload
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupPreview
import com.example.money.domain.backup.ImportResult
import com.example.money.domain.repository.BackupRepository

class BackupRepositoryImpl(
    private val exporter: BackupExporter,
    private val importer: BackupImporter,
) : BackupRepository {

    override suspend fun exportBundle(): BackupBundle = exporter.exportBundle()

    override fun previewBundle(bundle: BackupBundle): BackupPreview =
        ReadableBackupPayload.preview(bundle)

    override suspend fun importBundle(bundle: BackupBundle): ImportResult =
        importer.importBundle(bundle)
}
