package com.example.money.review

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Log
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.work.Configuration
import androidx.work.WorkManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.money.MoneyApplication
import com.example.money.data.local.AppDatabase
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.NoteKind
import com.example.money.domain.model.SavingsGoal
import com.example.money.domain.util.ParsedDebtLine
import com.example.money.settings.AppMode
import com.example.money.settings.CurrencyRegion
import com.example.money.settings.PersonalBranchSettings
import com.example.money.ui.budget.AddExpenseDialog
import com.example.money.ui.budget.AddTransferDialog
import com.example.money.ui.clients.ClientDetailScreen
import com.example.money.ui.clients.ClientEditorScreen
import com.example.money.ui.clients.ClientListScreen
import com.example.money.ui.components.QuickPaymentSheet
import com.example.money.ui.debtors.AdvisorChatMessage
import com.example.money.ui.debtors.AdvisorRole
import com.example.money.ui.debtors.ContactDebtHistorySheet
import com.example.money.ui.debtors.DebtAdvisorBottomSheet
import com.example.money.ui.debtors.DebtCelebrationDialog
import com.example.money.ui.debtors.DebtCheckInSheet
import com.example.money.ui.debtors.DebtHistorySheet
import com.example.money.ui.debtors.DebtMessageChannelSheet
import com.example.money.ui.debtors.DebtPaymentDialog
import com.example.money.ui.debtors.DebtPhotoReviewSheet
import com.example.money.ui.debtors.DebtorFormDialog
import com.example.money.ui.debtors.IncomeIdeasDialog
import com.example.money.ui.debtors.OverpaymentSheet
import com.example.money.ui.goal.GoalDetailScreen
import com.example.money.ui.goal.GoalFormDialog
import com.example.money.ui.goal.GoalProgressLogDialog
import com.example.money.ui.goal.GoalScreen
import com.example.money.ui.goal.PsychotypeTestDialog
import com.example.money.ui.home.AddActionSheet
import com.example.money.ui.home.DebtAddMenuSheet
import com.example.money.ui.home.HomeLaunchConfig
import com.example.money.ui.home.WelcomePreferences
import com.example.money.ui.home.HomeScreen
import com.example.money.ui.home.HomeTab
import com.example.money.ui.notes.NoteFormDialog
import com.example.money.ui.onboarding.OnboardingScreen
import com.example.money.ui.settings.AppLanguageScreen
import com.example.money.ui.settings.AutopilotSettingsScreen
import com.example.money.ui.settings.BackupPasswordDialog
import com.example.money.ui.settings.BackupSettingsScreen
import com.example.money.ui.settings.CalendarSettingsScreen
import com.example.money.ui.settings.CurrencyPickerDialog
import com.example.money.ui.settings.DebtNotificationSettingsScreen
import com.example.money.ui.settings.PrivacySettingsScreen
import com.example.money.ui.settings.SyncPairingScreen
import com.example.money.ui.settings.VoiceSettingsScreen
import com.example.money.ui.theme.MoneyTheme
import com.example.money.ui.trash.TrashScreen
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [34],
    application = MoneyApplication::class,
    qualifiers = "ru-rRU-w411dp-h891dp-normal-long-notround-any-xxhdpi",
)
class ReviewScreenshots {

    @get:Rule
    val composeRule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val now = 1_767_000_000_000L
    private val day = 86_400_000L

    @Before
    fun resetDatabase() {
        System.setProperty("money.review.capture", "true")
        AppDatabase.clearRobolectricInstance()
        val context = RuntimeEnvironment.getApplication()
        try {
            WorkManager.initialize(
                context,
                Configuration.Builder().setMinimumLoggingLevel(Log.ERROR).build(),
            )
        } catch (_: IllegalStateException) {
            // Already initialized by an earlier test in this process.
        }
    }

    @Test fun onboarding() = shot("01-onboarding") { OnboardingScreen(onComplete = {}) }

    @Test fun home() = shot("02-home") { HomeScreen(launchConfig = HomeLaunchConfig(initialTab = HomeTab.Home)) }

