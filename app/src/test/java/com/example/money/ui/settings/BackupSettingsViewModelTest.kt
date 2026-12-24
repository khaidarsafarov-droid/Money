package com.example.money.ui.settings

import android.net.Uri
import com.example.money.data.backup.BackupDeviceState
import com.example.money.data.backup.BackupDocumentGateway
import com.example.money.data.backup.BackupStateStore
import com.example.money.data.backup.LocalDataResetResult
import com.example.money.data.backup.LocalDataResetWarning
import com.example.money.data.backup.LocalDataResetter
import com.example.money.data.backup.readable.ReadableBackupCodec
import com.example.money.data.backup.readable.ReadableBackupFormat
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupPreview
import com.example.money.domain.backup.BackupRecordCounts
import com.example.money.domain.backup.ImportResult
import com.example.money.domain.repository.BackupRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [33])
class BackupSettingsViewModelTest {

    private lateinit var scope: CoroutineScope
    private lateinit var cacheDir: File

    @Before
    fun setUp() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        cacheDir = RuntimeEnvironment.getApplication().cacheDir
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun startsIdleWithoutRestorePreview() {
        val viewModel = viewModel()

        assertEquals(BackupSettingsOperation.IDLE, viewModel.state.value.operation)
        assertNull(viewModel.state.value.error)
        assertNull(viewModel.state.value.message)
        assertNull(viewModel.state.value.restorePreview)
        assertNull(viewModel.state.value.lastExport)
    }

    @Test
    fun localTxtExportWritesReadableFileAndRecordsSuccess() {
        val gateway = FakeDocumentGateway()
        val store = FakeStateStore()
        val viewModel = viewModel(gateway = gateway, store = store)
        val uri = Uri.parse("content://backup/finansovyy-kontrol.txt")

        viewModel.exportToLocalDocument(uri, ReadableBackupFormat.TXT)

        assertEquals(BackupSettingsMessage.LOCAL_EXPORT_COMPLETE, viewModel.state.value.message)
        assertEquals(BackupSettingsOperation.IDLE, viewModel.state.value.operation)
        assertNotNull(gateway.written)
        val text = gateway.written!!.toString(Charsets.UTF_8)
        assertTrue(text.contains("Резервная копия"))
        assertTrue(text.contains("Анна Иванова"))
        assertEquals("finansovyy-kontrol.txt", store.state.value.lastSuccessFileName)
        assertEquals(ReadableBackupFormat.TXT, viewModel.state.value.lastExport?.format)
    }

    @Test
    fun previewAndRestoreReplaceLocalDataFromTxt() {
        val codec = ReadableBackupCodec(RuntimeEnvironment.getApplication())
        val bundle = sampleBundle()
        val gateway = FakeDocumentGateway(codec.encode(bundle, ReadableBackupFormat.TXT))
        val repository = FakeRepository(bundle)
        val viewModel = viewModel(repository = repository, gateway = gateway)
        val uri = Uri.parse("content://backup/restore.txt")

        viewModel.previewLocalDocument(uri)
        assertEquals("restore.txt", viewModel.state.value.restorePreview?.fileName)
        assertEquals(1, viewModel.state.value.restorePreview?.preview?.recordCounts?.debtors)

        viewModel.confirmRestore()
        assertEquals(BackupSettingsMessage.RESTORE_COMPLETE, viewModel.state.value.message)
        assertEquals(1, repository.imported?.debtors?.size)
        assertNull(viewModel.state.value.restorePreview)
    }

    @Test
    fun invalidFileShowsReadableError() {
        val gateway = FakeDocumentGateway("not a backup".toByteArray())
        val viewModel = viewModel(gateway = gateway)

        viewModel.previewLocalDocument(Uri.parse("content://backup/broken.txt"))

        assertEquals(BackupSettingsError.INVALID_FILE, viewModel.state.value.error)
        assertEquals(BackupSettingsOperation.IDLE, viewModel.state.value.operation)
    }

