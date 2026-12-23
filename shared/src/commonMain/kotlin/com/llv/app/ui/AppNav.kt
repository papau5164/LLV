package com.llv.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.llv.app.data.Lang
import com.llv.app.platform.Platform
import com.llv.app.ui.screens.ChatScreen
import com.llv.app.ui.screens.ChatSetupScreen
import com.llv.app.ui.screens.EditScreen
import com.llv.app.ui.screens.HomeScreen
import com.llv.app.ui.screens.ListScreen
import com.llv.app.ui.screens.LlmModelsScreen
import com.llv.app.ui.screens.LlmProviderScreen
import com.llv.app.ui.screens.LlmSettingsScreen
import com.llv.app.ui.screens.PhonicsQuizScreen
import com.llv.app.ui.screens.PhonicsScreen
import com.llv.app.ui.screens.PhonicsSetupScreen
import com.llv.app.ui.screens.StudyScreen
import com.llv.app.ui.screens.StudySetupScreen
import com.llv.app.ui.screens.TagManageScreen
import com.llv.app.ui.theme.LLVTheme
import kotlinx.serialization.Serializable

/** 頁面路由（型別安全；Android / iOS 共用）。語言以 enum 名稱傳遞。 */
object Routes {
    @Serializable data object Home
    @Serializable data class Setup(val prompt: String, val target: String)
    @Serializable data object Study
    @Serializable data object WordList
    @Serializable data class Edit(val id: Long)
    @Serializable data object Tags
    @Serializable data object Phonics
    @Serializable data object PhonicsSetup
    @Serializable data object PhonicsQuiz
    @Serializable data object ChatSetup
    @Serializable data class Chat(val id: Long)
    @Serializable data object Llm

    /** id＝-1 表示新增。 */
    @Serializable data class LlmProvider(val id: Long)
    @Serializable data class LlmModels(val providerId: Long)

    fun setup(prompt: Lang, target: Lang) = Setup(prompt.name, target.name)
}

/** App 進入點（Android 的 MainActivity、iOS 的 MainViewController 都呼叫這裡）。 */
@Composable
fun LLVRoot(platform: Platform) {
    LLVTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            LLVApp(platform)
        }
    }
}

@Composable
fun LLVApp(platform: Platform) {
    // ViewModel：旋轉螢幕/深色模式切換時保留狀態
    val appState: AppState = viewModel { AppState(platform, createSavedStateHandleOrEmpty()) }
    if (!appState.ready) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.Home) {
        composable<Routes.Home> {
            HomeScreen(
                state = appState,
                onStudy = { prompt, target ->
                    navController.navigate(Routes.setup(prompt, target)) { launchSingleTop = true }
                },
                onList = { navController.navigate(Routes.WordList) },
                onPhonics = { navController.navigate(Routes.Phonics) { launchSingleTop = true } },
                onChat = { navController.navigate(Routes.ChatSetup) { launchSingleTop = true } },
                onLlm = { navController.navigate(Routes.Llm) { launchSingleTop = true } }
            )
        }
        composable<Routes.Setup> { backStack ->
            val route = backStack.toRoute<Routes.Setup>()
            val prompt = runCatching { Lang.valueOf(route.prompt) }.getOrDefault(Lang.EN)
            val target = runCatching { Lang.valueOf(route.target) }.getOrDefault(Lang.JA)
            StudySetupScreen(
                state = appState,
                promptLang = prompt,
                targetLang = target,
                onBack = { navController.popBackStack() },
                onStudy = {
                    appState.startQuiz(prompt, target)
                    navController.navigate(Routes.Study) { launchSingleTop = true }
                }
            )
        }
        composable<Routes.Study> {
            StudyScreen(
                state = appState,
                onBack = { navController.popBackStack() },
                onReselect = { navController.popBackStack() }
            )
        }
        composable<Routes.WordList> {
            ListScreen(
                state = appState,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(Routes.Edit(-1L)) },
                onEdit = { id -> navController.navigate(Routes.Edit(id)) },
                onManageTags = { navController.navigate(Routes.Tags) }
            )
        }
        composable<Routes.Edit> { backStack ->
            EditScreen(
                state = appState,
                wordId = backStack.toRoute<Routes.Edit>().id,
                onBack = { navController.popBackStack() }
            )
        }
        composable<Routes.Phonics> {
            PhonicsScreen(
                state = appState,
                onBack = { navController.popBackStack() },
                onPractice = { navController.navigate(Routes.PhonicsSetup) { launchSingleTop = true } }
            )
        }
        composable<Routes.PhonicsSetup> {
            PhonicsSetupScreen(
                state = appState,
                onBack = { navController.popBackStack() },
                onStart = { navController.navigate(Routes.PhonicsQuiz) { launchSingleTop = true } }
            )
        }
        composable<Routes.PhonicsQuiz> {
            PhonicsQuizScreen(state = appState, onBack = { navController.popBackStack() })
        }
        composable<Routes.ChatSetup> {
            ChatSetupScreen(
                state = appState,
                onBack = { navController.popBackStack() },
                onSettings = { navController.navigate(Routes.Llm) { launchSingleTop = true } },
                onOpen = { id -> navController.navigate(Routes.Chat(id)) { launchSingleTop = true } }
            )
        }
        composable<Routes.Chat> { backStack ->
            ChatScreen(appState, backStack.toRoute<Routes.Chat>().id, onBack = { navController.popBackStack() })
        }
        composable<Routes.Llm> {
            LlmSettingsScreen(
                llm = appState.llm,
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(Routes.LlmProvider(id ?: -1L)) { launchSingleTop = true } },
                onModels = { id -> navController.navigate(Routes.LlmModels(id)) { launchSingleTop = true } }
            )
        }
        composable<Routes.LlmProvider> { backStack ->
            val id = backStack.toRoute<Routes.LlmProvider>().id.takeIf { it >= 0 }
            LlmProviderScreen(
                llm = appState.llm,
                id = id,
                onBack = { navController.popBackStack() },
                onSaved = { saved ->
                    navController.popBackStack()
                    // 新的供應商接著選模型
                    if (id == null) navController.navigate(Routes.LlmModels(saved))
                }
            )
        }
        composable<Routes.LlmModels> { backStack ->
            LlmModelsScreen(
                llm = appState.llm,
                providerId = backStack.toRoute<Routes.LlmModels>().providerId,
                onBack = { navController.popBackStack() }
            )
        }
        composable<Routes.Tags> {
            TagManageScreen(
                state = appState,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

/** 有 SavedState 支援時（Android Activity、iOS ComposeUIViewController 都有）用它；否則用空的。 */
private fun androidx.lifecycle.viewmodel.CreationExtras.createSavedStateHandleOrEmpty(): SavedStateHandle =
    runCatching { createSavedStateHandle() }.getOrElse { SavedStateHandle() }
