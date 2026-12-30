package com.nu.sem5prep.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.nu.sem5prep.ui.ai.AskAiScreen
import com.nu.sem5prep.ui.dashboard.DashboardScreen
import com.nu.sem5prep.ui.flashcards.FlashcardScreen
import com.nu.sem5prep.ui.outlines.OutlinesPdfScreen
import com.nu.sem5prep.ui.outlines.outlinePdfPageForCourse
import com.nu.sem5prep.ui.prepare.PrepareScreen
import com.nu.sem5prep.ui.quiz.QuizScreen
import com.nu.sem5prep.ui.study.StudyHubScreen
import com.nu.sem5prep.ui.subject.SubjectDetailScreen

private data class BottomTab(
    val label: String,
    val baseRoute: String,
    val navRoute: String,
    val icon: ImageVector
)

private val BottomTabs = listOf(
    BottomTab("Home", "dashboard", "dashboard", Icons.Filled.Home),
    BottomTab("AI", "ask", "ask?subject=", Icons.Filled.AutoAwesome),
    BottomTab("Study", "study", "study?subject=", Icons.Filled.School)
)

@Composable
fun NavGraph(nav: NavHostController) {
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "dashboard"
    val showBottomBar = BottomTabs.any { tab -> currentRoute.startsWith(tab.baseRoute) }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BottomTabs.forEach { tab ->
                        val selected = currentRoute.startsWith(tab.baseRoute)
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    nav.navigate(tab.navRoute) {
                                        popUpTo(nav.graph.findStartDestination().id) {
                                            saveState = false
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = nav,
            startDestination = "dashboard",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("dashboard") {
                DashboardScreen(
                    onSubjectClick = { code -> nav.navigate("study?subject=$code") },
                    onAskAiClick = { nav.navigate("ask?subject=") },
                    onOpenOutlines = { nav.navigate("outlines?page=0") }
                )
            }
            composable(
                route = "study?subject={subject}",
                arguments = listOf(navArgument("subject") { defaultValue = "" })
            ) { back ->
                StudyHubScreen(
                    initialSubject = back.arguments?.getString("subject") ?: "",
                    onOpenOutlines = { nav.navigate("outlines?page=0") },
                    onOpenPrepare = { code -> nav.navigate("prepare?subject=$code") },
                    onOpenQuiz = { code -> nav.navigate("quiz?subject=$code&range=all&week=0") },
                    onOpenFlashcards = { code -> nav.navigate("flashcards?subject=$code") },
                    onOpenAskAi = { code -> nav.navigate("ask?subject=$code") }
                )
            }
            composable(
                route = "ask?subject={subject}",
                arguments = listOf(navArgument("subject") { defaultValue = "" })
            ) { back ->
                AskAiScreen(
                    initialSubject = back.arguments?.getString("subject") ?: "",
                    onBack = { nav.popBackStack() }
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
                    onStartQuiz = { range, week ->
                        nav.navigate("quiz?subject=$code&range=$range&week=$week")
                    },
                    onOpenFlashcards = { nav.navigate("flashcards?subject=$code") },
                    onOpenPrepare = { nav.navigate("prepare?subject=$code") },
                    onOpenPdfOutline = {
                        val page = outlinePdfPageForCourse(code)
                        nav.navigate("outlines?page=$page")
                    }
                )
            }
            composable(
                route = "quiz?subject={subject}&range={range}&week={week}",
                arguments = listOf(
                    navArgument("subject") { defaultValue = "" },
                    navArgument("range") { defaultValue = "all" },
                    navArgument("week") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) { back ->
                val subject = back.arguments?.getString("subject") ?: ""
                val range = back.arguments?.getString("range") ?: "all"
                val week = back.arguments?.getInt("week") ?: 0
                QuizScreen(
                    subjectCode = subject,
                    weekRange = range,
                    weekNumber = week,
                    showBack = true,
                    onBack = { nav.popBackStack() }
                )
            }
            composable(
                route = "flashcards?subject={subject}",
                arguments = listOf(navArgument("subject") { defaultValue = "" })
            ) { back ->
                val subject = back.arguments?.getString("subject") ?: ""
                FlashcardScreen(
                    subjectCode = subject,
                    showBack = true,
                    onBack = { nav.popBackStack() }
                )
            }
            composable(
                route = "outlines?page={page}",
                arguments = listOf(
                    navArgument("page") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) { back ->
                val page = back.arguments?.getInt("page") ?: 0
                OutlinesPdfScreen(initialPage = page, onBack = { nav.popBackStack() })
            }
            composable(
                route = "prepare?subject={subject}",
                arguments = listOf(navArgument("subject") { defaultValue = "" })
            ) { back ->
                PrepareScreen(
                    initialSubject = back.arguments?.getString("subject") ?: "",
                    onBack = { nav.popBackStack() }
                ) { code, week ->
                    nav.navigate("quiz?subject=$code&range=${if (week <= 8) "mid" else "final"}&week=$week")
                }
            }
        }
    }
}
