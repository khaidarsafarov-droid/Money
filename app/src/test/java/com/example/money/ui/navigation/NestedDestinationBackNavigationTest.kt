package com.example.money.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.money.ui.components.MoneyScreenScaffold
import com.example.money.ui.home.HomeLaunchConfig
import com.example.money.ui.home.HomeTab
import com.example.money.ui.home.shouldApplyHomeLaunchConfig
import com.example.money.ui.motion.moneyPredictiveBack
import com.example.money.ui.theme.MoneyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ru-rRU-w411dp-h891dp-xhdpi", application = android.app.Application::class)
class NestedDestinationBackNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun inAppBackFromBackupReturnsToMoreRatherThanHome() {
        setNavContent()
        openMore()
        composeRule.onNodeWithText("Открыть резервные копии").performClick()
        composeRule.onNodeWithText("Резервные копии").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Страница Ещё").assertIsDisplayed()
        composeRule.onAllNodesWithText("Страница Главная").assertCountEquals(0)
    }

    @Test
    fun systemBackFromGoalDetailReturnsToGoalsRatherThanHome() {
        setNavContent()
        composeRule.onNodeWithText("Цели").performClick()
        composeRule.onNodeWithText("Страница Цели").assertIsDisplayed()
        composeRule.onNodeWithText("Открыть цель").performClick()
        composeRule.onNodeWithText("Карточка цели").assertIsDisplayed()
        pressSystemBack()
        composeRule.onNodeWithText("Страница Цели").assertIsDisplayed()
        composeRule.onAllNodesWithText("Страница Главная").assertCountEquals(0)
    }

    @Test
    fun multiStepInAppBackUnwindsLanguageThenAppearanceThenMore() {
        setNavContent()
        openMore()
        composeRule.onNodeWithText("Открыть внешний вид").performClick()
        composeRule.onNodeWithText("Внешний вид").assertIsDisplayed()
        composeRule.onNodeWithText("Открыть язык").performClick()
        composeRule.onNodeWithText("Язык приложения").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Внешний вид").assertIsDisplayed()
        composeRule.onAllNodesWithText("Страница Главная").assertCountEquals(0)

        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Страница Ещё").assertIsDisplayed()
        composeRule.onAllNodesWithText("Страница Главная").assertCountEquals(0)
    }

    @Test
    fun multiStepSystemBackUnwindsLanguageThenAppearanceThenMore() {
        setNavContent()
        openMore()
        composeRule.onNodeWithText("Открыть внешний вид").performClick()
        composeRule.onNodeWithText("Открыть язык").performClick()
        composeRule.onNodeWithText("Язык приложения").assertIsDisplayed()

        pressSystemBack()
        composeRule.onNodeWithText("Внешний вид").assertIsDisplayed()
        composeRule.onAllNodesWithText("Страница Главная").assertCountEquals(0)

        pressSystemBack()
        composeRule.onNodeWithText("Страница Ещё").assertIsDisplayed()
        composeRule.onAllNodesWithText("Страница Главная").assertCountEquals(0)
    }

    @Test
    fun remountingHomeKeepsThePreviousTabWhenStateIsSaved() {
        var visible by mutableStateOf(true)
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                val holder = rememberSaveableStateHolder()
                if (visible) {
                    holder.SaveableStateProvider("home") {
                        SavedHomeTab()
                    }
                } else {
                    Text("Вложенный экран")
                }
            }
        }
        composeRule.onNodeWithText("Ещё").performClick()
        composeRule.onNodeWithText("Страница Ещё").assertIsDisplayed()
        composeRule.runOnIdle { visible = false }
        composeRule.waitForIdle()
        composeRule.runOnIdle { visible = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Страница Ещё").assertIsDisplayed()
        composeRule.onAllNodesWithText("Страница Главная").assertCountEquals(0)
    }

    private fun setNavContent() {
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                NestedBackTestNavHost()
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Страница Главная").assertIsDisplayed()
    }

    private fun openMore() {
        composeRule.onNodeWithText("Ещё").performClick()
        composeRule.onNodeWithText("Страница Ещё").assertIsDisplayed()
    }

    private fun pressSystemBack() {
        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()
    }
}

@Composable
private fun NestedBackTestNavHost() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = AppRoutes.HOME,
    ) {
        composable(AppRoutes.HOME) {
            SavedHomeTab(
                onOpenBackup = { navController.navigate(AppRoutes.BACKUP_SETTINGS) },
                onOpenAppearance = { navController.navigate(AppRoutes.APPEARANCE_SETTINGS) },
                onOpenGoal = { navController.navigate(AppRoutes.goalDetail(7)) },
            )
        }
        composable(AppRoutes.BACKUP_SETTINGS) {
            NestedScaffold("Резервные копии", onBack = { navController.popBackStack() })
        }
        composable(AppRoutes.APPEARANCE_SETTINGS) {
            NestedScaffold("Внешний вид", onBack = { navController.popBackStack() }) {
                TextButton(onClick = { navController.navigate(AppRoutes.APP_LANGUAGE) }) {
                    Text("Открыть язык")
                }
            }
        }
        composable(AppRoutes.APP_LANGUAGE) {
            NestedScaffold("Язык приложения", onBack = { navController.popBackStack() })
        }
        composable(AppRoutes.GOAL_DETAIL) {
            NestedScaffold("Карточка цели", onBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun NestedScaffold(
    title: String,
    onBack: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    Box(Modifier.fillMaxSize().moneyPredictiveBack(onBack = onBack)) {
        MoneyScreenScaffold(title = title, onBack = onBack) { padding ->
            Column(Modifier.padding(padding)) {
                extra()
            }
        }
    }
}

@Composable
private fun SavedHomeTab(
    onOpenBackup: () -> Unit = {},
    onOpenAppearance: () -> Unit = {},
    onOpenGoal: () -> Unit = {},
) {
    val launchConfig = HomeLaunchConfig()
    var selectedTab by rememberSaveable { mutableIntStateOf(HomeTab.Home.ordinal) }
    var lastAppliedLaunchSignature by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(launchConfig) {
        if (!shouldApplyHomeLaunchConfig(launchConfig, lastAppliedLaunchSignature)) {
            return@LaunchedEffect
        }
        selectedTab = launchConfig.initialTab.ordinal
        lastAppliedLaunchSignature = launchConfig.launchSignature()
    }
    HomeTabSurface(
        selectedTab = selectedTab,
        onSelectTab = { selectedTab = it },
        onOpenBackup = onOpenBackup,
        onOpenAppearance = onOpenAppearance,
        onOpenGoal = onOpenGoal,
    )
}

@Composable
private fun HomeTabSurface(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onOpenBackup: () -> Unit = {},
    onOpenAppearance: () -> Unit = {},
    onOpenGoal: () -> Unit = {},
) {
    val page = HomeTab.entries.getOrElse(selectedTab) { HomeTab.Home }
    Column(Modifier.fillMaxSize()) {
        Text(
            when (page) {
                HomeTab.More -> "Страница Ещё"
                HomeTab.Goals -> "Страница Цели"
                else -> "Страница Главная"
            },
        )
        TextButton(onClick = { onSelectTab(HomeTab.More.ordinal) }) { Text("Ещё") }
        TextButton(onClick = { onSelectTab(HomeTab.Goals.ordinal) }) { Text("Цели") }
        TextButton(onClick = onOpenBackup) { Text("Открыть резервные копии") }
        TextButton(onClick = onOpenAppearance) { Text("Открыть внешний вид") }
        TextButton(onClick = onOpenGoal) { Text("Открыть цель") }
    }
}
