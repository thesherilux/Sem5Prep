package com.nu.sem5prep.ui.quiz

import com.nu.sem5prep.data.Study
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nu.sem5prep.ui.theme.NotoNastaliqUrdu
import com.nu.sem5prep.ui.theme.isUrduCourse
import com.nu.sem5prep.data.datastore.SettingsDataStore
import com.nu.sem5prep.data.db.AppDatabase
import com.nu.sem5prep.data.db.entities.QuizResult
import com.nu.sem5prep.data.model.QuizQuestion
import com.nu.sem5prep.data.repository.AssetLoader
import kotlinx.coroutines.launch
import kotlin.random.Random

private val CorrectGreen = Color(0xFF2E7D32)
private val CorrectGreenBg = Color(0xFFE8F5E9)
private val WrongRed = Color(0xFFC62828)
private val WrongRedBg = Color(0xFFFFEBEE)

// Explanations name options by their original letter, e.g. "(B)" or "Option B".
private val OptionRef = Regex("""\([A-D](?:, [A-D])*(?=\)| is )|\b[Oo]ption [A-D]\b""")
private val OptionLetter = Regex("""\b[A-D]\b""")

private fun shuffleQuestionOptions(q: QuizQuestion, rng: Random): QuizQuestion {
    val indexed = q.options.mapIndexed { idx, text -> idx to text }.shuffled(rng)
    val newCorrect = indexed.indexOfFirst { it.first == q.correctIndex }.coerceAtLeast(0)
    val explanation = OptionRef.replace(q.explanation) { ref ->
        OptionLetter.replace(ref.value) { letter ->
            val now = indexed.indexOfFirst { it.first == letter.value[0] - 'A' }
            if (now < 0) letter.value else ('A' + now).toString()
        }
    }
    return q.copy(
        explanation = explanation,
        options = indexed.map { it.second },
        correctIndex = newCorrect
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    subjectCode: String,
    weekRange: String,
    weekNumber: Int = 0,
    showBack: Boolean = true,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.get(context) }
    val courses = remember { AssetLoader.loadCourses(context) }
    val courseNames = remember(courses) { courses.associate { it.code.uppercase() to it.name } }
    val allQuizzes = remember { AssetLoader.loadQuizzes(context) }
    val history by db.quizDao().getAll().collectAsState(initial = emptyList())

    var activeSubject by remember(subjectCode) { mutableStateOf(subjectCode.trim()) }
    var showCoursePicker by remember(subjectCode, weekRange, weekNumber) {
        mutableStateOf(subjectCode.isBlank() && weekNumber == 0 && weekRange.trim().lowercase() == "all")
    }
    var activeRange by remember(weekRange, weekNumber) {
        val raw = weekRange.trim().lowercase()
        mutableStateOf(
            when {
                raw == "mid" || raw == "final" -> raw
                weekNumber in 1..8 -> "mid"
                weekNumber >= 10 -> "final"
                else -> "all"
            }
        )
    }
    var activeWeek by remember(weekNumber) { mutableIntStateOf(weekNumber) }
    var shuffleSeed by remember { mutableLongStateOf(System.nanoTime()) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    val questionsResult = remember(activeSubject, activeRange, activeWeek, shuffleSeed) {
        val rng = Random(shuffleSeed)
        val bySubject = if (activeSubject.isBlank()) {
            allQuizzes
        } else {
            allQuizzes.filter { it.subjectCode.trim().equals(activeSubject, ignoreCase = true) }
        }
        val byExactWeek = if (activeWeek > 0) {
            bySubject.filter { it.week == activeWeek }
        } else {
            emptyList()
        }
        val bySubjectAndRange = if (activeRange == "all") {
            bySubject
        } else {
            bySubject.filter { it.weekRange.trim().equals(activeRange, ignoreCase = true) }
        }

        val (rawList, notice) = when {
            activeRange == "missed" -> Pair(bySubject.filter { it.id in Study.missed(context) }, null)
            byExactWeek.isNotEmpty() -> Pair(
                byExactWeek,
                "Showing Week $activeWeek question(s) for $activeSubject."
            )
            bySubjectAndRange.isNotEmpty() -> Pair(
                bySubjectAndRange,
                if (activeWeek > 0) "No exact Week $activeWeek tag — showing shuffled ${activeRange.replaceFirstChar { it.uppercase() }} pool for $activeSubject." else null
            )
            bySubject.isNotEmpty() -> Pair(
                bySubject,
                "Showing all $activeSubject questions (shuffled)."
            )
            else -> Pair(
                allQuizzes,
                if (activeSubject.isNotBlank()) "No questions found for $activeSubject; showing all shuffled quizzes." else null
            )
        }

        val shuffled = rawList
            .shuffled(rng)
            .map { shuffleQuestionOptions(it, rng) }

        Pair(shuffled, notice)
    }

    val questions = questionsResult.first
    val fallbackNotice = questionsResult.second

    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var savedThisRun by remember { mutableStateOf(false) }
    val wrongIds = remember { mutableStateListOf<String>() }

    fun resetQuiz(newShuffle: Boolean = true) {
        if (newShuffle) shuffleSeed = System.nanoTime()
        currentIndex = 0
        selectedOption = null
        score = 0
        finished = false
        savedThisRun = false
        wrongIds.clear()
    }

    LaunchedEffect(history) {
        Study.seedMissed(context, history.flatMap { it.wrongQuestionIds.split(",") })
    }

    LaunchedEffect(finished) {
        if (finished && !savedThisRun && questions.isNotEmpty()) {
            savedThisRun = true
            val accuracy = score.toFloat() / questions.size.toFloat()
            val saveCode = activeSubject.ifBlank { "ALL" }
            val saveRange = if (activeWeek > 0) "W$activeWeek" else activeRange
            db.quizDao().insert(
                QuizResult(
                    subjectCode = saveCode,
                    weekRange = saveRange,
                    score = score,
                    total = questions.size,
                    accuracy = accuracy,
                    wrongQuestionIds = wrongIds.joinToString(",")
                )
            )
            SettingsDataStore.recordStudyActivity(context)
        }
    }

    val activeCourseName = if (activeSubject.uppercase().endsWith("-LAB")) {
        val baseCode = activeSubject.uppercase().removeSuffix("-LAB")
        courseNames[baseCode]?.let { "$it (Lab)" } ?: "Lab"
    } else {
        courseNames[activeSubject.uppercase()]
    }
    val titleText = when {
        showCoursePicker -> "Quiz"
        activeSubject.isBlank() && activeRange == "all" -> "All Courses Quiz"
        activeSubject.isBlank() -> "${activeRange.replaceFirstChar { it.uppercase() }} Quiz"
        activeWeek > 0 -> "$activeSubject • W$activeWeek"
        activeRange == "all" -> "$activeSubject Quiz"
        else -> "$activeSubject • ${activeRange.replaceFirstChar { it.uppercase() }}"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(titleText, fontWeight = FontWeight.Bold)
                        if (!showCoursePicker && activeCourseName != null) {
                            Text(
                                text = activeCourseName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (!showCoursePicker && !showBack) {
                        IconButton(onClick = { showCoursePicker = true }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Choose course")
                        }
                    } else if (showBack) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showHistoryDialog = true }) {
                        Icon(Icons.Filled.History, contentDescription = "Quiz history")
                    }
                    if (!showCoursePicker) {
                        IconButton(onClick = { resetQuiz(newShuffle = true) }) {
                            Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle questions")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showCoursePicker) {
                val missedSet = Study.missed(context)
                fun countFor(code: String?): Int {
                    val bySub = if (code == null) allQuizzes
                    else allQuizzes.filter { it.subjectCode.trim().equals(code, ignoreCase = true) }
                    return when (activeRange) {
                        "mid" -> bySub.count { it.weekRange.trim().equals("mid", ignoreCase = true) }
                        "final" -> bySub.count { it.weekRange.trim().equals("final", ignoreCase = true) }
                        "missed" -> bySub.count { it.id in missedSet }
                        else -> bySub.size
                    }
                }

                Text(
                    text = "Choose a course quiz",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Pick a term below, then tap a course to start.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("all" to "All Terms", "mid" to "Midterm", "final" to "Final", "missed" to "Missed").forEach { (key, label) ->
                        FilterChip(
                            selected = activeRange == key,
                            onClick = { activeRange = key },
                            label = { Text(label) }
                        )
                    }
                }

                val allCount = countFor(null)
                ElevatedCard(
                    onClick = {
                        activeSubject = ""
                        activeWeek = 0
                        resetQuiz(true)
                        showCoursePicker = false
                    },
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "All Courses (Mixed Quiz)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$allCount question(s) • Shuffled",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    }
                }

                courses.forEach { course ->
                    val qCount = countFor(course.code)
                    ElevatedCard(
                        onClick = {
                            activeSubject = course.code
                            activeWeek = 0
                            resetQuiz(true)
                            showCoursePicker = false
                        },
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                Text(
                                    text = course.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$qCount question(s)",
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
                Spacer(modifier = Modifier.height(12.dp))
                return@Column
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("all" to "All Terms", "mid" to "Midterm", "final" to "Final", "missed" to "Missed").forEach { (key, label) ->
                    FilterChip(
                        selected = activeRange == key && activeWeek == 0,
                        onClick = {
                            activeRange = key
                            activeWeek = 0
                            resetQuiz(true)
                        },
                        label = { Text(label) }
                    )
                }
            }

            if (questions.isEmpty()) {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(if (activeRange == "missed") "No missed questions here." else "No quiz questions available.", style = MaterialTheme.typography.titleMedium)
                        if (showBack) {
                            Button(onClick = onBack) { Text("Back") }
                        }
                    }
                }
                return@Column
            }

            if (finished) {
                val pct = ((score * 100f) / questions.size).toInt()
                val feedback = when {
                    pct >= 80 -> "Excellent work! Saved to your progress."
                    pct >= 60 -> "Solid progress! Saved to your history."
                    else -> "Good practice! Try flashcards & retry."
                }
                Spacer(modifier = Modifier.height(8.dp))
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "Quiz Complete!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$score / ${questions.size}",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "$pct% Accuracy",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        Text(
                            text = feedback,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (wrongIds.isNotEmpty()) {
                            Text(
                                text = "${wrongIds.size} missed question(s) recorded.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WrongRed
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { resetQuiz(true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                            if (showBack) {
                                Button(
                                    onClick = onBack,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Done")
                                }
                            }
                        }
                    }
                }
                return@Column
            }

            if (fallbackNotice != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = fallbackNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            val safeIndex = currentIndex.coerceIn(0, questions.lastIndex)
            val q = questions[safeIndex]
            val progress = (safeIndex + 1).toFloat() / questions.size.toFloat()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Question ${safeIndex + 1} of ${questions.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Score: $score",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = q.subjectCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    val weekTag = if (q.week > 0) " • W${q.week}" else ""
                    Text(
                        text = q.weekRange.replaceFirstChar { it.uppercase() } + weekTag,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = q.difficulty.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            val isUrduCurrent = isUrduCourse(q.subjectCode)
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides if (isUrduCurrent) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (isUrduCurrent) "سوال" else "QUESTION",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = q.question,
                            modifier = Modifier.fillMaxWidth(),
                            style = if (isUrduCurrent) MaterialTheme.typography.titleMedium.copy(fontFamily = NotoNastaliqUrdu, lineHeight = 40.sp, fontSize = 19.sp) else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            Text(
                text = if (isUrduCurrent) "صحیح جواب منتخب کریں:" else "Choose the correct option:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )

            q.options.forEachIndexed { idx, opt ->
                val isAnswered = selectedOption != null
                val isSelected = selectedOption == idx
                val isCorrect = idx == q.correctIndex

                val containerColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.surface
                    isCorrect -> CorrectGreenBg
                    isSelected -> WrongRedBg
                    else -> MaterialTheme.colorScheme.surface
                }
                val borderColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.outlineVariant
                    isCorrect -> CorrectGreen
                    isSelected -> WrongRed
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val contentColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.onSurface
                    isCorrect -> CorrectGreen
                    isSelected -> WrongRed
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Surface(
                    onClick = {
                        if (selectedOption == null) {
                            selectedOption = idx
                            Study.answered(context, q.id, idx == q.correctIndex)
                            if (idx == q.correctIndex) {
                                score++
                            } else if (!wrongIds.contains(q.id)) {
                                wrongIds.add(q.id)
                            }
                        }
                    },
                    enabled = !isAnswered,
                    shape = RoundedCornerShape(12.dp),
                    color = containerColor,
                    border = BorderStroke(
                        width = if (isAnswered && (isCorrect || isSelected)) 2.dp else 1.dp,
                        color = borderColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val isUrduOpt = isUrduCourse(q.subjectCode)
                    val optLetter = listOf("A", "B", "C", "D").getOrElse(idx) { "${idx + 1}" }
                    CompositionLocalProvider(LocalLayoutDirection provides if (isUrduOpt) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = if (isAnswered && isCorrect) CorrectGreen else if (isAnswered && isSelected) WrongRed else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = optLetter,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isAnswered && (isCorrect || isSelected)) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = opt,
                            style = if (isUrduOpt) MaterialTheme.typography.bodyLarge.copy(fontFamily = NotoNastaliqUrdu, lineHeight = 34.sp, fontSize = 16.sp) else MaterialTheme.typography.bodyLarge,
                            color = contentColor,
                            fontWeight = if (isAnswered && (isCorrect || isSelected)) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        if (isAnswered && isCorrect) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Correct",
                                tint = CorrectGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        } else if (isAnswered && isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Incorrect",
                                tint = WrongRed,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    }
                }
            }

            if (selectedOption != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Explanation",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            val isUrduExp = isUrduCourse(q.subjectCode)
                            CompositionLocalProvider(LocalLayoutDirection provides if (isUrduExp) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                                Text(
                                    text = q.explanation,
                                    style = if (isUrduExp) MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoNastaliqUrdu, lineHeight = 30.sp, fontSize = 15.sp) else MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (safeIndex + 1 < questions.size) {
                            currentIndex = safeIndex + 1
                            selectedOption = null
                        } else {
                            finished = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (safeIndex + 1 < questions.size) "Next Question" else "Finish Quiz",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Quiz History") },
            text = {
                if (history.isEmpty()) {
                    Text("No completed quizzes yet. Finish a quiz to track your progress!")
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        history.take(15).forEachIndexed { idx, res ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(res.subjectCode)
                                            val hName = courseNames[res.subjectCode.uppercase()]
                                            if (hName != null) append(" — $hName")
                                            append(" • ${res.weekRange.uppercase()}")
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Score: ${res.score}/${res.total}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${(res.accuracy * 100f).toInt()}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (res.accuracy >= 0.7f) CorrectGreen else MaterialTheme.colorScheme.primary
                                )
                            }
                            if (idx < history.take(15).lastIndex) {
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("Close")
                }
            },
            dismissButton = {
                if (history.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            scope.launch { db.quizDao().deleteAll() }
                        }
                    ) {
                        Text("Clear", color = WrongRed)
                    }
                }
            }
        )
    }
}
