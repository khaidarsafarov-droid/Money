package com.example.money.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.example.money.domain.model.FinanceNote
import com.example.money.domain.model.NoteKind
import com.example.money.domain.model.NoteMark
import com.example.money.settings.AppearanceSettings
import com.example.money.ui.clients.ClientEditorForm
import com.example.money.ui.components.MoneyScreenScaffold
import com.example.money.ui.motion.ValidationShakeState
import com.example.money.ui.notes.NotesPage
import com.example.money.ui.settings.AppearanceSettingsContent
import com.example.money.ui.theme.MoneyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ru-rRU-xhdpi", application = android.app.Application::class)
class NestedScreenBackButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nestedScaffoldsExposeAWorkingBackButton() {
        var backs = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                MoneyScreenScaffold(
                    title = "Язык",
                    onBack = { backs += 1 },
                ) {
                    Text("content")
                }
            }
        }
        composeRule.onNodeWithContentDescription("Назад").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun clientEditorShowsBackButton() {
        var backs = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                ClientEditorForm(
                    isNew = true,
                    name = "Azamat",
                    phone = "",
                    email = "",
                    company = "",
                    note = "",
                    nameError = false,
                    shake = ValidationShakeState(),
                    onNameChange = {},
                    onPhoneChange = {},
                    onEmailChange = {},
                    onCompanyChange = {},
                    onNoteChange = {},
                    onPickContact = {},
                    onSave = {},
                    onBack = { backs += 1 },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Назад").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun appearanceSettingsShowsBackButton() {
        var backs = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                AppearanceSettingsContent(
                    settings = AppearanceSettings(),
                    writeError = false,
                    dynamicColorSupported = true,
                    onBack = { backs += 1 },
                    onThemeMode = {},
                    onDynamicColor = {},
                )
            }
        }
        composeRule.onNodeWithContentDescription("Назад").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun noteEditorShowsBackButton() {
        var backs = 0
        val note = FinanceNote(
            id = 3,
            title = "Список",
            body = "",
            kind = NoteKind.TEXT,
            mark = NoteMark.NONE,
            closed = false,
            createdAt = 1L,
            updatedAt = 1L,
        )
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                NotesPage(
                    notes = listOf(note),
                    lines = emptyList(),
                    openNoteId = 3L,
                    onOpenNote = {},
                    onCloseNote = { backs += 1 },
                    onUpdateNote = {},
                    onSetMark = { _, _ -> },
                    onSetClosed = { _, _ -> },
                    onDeleteNote = {},
                    onAddLine = { _, _, _, _ -> },
                    onUpdateLine = {},
                    onDeleteLine = { _, _ -> },
                )
            }
        }
        composeRule.onNodeWithContentDescription("К заметкам").performClick()
        assertEquals(1, backs)
    }
}