    @Test fun debts() = shot("03-debts") { HomeScreen(launchConfig = HomeLaunchConfig(initialTab = HomeTab.Debts)) }

    @Test fun goalsTab() = shot("04-goals") { HomeScreen(launchConfig = HomeLaunchConfig(initialTab = HomeTab.Goals)) }

    @Test fun notes() = shot("05-notes") { HomeScreen(launchConfig = HomeLaunchConfig(initialTab = HomeTab.Notes)) }

    @Test fun more() = shot("06-more") { HomeScreen(launchConfig = HomeLaunchConfig(initialTab = HomeTab.More)) }

    @Test fun goalHub() = shot("07-goal-hub") { GoalScreen(onBack = {}, onOpenDebts = {}) }

    @Test fun goalDetail() = shot("08-goal-detail") {
        GoalDetailScreen(goalId = seeded.goalId, onBack = {})
    }

    @Test fun trash() = shot("09-trash") { TrashScreen(onBack = {}) }

    @Test fun clients() = shot("10-clients", professional = true) {
        ClientListScreen(onBack = {}, onOpenClient = {}, onCreateClient = {})
    }

    @Test fun clientEditor() = shot("11-client-editor", professional = true) {
        ClientEditorScreen(clientId = null, onBack = {})
    }

    @Test fun clientDetail() = shot("12-client-detail", professional = true) {
        ClientDetailScreen(clientId = seeded.clientId, onBack = {}, onEdit = {})
    }

    @Test fun backup() = shot("13-backup") { BackupSettingsScreen(onBack = {}) }

    @Test fun sync() = shot("14-sync") { SyncPairingScreen(onBack = {}) }

    @Test fun privacy() = shot("15-privacy") { PrivacySettingsScreen(onBack = {}) }

    @Test fun voice() = shot("16-voice") { VoiceSettingsScreen(onBack = {}) }

    @Test fun language() = shot("17-language") { AppLanguageScreen(onBack = {}) }

    @Test fun autopilot() = shot("18-autopilot") { AutopilotSettingsScreen(onBack = {}, onOpenGoalHub = {}) }

    @Test fun calendar() = shot("19-calendar") { CalendarSettingsScreen(onBack = {}, onRequestPermission = {}) }

    @Test fun notifications() = shot("20-notifications") { DebtNotificationSettingsScreen(onBack = {}) }

    @Test fun debtForm() = shot("21-debt-form") {
        DebtorFormDialog(
            debtType = DebtType.CREDITOR,
            availableBalance = 0L,
            onDismiss = {},
            onConfirm = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
        )
    }

    @Test fun payment() = shot("22-payment", manualFrame = true) {
        DebtPaymentDialog(debtor = sampleDebt(), availableBalance = 0L, onDismiss = {}, onConfirm = { _, _ -> })
    }

    @Test fun overpayment() = shot("23-overpayment") {
        OverpaymentSheet(
            extraLabel = "€20.00",
            remainingLabel = "€45.00",
            onSettle = {},
            onCounterDebt = {},
            onDismiss = {},
        )
    }

    @Test fun goalForm() = shot("24-goal-form") {
        GoalFormDialog(onDismiss = {}, onConfirm = { _, _, _, _, _ -> })
    }

    @Test fun goalLog() = shot("25-goal-log", manualFrame = true) {
        GoalProgressLogDialog(goal = sampleGoal(), hideAmounts = false, onDismiss = {}, onSave = { _, _, _ -> })
    }

    @Test fun currencyPicker() = shot("26-currency", manualFrame = true) {
        CurrencyPickerDialog(selected = CurrencyRegion.fromCode("USD"), onDismiss = {}, onSelect = {})
    }

    @Test fun transfer() = shot("27-transfer", manualFrame = true) {
        AddTransferDialog(goalRemainingCents = 50_000L, onDismiss = {}, onConfirm = { _, _ -> })
    }

    @Test fun expense() = shot("28-expense", manualFrame = true) {
        AddExpenseDialog(onDismiss = {}, onConfirm = { _, _, _, _ -> })
    }

