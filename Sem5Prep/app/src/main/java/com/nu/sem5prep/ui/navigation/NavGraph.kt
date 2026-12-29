package com.nu.sem5prep.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nu.sem5prep.ui.bot.BotScreen
import com.nu.sem5prep.ui.dashboard.DashboardScreen
import com.nu.sem5prep.ui.flashcards.FlashcardScreen
import com.nu.sem5prep.ui.questionbank.QuestionBankScreen
import com.nu.sem5prep.ui.quiz.QuizScreen
import com.nu.sem5prep.ui.subject.SubjectDetailScreen

@Composable
fun NavGraph(nav: NavHostController) {
    NavHost(
        navController = nav,
        startDestination = "dashboard"
    ) {
        composable("dashboard") {
            DashboardScreen(
                onSubjectClick = { code -> nav.navigate("subject/$code") },
                onNav = { dest -> nav.navigate(dest) }
            )
        }
        composable(
            route = "subject/{code}",
            arguments = listOf(navArgument("code") { type = NavType.StringType })
        ) { back ->
            val code = back.arguments?.getString("code") ?: ""
            SubjectDetailScreen(
                subjectCode = code,
                onBack = { nav.popBackStack() },
                onStartQuiz = { range -> nav.navigate("quiz?subject=$code&range=$range") },
                onOpenFlashcards = { nav.navigate("flashcards?subject=$code") },
                onOpenQuestions = { nav.navigate("questions?subject=$code") }
            )
        }
        composable(
            route = "quiz?subject={subject}&range={range}",
            arguments = listOf(
                navArgument("subject") { defaultValue = "" },
                navArgument("range") { defaultValue = "all" }
            )
        ) { back ->
            QuizScreen(
                subjectCode = back.arguments?.getString("subject") ?: "",
                weekRange = back.arguments?.getString("range") ?: "all",
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            route = "flashcards?subject={subject}",
            arguments = listOf(navArgument("subject") { defaultValue = "" })
        ) { back ->
            FlashcardScreen(
                subjectCode = back.arguments?.getString("subject") ?: "",
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            route = "questions?subject={subject}",
            arguments = listOf(navArgument("subject") { defaultValue = "" })
        ) { back ->
            QuestionBankScreen(
                subjectCode = back.arguments?.getString("subject") ?: "",
                onBack = { nav.popBackStack() }
            )
        }
        composable("bot") {
            BotScreen(onBack = { nav.popBackStack() })
        }
    }
}