    @Test
    fun deleteAllLocalDataRequiresExactConfirmation() {
        val viewModel = viewModel()

        viewModel.deleteAllLocalData("delete")
        assertEquals(BackupSettingsError.DELETE_CONFIRMATION, viewModel.state.value.error)

        viewModel.consumeFeedback()
        viewModel.deleteAllLocalData("DELETE")
        assertEquals(BackupSettingsMessage.LOCAL_DATA_DELETED, viewModel.state.value.message)
        assertTrue(viewModel.state.value.localResetCompleted)
    }

    @Test
    fun deleteAllLocalDataSurfacesCleanupWarnings() {
        val viewModel = viewModel(
            resetter = LocalDataResetter {
                LocalDataResetResult(
                    warnings = listOf(LocalDataResetWarning("calendar", "permission revoked")),
                )
            },
        )

        viewModel.deleteAllLocalData("DELETE")
        assertEquals(
            BackupSettingsMessage.LOCAL_DATA_DELETED_WITH_WARNINGS,
            viewModel.state.value.message,
        )
    }

    private fun viewModel(
        repository: FakeRepository = FakeRepository(sampleBundle()),
        gateway: FakeDocumentGateway = FakeDocumentGateway(),
        store: FakeStateStore = FakeStateStore(),
        resetter: LocalDataResetter = LocalDataResetter { LocalDataResetResult() },
    ) = BackupSettingsViewModel(
        repository = repository,
        documentGateway = gateway,
        readableBackupCodec = ReadableBackupCodec(RuntimeEnvironment.getApplication()),
        stateStore = store,
        localDataResetter = resetter,
        cacheDir = cacheDir,
        currentTimeMillis = { 1_753_478_400_000L },
        operationScope = scope,
    )

    private class FakeRepository(
        private val bundle: BackupBundle,
    ) : BackupRepository {
        var imported: BackupBundle? = null

        override suspend fun exportBundle(): BackupBundle = bundle

        override fun previewBundle(bundle: BackupBundle): BackupPreview =
            BackupPreview(
                formatVersion = 1,
                createdAtEpochMillis = bundle.manifest.createdAtEpochMillis,
                appVersionName = bundle.manifest.appVersionName,
                recordCounts = BackupRecordCounts.from(bundle),
                contentSha256 = "a".repeat(64),
                hasVisionImage = false,
            )

        override suspend fun importBundle(bundle: BackupBundle): ImportResult {
            imported = bundle
            return ImportResult()
        }
    }

    private class FakeDocumentGateway(
        initial: ByteArray? = null,
    ) : BackupDocumentGateway {
        var written: ByteArray? = initial

        override suspend fun read(uri: Uri): ByteArray = written ?: ByteArray(0)

        override suspend fun write(uri: Uri, content: ByteArray) {
            written = content
        }
    }

    private class FakeStateStore : BackupStateStore {
        val state = MutableStateFlow(BackupDeviceState())
        override val settings: Flow<BackupDeviceState> = state

        override suspend fun update(transform: (BackupDeviceState) -> BackupDeviceState) {
            state.value = transform(state.value)
        }
    }
}

