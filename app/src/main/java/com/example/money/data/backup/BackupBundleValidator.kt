package com.example.money.data.backup

import com.example.money.domain.backup.BackupAutopilotPreferences
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupClient
import com.example.money.domain.backup.BackupCalendarPreferences
import com.example.money.domain.backup.BackupDebtPayment
import com.example.money.domain.backup.BackupDebtor
import com.example.money.domain.backup.BackupException
import com.example.money.domain.backup.BackupExpense
import com.example.money.domain.backup.BackupFormatException
import com.example.money.domain.backup.BackupGamificationPreferences
import com.example.money.domain.backup.BackupGoal
import com.example.money.domain.backup.BackupGoalAction
import com.example.money.domain.backup.BackupGoalPsychologyPreferences
import com.example.money.domain.backup.BackupNote
import com.example.money.domain.backup.BackupNoteLine
import com.example.money.domain.backup.BackupIntegrityException
import com.example.money.domain.backup.BackupLuckDiaryEntry
import com.example.money.domain.backup.BackupManifest
import com.example.money.domain.backup.BackupPersonalDebtPreferences
import com.example.money.domain.backup.BackupPreferences
import com.example.money.domain.backup.BackupPreview
import com.example.money.domain.backup.BackupPrivacyPreferences
import com.example.money.domain.backup.BackupRecordCounts
import com.example.money.domain.backup.BackupTransfer
import com.example.money.domain.backup.BackupUserPreferences
import com.example.money.domain.backup.BackupValidationException
import com.example.money.domain.backup.BackupVisionImage
import com.example.money.domain.backup.BackupVoicePreferences
import com.example.money.domain.backup.BackupWeeklyCheckInPreferences
import com.example.money.domain.backup.UnsupportedBackupVersionException
import kotlin.io.encoding.Base64
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.security.MessageDigest


internal fun BackupBundleCodec.validateBundle(bundle: BackupBundle) {
    val counts = BackupRecordCounts.from(bundle)
    validateRecordCount(counts)
    if (bundle.manifest.createdAtEpochMillis < 0L) {
        throw BackupValidationException("Backup creation time must not be negative")
    }
    if (bundle.manifest.appVersionName.isBlank()) {
        throw BackupValidationException("Backup app version must not be blank")
    }

    validateUniqueSyncIds(BackupBundleKeys.KEY_GOALS, bundle.goals.map { it.syncId })
    validateUniqueSyncIds(BackupBundleKeys.KEY_DEBTORS, bundle.debtors.map { it.syncId })
    validateUniqueSyncIds(BackupBundleKeys.KEY_DEBT_PAYMENTS, bundle.debtPayments.map { it.syncId })
    validateUniqueSyncIds(BackupBundleKeys.KEY_TRANSFERS, bundle.transfers.map { it.syncId })
    validateUniqueSyncIds(BackupBundleKeys.KEY_EXPENSES, bundle.expenses.map { it.syncId })
    validateUniqueSyncIds(BackupBundleKeys.KEY_LUCK_DIARY_ENTRIES, bundle.luckDiaryEntries.map { it.syncId })
    validateUniqueSyncIds(BackupBundleKeys.KEY_GOAL_ACTIONS, bundle.goalActions.map { it.syncId })
    validateUniqueSyncIds(BackupBundleKeys.KEY_NOTES, bundle.notes.map { it.syncId })
    validateUniqueSyncIds(BackupBundleKeys.KEY_NOTE_LINES, bundle.noteLines.map { it.syncId })
    validateUniqueSyncIds(BackupBundleKeys.KEY_CLIENTS, bundle.clients.map { it.syncId })
    validateUniqueSyncIds(BackupBundleKeys.KEY_DEBT_ADVANCES, bundle.debtAdvances.map { it.syncId })
    validateRelations(bundle)

    bundle.transfers.forEach {
        if (!it.amount.isFinite()) {
            throw BackupValidationException("Transfer ${it.syncId} has a non-finite amount")
        }
    }
    bundle.expenses.forEach {
        if (!it.amount.isFinite()) {
            throw BackupValidationException("Expense ${it.syncId} has a non-finite amount")
        }
    }
    validatePreferences(bundle.preferences)
    bundle.visionImage?.let(::validateVisionImage)
}

internal fun BackupBundleCodec.validateRecordCount(counts: BackupRecordCounts) {
    if (counts.total > maxRecordCount) {
        throw BackupValidationException(
            "Backup contains ${counts.total} records; maximum is $maxRecordCount",
        )
    }
}

