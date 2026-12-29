package com.nu.sem5prep.ui.dashboard

import com.nu.sem5prep.data.Datesheet
import java.time.format.TextStyle
import java.util.Locale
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nu.sem5prep.data.datastore.ExamCountdownConfig
import com.nu.sem5prep.data.datastore.SettingsDataStore
import com.nu.sem5prep.data.datastore.StudyStreak
import com.nu.sem5prep.data.db.AppDatabase
import com.nu.sem5prep.data.repository.AssetLoader
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(onSubjectClick: (String) -> Unit) {
    val context = LocalContext.current
    val courses = remember {
        AssetLoader.loadCourses(context).sortedBy { Datesheet.theory(it.code)?.date ?: LocalDate.MAX }
    }
    val db = remember { AppDatabase.get(context) }
    val results by db.quizDao().getAll().collectAsState(initial = emptyList())
    val streak by SettingsDataStore.studyStreakFlow(context)
        .collectAsState(initial = StudyStreak(0, ""))
    val today = LocalDate.now()
    val liveStreak = if (streak.lastDateIso == today.toString() ||
        streak.lastDateIso == today.minusDays(1).toString()) streak.count else 0
    val next = Datesheet.all.firstOrNull { it.daysAway() >= 0 }

    Scaffold(topBar = { TopAppBar(title = { Text("Sem5Prep", fontWeight = FontWeight.Bold) }) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    onClick = { next?.let { onSubjectClick(it.code) } },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Column(Modifier.padding(20.dp)) {
                        if (next == null) {
                            Text("All finals are done", style = MaterialTheme.typography.headlineSmall)
                        } else {
                            val name = courses.find { it.code == next.code }?.name ?: next.code
                            Text("Next paper", style = MaterialTheme.typography.labelLarge)
                            Text(next.awayText(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                            Text(name + if (next.lab) " (Lab)" else "", style = MaterialTheme.typography.titleMedium)
                            Text(next.whenText(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item {
                Text(
                    "Your finals in exam order. Study streak: $liveStreak ${if (liveStreak == 1) "day" else "days"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(courses, key = { it.code }) { course ->
                val exam = Datesheet.theory(course.code)
                val lab = Datesheet.lab(course.code)
                val best = results.filter { it.subjectCode.equals(course.code, true) }.maxOfOrNull { it.accuracy }
                ElevatedCard(onClick = { onSubjectClick(course.code) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(exam?.date?.dayOfMonth?.toString() ?: "?", style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(exam?.date?.month?.getDisplayName(TextStyle.SHORT, Locale.US) ?: "",
                                style = MaterialTheme.typography.labelMedium)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(course.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${course.code}, ${course.theoryCr + course.labCr} credit hours",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            exam?.let { Text("${it.whenText()} (${it.awayText()})", style = MaterialTheme.typography.bodySmall) }
                            if (lab != null) {
                                Text("Lab: ${lab.whenText()}", style = MaterialTheme.typography.bodySmall)
                            }
                            best?.let {
                                Text("Best quiz score: ${(it * 100).toInt()}%", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