internal fun sampleBundle(): BackupBundle {
    val codecTestBundle = com.example.money.data.backup.BackupBundleCodec().canonicalize(
        BackupBundle(
            manifest = com.example.money.domain.backup.BackupManifest(
                formatVersion = BackupBundle.CURRENT_FORMAT_VERSION,
                createdAtEpochMillis = 1_753_478_400_000L,
                appVersionName = "1.2.0",
                recordCounts = BackupRecordCounts.EMPTY,
                contentSha256 = "",
            ),
            goals = listOf(
                com.example.money.domain.backup.BackupGoal(
                    syncId = "goal-1",
                    name = "Отпуск",
                    targetAmountCents = 500_000L,
                    currentAmountCents = 125_000L,
                    currency = "USD",
                    updatedAtEpochMillis = 1_753_478_401_000L,
                    deadlineEpochMillis = 1_767_225_600_000L,
                ),
            ),
            debtors = listOf(
                com.example.money.domain.backup.BackupDebtor(
                    syncId = "debt-1",
                    name = "Анна Иванова",
                    targetAmountCents = 80_000L,
                    currentAmountCents = 20_000L,
                    currency = "USD",
                    status = "ACTIVE",
                    debtType = "CREDITOR",
                    affectsBalance = true,
                    note = "заняла на билеты",
                    dateGivenEpochMillis = 1_750_000_000_000L,
                    dateDueEpochMillis = 1_760_000_000_000L,
                    loanCategory = "PERSONAL",
                    interestRateBps = 0,
                    phone = "+998901112233",
                    email = "anna@example.com",
                ),
            ),
            debtPayments = listOf(
                com.example.money.domain.backup.BackupDebtPayment(
                    syncId = "payment-1",
                    debtorSyncId = "debt-1",
                    amountCents = 20_000L,
                    currency = "USD",
                    paidAtEpochMillis = 1_755_000_000_000L,
                    affectsBalance = true,
                ),
            ),
            transfers = emptyList(),
            expenses = emptyList(),
            luckDiaryEntries = emptyList(),
            preferences = samplePreferences(),
            visionImage = null,
        ),
    )
    return codecTestBundle
}

private fun samplePreferences() = com.example.money.domain.backup.BackupPreferences(
    appLanguage = "RU",
    currencyRegion = "US",
    welcomeSeen = true,
    voice = com.example.money.domain.backup.BackupVoicePreferences(
        enabled = false,
        reportHour = 9,
        reportMinute = 0,
        language = "RU",
        gender = "FEMALE",
        forceInSilentMode = false,
    ),
    privacy = com.example.money.domain.backup.BackupPrivacyPreferences(
        hideAmounts = false,
        hideOnWidget = false,
    ),
    gamification = com.example.money.domain.backup.BackupGamificationPreferences(
        streakCount = 0,
        lastPaymentIsoDate = null,
        unlockedBadges = emptySet(),
        lastWinMessage = null,
    ),
    autopilot = com.example.money.domain.backup.BackupAutopilotPreferences(
        enabled = false,
        dailyAmountCents = 0L,
        strategy = "SNOWBALL",
        reminderHour = 9,
        reminderMinute = 0,
        roundPaymentsToTen = false,
    ),
    weeklyCheckIn = com.example.money.domain.backup.BackupWeeklyCheckInPreferences(
        enabled = false,
        hour = 10,
    ),
    advisorHistoryJson = "[]",
    goalPsychology = com.example.money.domain.backup.BackupGoalPsychologyPreferences(
        psychotype = null,
        psychotypeAnswersJson = "[]",
        psychotypeTestCompleted = false,
        selectedFearIds = emptySet(),
        wordPowerEnabled = false,
        personalMotivation = "",
        paydayDayOfMonth = 1,
        payoffStrategy = "SNOWBALL",
        weeklyChecklistJson = "{}",
        activeChallengesJson = "[]",
        goalBadges = emptySet(),
    ),
    user = com.example.money.domain.backup.BackupUserPreferences(
        displayName = "Анна",
        gender = "FEMALE",
        age = 30,
        customFear = "",
        goalText = "",
        emotion = null,
        priority = "SECURITY",
        onboardingCompleted = true,
    ),
    calendar = com.example.money.domain.backup.BackupCalendarPreferences(
        autoSyncEnabled = false,
        remindOneDayBefore = true,
        remindThreeDaysBefore = false,
        remindOnDueDay = true,
        useDebtsCalendar = true,
    ),
    personalDebt = com.example.money.domain.backup.BackupPersonalDebtPreferences(
        debtNotificationsEnabled = true,
        debtAdvanceRemind1Day = true,
        debtAdvanceRemind3Days = false,
        debtAutoMessageEnabled = false,
        debtAutoMessageSms = false,
        debtAutoMessageWhatsapp = false,
        debtAutoMessageTelegram = false,
        debtAutoMessageEmail = false,
        debtDirectSmsEnabled = false,
    ),
)