    @Test fun quickPayment() = shot("29-quick-payment") {
        QuickPaymentSheet(remainingCents = 12_000L, currencyRegion = CurrencyRegion.fromCode("USD"), onDismiss = {}, onSave = {})
    }

    @Test fun debtHistory() = shot("30-debt-history") {
        DebtHistorySheet(
            debtor = sampleDebt(),
            hideAmounts = false,
            onDismiss = {},
            onAddAdvance = { _, _, _ -> },
            onAddPayment = { _, _ -> },
        )
    }

    @Test fun contactHistory() = shot("31-contact-history") {
        ContactDebtHistorySheet(
            lookupKey = "anya",
            displayName = "Аня",
            allDebtors = listOf(sampleDebt().copy(contactLookupKey = "anya")),
            hideAmounts = false,
            onDismiss = {},
            onOpenDebt = {},
        )
    }

    @Test fun remind() = shot("32-remind") {
        DebtMessageChannelSheet(
            debtor = sampleDebt().copy(phone = "+12025550147"),
            settings = PersonalBranchSettings(),
            onDismiss = {},
        )
    }

    @Test fun advisor() = shot("33-advisor") {
        DebtAdvisorBottomSheet(
            debts = listOf(sampleDebt(), sampleEuro()),
            messages = listOf(AdvisorChatMessage(AdvisorRole.ADVISOR, "Сначала закройте меньший долг.")),
            onPromptSelected = {},
            onFreeText = {},
            onDismiss = {},
        )
    }

    @Test fun checkIn() = shot("34-check-in") {
        DebtCheckInSheet(debtors = listOf(sampleEuro()), hideAmounts = false, onDismiss = {})
    }

    @Test fun celebration() = shot("35-celebration") {
        DebtCelebrationDialog(debtor = sampleDebt().copy(status = com.example.money.domain.model.DebtStatus.SETTLED, currentAmountCents = 12_000), onDismiss = {})
    }

    @Test fun incomeIdeas() = shot("36-income-ideas") {
        IncomeIdeasDialog(debtors = listOf(sampleEuro()), hideAmounts = false, onDismiss = {})
    }

    @Test fun addSheet() = shot("37-add-sheet") {
        AddActionSheet(
            highlighted = com.example.money.ui.home.AddAction.Debt,
            onDismiss = {},
            onExpense = {},
            onDeposit = {},
            onDebt = {},
            onGoalContribution = {},
            onNewGoal = {},
        )
    }

    @Test fun debtAddMenu() = shot("38-debt-add-menu") {
        DebtAddMenuSheet(onDismiss = {}, onManual = {}, onCamera = {}, onGallery = {})
    }

    @Test fun photoReview() = shot("39-photo-review") {
        DebtPhotoReviewSheet(
            lines = listOf(
                ParsedDebtLine("Марк", 8_000L, now + day, "", false, false, false),
                ParsedDebtLine("Лена", 4_500L, now + 3 * day, "+99890", false, false, true),
            ),
            onDismiss = {},
            onSave = {},
        )
    }

    @Test fun psychotype() = shot("40-psychotype") {
        PsychotypeTestDialog(onDismiss = {}, onComplete = {})
    }

    @Test fun noteForm() = shot("42-note-form") {
        NoteFormDialog(onDismiss = {}, onConfirm = { _, _ -> })
    }

    @Test fun backupPassword() = shot("41-backup-password", manualFrame = true) {
        BackupPasswordDialog(title = "Пароль бэкапа", requireConfirmation = true, onDismiss = {}, onConfirm = {})
    }

    @After
    fun clearCaptureFlag() {
        System.clearProperty("money.review.capture")
    }

    private lateinit var seeded: Seed

