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

class BackupBundleCodec(
    internal val maxBundleBytes: Int = DEFAULT_MAX_BUNDLE_BYTES,
    internal val maxRecordCount: Int = DEFAULT_MAX_RECORD_COUNT,
    internal val maxVisionImageBytes: Int = DEFAULT_MAX_VISION_IMAGE_BYTES,
) {

    init {
        require(maxBundleBytes > 0) { "maxBundleBytes must be positive" }
        require(maxRecordCount >= 0) { "maxRecordCount must not be negative" }
        require(maxVisionImageBytes >= 0) { "maxVisionImageBytes must not be negative" }
    }

    fun encode(bundle: BackupBundle): ByteArray {
        val canonical = canonicalize(bundle)
        val encoded = encodeRoot(canonical, includeContentHash = true)
            .toString()
            .toByteArray(Charsets.UTF_8)
        validateEncodedSize(encoded.size)
        return encoded
    }

    fun decode(encoded: ByteArray): BackupBundle {
        validateEncodedSize(encoded.size)
        if (encoded.isEmpty()) {
            throw BackupFormatException("Backup bundle is empty")
        }

        return try {
            val tokener = JSONTokener(encoded.toString(Charsets.UTF_8))
            val root = tokener.nextValue() as? JSONObject
                ?: throw BackupFormatException("Backup root must be an object")
            if (tokener.nextClean() != '\u0000') {
                throw BackupFormatException("Backup contains trailing content")
            }
            val manifestJson = root.requiredObject(BackupBundleKeys.KEY_MANIFEST)
            val version = manifestJson.getInt(BackupBundleKeys.KEY_FORMAT_VERSION)
            validateVersion(version)

            val storedCounts = decodeCounts(manifestJson.requiredObject(BackupBundleKeys.KEY_RECORD_COUNTS))
            val storedHash = manifestJson.getString(BackupBundleKeys.KEY_CONTENT_SHA256)
            val data = root.requiredObject(BackupBundleKeys.KEY_DATA)
            val decoded = BackupBundle(
                manifest = BackupManifest(
                    formatVersion = version,
                    createdAtEpochMillis = manifestJson.getLong(BackupBundleKeys.KEY_CREATED_AT),
                    appVersionName = manifestJson.getString(BackupBundleKeys.KEY_APP_VERSION),
                    recordCounts = storedCounts,
                    contentSha256 = storedHash,
                ),
                goals = decodeArray(data, BackupBundleKeys.KEY_GOALS, ::decodeGoal),
                debtors = decodeArray(data, BackupBundleKeys.KEY_DEBTORS, ::decodeDebtor),
                debtPayments = decodeArray(data, BackupBundleKeys.KEY_DEBT_PAYMENTS, ::decodeDebtPayment),
                transfers = decodeArray(data, BackupBundleKeys.KEY_TRANSFERS, ::decodeTransfer),
                expenses = decodeArray(data, BackupBundleKeys.KEY_EXPENSES, ::decodeExpense),
                luckDiaryEntries = decodeArray(data, BackupBundleKeys.KEY_LUCK_DIARY_ENTRIES, ::decodeLuckDiaryEntry),
                preferences = decodePreferences(data.requiredObject(BackupBundleKeys.KEY_PREFERENCES)),
                visionImage = root.optionalObject(BackupBundleKeys.KEY_VISION_IMAGE)?.let(::decodeVisionImage),
                goalActions = decodeOptionalArray(data, BackupBundleKeys.KEY_GOAL_ACTIONS, ::decodeGoalAction),
                notes = decodeOptionalArray(data, BackupBundleKeys.KEY_NOTES, ::decodeNote),
                noteLines = decodeOptionalArray(data, BackupBundleKeys.KEY_NOTE_LINES, ::decodeNoteLine),
                clients = decodeOptionalArray(data, BackupBundleKeys.KEY_CLIENTS, ::decodeClient),
                debtAdvances = decodeOptionalArray(data, BackupBundleKeys.KEY_DEBT_ADVANCES, ::decodeDebtAdvance),
            )

            val actualCounts = BackupRecordCounts.from(decoded)
            if (storedCounts != actualCounts) {
                throw BackupIntegrityException("Backup record counts do not match the manifest")
            }
            validateRecordCount(actualCounts)
            if (!BackupBundleKeys.SHA_256_PATTERN.matches(storedHash)) {
                throw BackupIntegrityException("Backup content hash is not a valid SHA-256 value")
            }

            manifestJson.remove(BackupBundleKeys.KEY_CONTENT_SHA256)
            val encodedContentHash = sha256(root.toString().toByteArray(Charsets.UTF_8))
            if (!hashesMatch(storedHash, encodedContentHash)) {
                throw BackupIntegrityException("Backup content hash validation failed")
            }

            val canonical = canonicalize(decoded)
            if (!hashesMatch(storedHash, canonical.manifest.contentSha256)) {
                throw BackupIntegrityException("Backup content is not in canonical form")
            }
            canonical
        } catch (error: BackupException) {
            throw error
        } catch (error: Exception) {
            throw BackupFormatException("Invalid backup bundle", error)
        }
    }

    fun canonicalize(bundle: BackupBundle): BackupBundle {
        validateVersion(bundle.manifest.formatVersion)
        val recordCounts = BackupRecordCounts.from(bundle)
        validateRecordCount(recordCounts)
        val sorted = bundle.copy(
            manifest = bundle.manifest.copy(
                recordCounts = recordCounts,
                contentSha256 = "",
            ),
            goals = bundle.goals.sortedBy { it.syncId },
            debtors = bundle.debtors.sortedBy { it.syncId },
            debtPayments = bundle.debtPayments.sortedBy { it.syncId },
            transfers = bundle.transfers.sortedBy { it.syncId },
            expenses = bundle.expenses.sortedBy { it.syncId },
            luckDiaryEntries = bundle.luckDiaryEntries.sortedBy { it.syncId },
            goalActions = bundle.goalActions.sortedBy { it.syncId },
            notes = bundle.notes.sortedBy { it.syncId },
            noteLines = bundle.noteLines.sortedBy { it.syncId },
            clients = bundle.clients.sortedBy { it.syncId },
            debtAdvances = bundle.debtAdvances.sortedBy { it.syncId },
        )
        validateBundle(sorted)
        val hash = sha256(
            encodeRoot(sorted, includeContentHash = false)
                .toString()
                .toByteArray(Charsets.UTF_8),
        )
        return sorted.copy(manifest = sorted.manifest.copy(contentSha256 = hash))
    }

    fun preview(encoded: ByteArray): BackupPreview {
        val bundle = decode(encoded)
        return BackupPreview(
            formatVersion = bundle.manifest.formatVersion,
            createdAtEpochMillis = bundle.manifest.createdAtEpochMillis,
            appVersionName = bundle.manifest.appVersionName,
            recordCounts = bundle.manifest.recordCounts,
            contentSha256 = bundle.manifest.contentSha256,
            hasVisionImage = bundle.visionImage != null,
        )
    }


    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance(SHA_256)
            .digest(bytes)
            .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }

    private fun hashesMatch(first: String, second: String): Boolean =
        MessageDigest.isEqual(
            first.toByteArray(Charsets.US_ASCII),
            second.toByteArray(Charsets.US_ASCII),
        )


    companion object {
        const val DEFAULT_MAX_BUNDLE_BYTES = 25 * 1024 * 1024
        const val DEFAULT_MAX_RECORD_COUNT = 10_000
        const val DEFAULT_MAX_VISION_IMAGE_BYTES = 10 * 1024 * 1024

        private const val SHA_256 = "SHA-256"
    }
}
