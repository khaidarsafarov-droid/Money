package com.example.money.domain.repository

import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupPreview
import com.example.money.domain.backup.ImportResult

interface BackupRepository {
    suspend fun exportBundle(): BackupBundle

    fun previewBundle(bundle: BackupBundle): BackupPreview

    suspend fun importBundle(bundle: BackupBundle): ImportResult
}