private fun BackupBundleCodec.validateRelations(bundle: BackupBundle) {
    val goalIds = bundle.goals.mapTo(mutableSetOf()) { it.syncId }
    val debtorIds = bundle.debtors.mapTo(mutableSetOf()) { it.syncId }
    val clientIds = bundle.clients.mapTo(mutableSetOf()) { it.syncId }
    bundle.debtors.forEach { debtor ->
        validateOptionalReference("Debtor ${debtor.syncId}", "client", debtor.clientSyncId, clientIds)
    }
    val paymentIds = bundle.debtPayments.mapTo(mutableSetOf()) { it.syncId }

    bundle.debtPayments.forEach { payment ->
        validateReference("Debt payment ${payment.syncId}", "debtor", payment.debtorSyncId, debtorIds)
    }
    bundle.debtAdvances.forEach { advance ->
        validateReference("Debt advance ${advance.syncId}", "debtor", advance.debtorSyncId, debtorIds)
    }
    bundle.transfers.forEach { transfer ->
        validateOptionalReference("Transfer ${transfer.syncId}", "goal", transfer.goalSyncId, goalIds)
        validateOptionalReference("Transfer ${transfer.syncId}", "debtor", transfer.debtorSyncId, debtorIds)
        validateOptionalReference(
            "Transfer ${transfer.syncId}",
            "debt payment",
            transfer.debtPaymentSyncId,
            paymentIds,
        )
    }
    bundle.expenses.forEach { expense ->
        validateOptionalReference("Expense ${expense.syncId}", "debtor", expense.debtorSyncId, debtorIds)
        validateOptionalReference(
            "Expense ${expense.syncId}",
            "debt payment",
            expense.debtPaymentSyncId,
            paymentIds,
        )
    }
    val noteIds = bundle.notes.mapTo(mutableSetOf()) { it.syncId }
    bundle.goalActions.forEach { action ->
        validateReference("Goal action ${action.syncId}", "goal", action.goalSyncId, goalIds)
    }
    bundle.noteLines.forEach { line ->
        validateReference("Note line ${line.syncId}", "note", line.noteSyncId, noteIds)
    }
}

private fun BackupBundleCodec.validatePreferences(preferences: BackupPreferences) {
    if (preferences.appLanguage.isBlank() || preferences.currencyRegion.isBlank()) {
        throw BackupValidationException("Portable language and currency preferences must not be blank")
    }
    if (preferences.voice.reportHour !in 0..23 ||
        preferences.voice.reportMinute !in 0..59 ||
        preferences.autopilot.reminderHour !in 0..23 ||
        preferences.autopilot.reminderMinute !in 0..59 ||
        preferences.weeklyCheckIn.hour !in 0..23
    ) {
        throw BackupValidationException("Portable reminder time is outside its valid range")
    }
    if (preferences.goalPsychology.paydayDayOfMonth !in 1..31) {
        throw BackupValidationException("Portable payday must be between 1 and 31")
    }
    if (preferences.user.age != null && preferences.user.age !in 1..150) {
        throw BackupValidationException("Portable user age is outside its valid range")
    }
}

private fun BackupBundleCodec.validateVisionImage(image: BackupVisionImage) {
    if (image.fileName.isBlank() ||
        image.fileName.contains('/') ||
        image.fileName.contains('\\') ||
        !image.mimeType.startsWith("image/") ||
        image.base64Data.isBlank()
    ) {
        throw BackupValidationException("Vision image metadata is invalid")
    }
    val maxBase64Length = ((maxVisionImageBytes.toLong() + 2L) / 3L) * 4L
    if (image.base64Data.length.toLong() > maxBase64Length) {
        throw BackupValidationException(
            "Vision image exceeds maximum size of $maxVisionImageBytes bytes",
        )
    }
    val imageBytes = try {
        Base64.decode(image.base64Data)
    } catch (error: IllegalArgumentException) {
        throw BackupValidationException("Vision image is not valid base64")
    }
    if (imageBytes.size > maxVisionImageBytes) {
        throw BackupValidationException(
            "Vision image exceeds maximum size of $maxVisionImageBytes bytes",
        )
    }
}

private fun BackupBundleCodec.validateUniqueSyncIds(recordType: String, ids: List<String>) {
    if (ids.any(String::isBlank)) {
        throw BackupValidationException("$recordType contains a blank sync ID")
    }
    if (ids.toSet().size != ids.size) {
        throw BackupValidationException("$recordType contains duplicate sync IDs")
    }
}

private fun BackupBundleCodec.validateOptionalReference(
    owner: String,
    field: String,
    syncId: String?,
    validIds: Set<String>,
) {
    syncId?.let { validateReference(owner, field, it, validIds) }
}

private fun BackupBundleCodec.validateReference(
    owner: String,
    field: String,
    syncId: String,
    validIds: Set<String>,
) {
    if (syncId.isBlank() || syncId !in validIds) {
        throw BackupValidationException("$owner references an unknown $field sync ID")
    }
}

internal fun BackupBundleCodec.validateVersion(version: Int) {
    if (version != BackupBundle.CURRENT_FORMAT_VERSION) {
        throw UnsupportedBackupVersionException(version)
    }
}

internal fun BackupBundleCodec.validateEncodedSize(size: Int) {
    if (size > maxBundleBytes) {
        throw BackupValidationException(
            "Backup bundle exceeds maximum size of $maxBundleBytes bytes",
        )
    }
}