    private fun shot(
        name: String,
        professional: Boolean = false,
        manualFrame: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        seeded = seed(professional)
        val artifacts = File("/opt/cursor/artifacts/review/$name.png")
        artifacts.parentFile?.mkdirs()
        val options = RoborazziOptions(taskType = RoborazziTaskType.Record)
        if (manualFrame) {
            // These AlertDialogs recompose forever under Robolectric, so the
            // Compose test rule never goes idle. Draw one pumped frame instead.
            composeRule.activity.setContent {
                MoneyTheme(darkTheme = false) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        content()
                    }
                }
            }
            ShadowLooper.shadowMainLooper().idleFor(600, TimeUnit.MILLISECONDS)
            phoneBitmap().captureRoboImage(artifacts, options)
        } else {
            composeRule.setContent {
                MoneyTheme(darkTheme = false) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        content()
                    }
                }
            }
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(800)
            composeRule.waitForIdle()
            captureScreenRoboImage(artifacts, options)
        }
        val repo = File("../review/$name.png")
        repo.parentFile?.mkdirs()
        artifacts.copyTo(repo, overwrite = true)
    }

    private fun phoneBitmap(): Bitmap {
        val decor = composeRule.activity.window.decorView
        val width = decor.width.coerceAtLeast(1)
        val height = decor.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        decor.draw(canvas)
        ShadowDialog.getShownDialogs().forEach { dialog ->
            val view = dialog.window?.decorView ?: return@forEach
            if (!dialog.isShowing || view.width <= 0 || view.height <= 0) return@forEach
            val location = IntArray(2)
            view.getLocationOnScreen(location)
            canvas.save()
            canvas.translate(location[0].toFloat(), location[1].toFloat())
            view.draw(canvas)
            canvas.restore()
        }
        return bitmap
    }

    private fun seed(professional: Boolean): Seed = runBlocking {
        val app = RuntimeEnvironment.getApplication() as MoneyApplication
        WelcomePreferences.setWelcomeSeen(app, true)
        app.preferencesStore.updateUserProfile { it.copy(onboardingCompleted = true, displayName = "Алина") }
        app.preferencesStore.setAppMode(if (professional) AppMode.PROFESSIONAL else AppMode.PERSONAL)
        val usd = app.debtorRepository.addDebtor(
            Debtor(name = "Аня", targetAmountCents = 12_000, currency = "USD", debtType = DebtType.CREDITOR, dateGiven = now - 12 * day, dateDue = now + 6 * day, phone = "+12025550147"),
        )
        app.debtorRepository.addDebtor(
            Debtor(name = "Марк", targetAmountCents = 4_500, currentAmountCents = 1_000, currency = "EUR", debtType = DebtType.DEBTOR, dateGiven = now - 20 * day, dateDue = now + 2 * day),
        )
        val trashId = app.debtorRepository.addDebtor(
            Debtor(name = "Старый долг", targetAmountCents = 3_000, currency = "USD", debtType = DebtType.CREDITOR, dateGiven = now - 40 * day, dateDue = now - day),
        )
        app.database.debtorDao().softDelete(trashId, now - day)
        val goalId = app.goalRepository.addGoal("Отпуск", 200_000, now + 60 * day, GoalKind.MONEY, "EUR")
        app.noteRepository.addNote("Покупки", NoteKind.TEXT)
        val clientId = app.clientRepository.save(
            com.example.money.domain.model.Client(name = "Студия Норд", company = "Nord", phone = "+998901112233", note = "Макет"),
        )
        Seed(usd, goalId, clientId)
    }

    private fun sampleDebt() = Debtor(
        id = 1,
        name = "Аня",
        targetAmountCents = 12_000,
        currency = "USD",
        debtType = DebtType.CREDITOR,
        dateGiven = now - 12 * day,
        dateDue = now + 6 * day,
        phone = "+12025550147",
    )

    private fun sampleEuro() = Debtor(
        id = 2,
        name = "Марк",
        targetAmountCents = 4_500,
        currentAmountCents = 1_000,
        currency = "EUR",
        debtType = DebtType.DEBTOR,
        dateGiven = now - 20 * day,
        dateDue = now + 2 * day,
    )

    private fun sampleGoal() = SavingsGoal(
        id = 1,
        name = "Отпуск",
        targetAmountCents = 200_000,
        currentAmountCents = 50_000,
        currency = "EUR",
        updatedAt = now,
        deadlineMillis = now + 60 * day,
    )

    private data class Seed(val debtId: Long, val goalId: Long, val clientId: Long)
}
