package com.llv.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.llv.app.data.Lang
import com.llv.app.ui.screens.EditScreen
import com.llv.app.ui.screens.HomeScreen
import com.llv.app.ui.screens.ListScreen
import com.llv.app.ui.screens.StudyScreen
import com.llv.app.ui.screens.StudySetupScreen
import com.llv.app.ui.screens.TagManageScreen

object Routes {
    const val HOME = "home"
    const val SETUP = "setup/{prompt}/{target}"
    const val STUDY = "study/{prompt}/{target}"
    const val LIST = "list"
    const val EDIT = "edit/{id}"
    const val TAGS = "tags"

    fun setup(prompt: Lang, target: Lang) = "setup/${prompt.name}/${target.name}"
    fun study(prompt: Lang, target: Lang) = "study/${prompt.name}/${target.name}"
    fun edit(id: Long) = "edit/$id"
}

@Composable
fun LLVApp() {
    val appState = rememberAppState()
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                state = appState,
                onStudy = { prompt, target ->
                    navController.navigate(Routes.setup(prompt, target))
                },
                onList = { navController.navigate(Routes.LIST) }
            )
        }
        composable(Routes.SETUP) { backStack ->
            val prompt = Lang.valueOf(backStack.arguments?.getString("prompt") ?: Lang.EN.name)
            val target = Lang.valueOf(backStack.arguments?.getString("target") ?: Lang.JA.name)
            StudySetupScreen(
                state = appState,
                promptLang = prompt,
                targetLang = target,
                onBack = { navController.popBackStack() },
                onStudy = { navController.navigate(Routes.study(prompt, target)) }
            )
        }
        composable(Routes.STUDY) { backStack ->
            val prompt = Lang.valueOf(backStack.arguments?.getString("prompt") ?: Lang.EN.name)
            val target = Lang.valueOf(backStack.arguments?.getString("target") ?: Lang.JA.name)
            StudyScreen(
                state = appState,
                promptLang = prompt,
                targetLang = target,
                onBack = { navController.popBackStack() },
                onReselect = { navController.popBackStack() }
            )
        }
        composable(Routes.LIST) {
            ListScreen(
                state = appState,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(Routes.edit(-1L)) },
                onEdit = { id -> navController.navigate(Routes.edit(id)) },
                onManageTags = { navController.navigate(Routes.TAGS) }
            )
        }
        composable(Routes.EDIT) { backStack ->
            val id = backStack.arguments?.getString("id")?.toLongOrNull() ?: -1L
            EditScreen(
                state = appState,
                wordId = id,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.TAGS) {
            TagManageScreen(
                state = appState,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
