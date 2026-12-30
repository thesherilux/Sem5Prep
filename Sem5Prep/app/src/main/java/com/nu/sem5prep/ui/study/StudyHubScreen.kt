package com.nu.sem5prep.ui.study

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nu.sem5prep.data.repository.AssetLoader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyHubScreen(
    initialSubject: String = "",
    onOpenOutlines: () -> Unit = {},
    onOpenPrepare: (code: String) -> Unit,
    onOpenQuiz: (code: String) -> Unit,
    onOpenFlashcards: (code: String) -> Unit,
    onOpenAskAi: (code: String) -> Unit
) {
    val context = LocalContext.current
    val courses = remember { AssetLoader.loadCourses(context) }
    val allQuizzes = remember { AssetLoader.loadQuizzes(context) }
    val allCards = remember { AssetLoader.loadFlashcards(context) }

    var selectedCode by rememberSaveable(initialSubject) { mutableStateOf(initialSubject.trim()) }
    var activeTab by rememberSaveable(selectedCode) { mutableStateOf(0) } // 0 = Theory, 1 = Lab

    val selectedCourse = remember(selectedCode, courses) {
        courses.find { it.code.equals(selectedCode, ignoreCase = true) }
    }

    // System back returns to the subject list, like the toolbar arrow
    BackHandler(enabled = selectedCourse != null) { selectedCode = ""; activeTab = 0 }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (selectedCourse == null) "Study" else selectedCourse.code,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedCourse != null) {
                            Text(
                                text = selectedCourse.name + if (activeTab == 1) " (Lab)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (selectedCourse != null) {
                        IconButton(onClick = { selectedCode = ""; activeTab = 0 }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to subjects"
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (selectedCourse == null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    ElevatedCard(
                        onClick = onOpenOutlines,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Course Outlines (PDF)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Official Semester 5 syllabus • Jump by course",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Choose a subject",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pick a course to open Theory & Lab study tools.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(courses, key = { it.code }) { course ->
                    val theoryCount = allQuizzes.count { it.subjectCode.trim().equals(course.code, ignoreCase = true) }
                    val labCount = allQuizzes.count { it.subjectCode.trim().equals("${course.code}-LAB", ignoreCase = true) }
                    val cCount = allCards.count { it.subjectCode.trim().equals(course.code, ignoreCase = true) }
                    val labCardCount = allCards.count { it.subjectCode.trim().equals("${course.code}-LAB", ignoreCase = true) }
                    val subtitle = if (labCount > 0) {
                        "Theory: $theoryCount MCQs, $cCount cards • Lab: $labCount MCQs, $labCardCount cards"
                    } else {
                        "$theoryCount MCQs • $cCount Flashcards"
                    }
                    ElevatedCard(
                        onClick = { selectedCode = course.code; activeTab = 0 },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = course.code,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (labCount > 0) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "Theory + Lab",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = course.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            val labCode = "${selectedCourse.code}-LAB"
            val hasLab = allQuizzes.any { it.subjectCode.trim().equals(labCode, ignoreCase = true) }
            val isLabMode = hasLab && activeTab == 1
            val targetCode = if (isLabMode) labCode else selectedCourse.code
            val quizCount = allQuizzes.count { it.subjectCode.trim().equals(targetCode, ignoreCase = true) }
            val cardCount = allCards.count { it.subjectCode.trim().equals(targetCode, ignoreCase = true) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (isLabMode) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = if (isLabMode) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isLabMode) "${selectedCourse.code} • LAB" else selectedCourse.code,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = selectedCourse.name + if (isLabMode) " (Lab)" else "",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isLabMode) "Practical commands, workflows & debugging tools:" else "Choose how you want to study this course:",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                if (hasLab) {
                    item {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = activeTab == 0,
                                onClick = { activeTab = 0 },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                icon = { SegmentedButtonDefaults.Icon(active = activeTab == 0) }
                            ) {
                                Text("Theory")
                            }
                            SegmentedButton(
                                selected = activeTab == 1,
                                onClick = { activeTab = 1 },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.Science,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            ) {
                                Text("Lab")
                            }
                        }
                    }
                }

                item {
                    StudyModeCard(
                        icon = if (isLabMode) Icons.Filled.Science else Icons.Filled.MenuBook,
                        title = if (isLabMode) "Lab Prepare" else "Prepare",
                        subtitle = if (isLabMode) "16 week-by-week lab guides & command breakdowns" else "Week-by-week study guide explanations & checklist",
                        onClick = { onOpenPrepare(targetCode) }
                    )
                }
                item {
                    StudyModeCard(
                        icon = Icons.Filled.Quiz,
                        title = if (isLabMode) "Lab Quiz" else "Quiz",
                        subtitle = "$quizCount MCQs • Midterm, Final & shuffled options",
                        onClick = { onOpenQuiz(targetCode) }
                    )
                }
                item {
                    StudyModeCard(
                        icon = Icons.Filled.Style,
                        title = if (isLabMode) "Lab Flashcards" else "Flashcards",
                        subtitle = "$cardCount flip cards • Bookmarks & spaced repetition",
                        onClick = { onOpenFlashcards(targetCode) }
                    )
                }
                item {
                    StudyModeCard(
                        icon = Icons.Filled.AutoAwesome,
                        title = "Ask AI",
                        subtitle = "Ask questions about ${selectedCourse.name}${if (isLabMode) " Lab" else ""}",
                        onClick = { onOpenAskAi(selectedCourse.code) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
