package com.nu.sem5prep.ui.prepare

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nu.sem5prep.data.Datesheet
import com.nu.sem5prep.data.Study
import com.nu.sem5prep.data.Topic
import com.nu.sem5prep.data.repository.AssetLoader
import com.nu.sem5prep.ui.theme.NotoNastaliqUrdu
import com.nu.sem5prep.ui.theme.isUrduCourse
import org.json.JSONObject

private val DoneGreen = Color(0xFF2E7D32)

private data class StudySection(val heading: String, val body: String, val isTip: Boolean = false)

private fun parseStudySections(raw: String): List<StudySection> {
    val markers = listOf(
        "Core Concept:",
        "Key Terms / Commands / Syntax:",
        "Key Terms:",
        "Practical Example / Analogy:",
        "Practical Example:",
        "Exam / Viva Tip:",
        "Exam/Viva Tip:"
    )
    val found = mutableListOf<Triple<Int, Int, String>>()
    for (m in markers) {
        val idx = raw.indexOf(m)
        if (idx >= 0) {
            found.add(Triple(idx, idx + m.length, m.removeSuffix(":")))
        }
    }
    if (found.isEmpty()) {
        return listOf(StudySection("", raw.trim()))
    }
    found.sortBy { it.first }
    val sections = mutableListOf<StudySection>()
    if (found.first().first > 0) {
        val intro = raw.substring(0, found.first().first).trim()
        if (intro.isNotEmpty()) sections.add(StudySection("", intro))
    }
    for (i in found.indices) {
        val (_, bodyStart, heading) = found[i]
        val bodyEnd = if (i + 1 < found.size) found[i + 1].first else raw.length
        val body = raw.substring(bodyStart, bodyEnd).trim()
        if (body.isNotEmpty()) {
            val isTip = heading.contains("Tip", ignoreCase = true)
            sections.add(StudySection(heading, body, isTip))
        }
    }
    return sections
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrepareScreen(
    initialSubject: String,
    onBack: () -> Unit = {},
    onQuiz: (code: String, week: Int) -> Unit
) {
    val context = LocalContext.current
    val topics = remember {
        val theory = AssetLoader.loadOutlines(context).flatMap { o ->
            o.theoryWeeks
                .filterNot { it.content.contains("EXAM") || it.content.contains("REVISION") }
                .map { Topic(o.courseCode, it.week, it.content) }
        }
        val lab = runCatching {
            val arr = org.json.JSONArray(context.assets.open("lab_topics.json").bufferedReader().use { it.readText() })
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                Topic(obj.getString("code"), obj.getInt("week"), obj.getString("title"))
            }
        }.getOrDefault(emptyList())
        theory + lab
    }
    val explain = remember { JSONObject(context.assets.open("explain.json").bufferedReader().use { it.readText() }) }
    val courses = remember { AssetLoader.loadCourses(context) }
    val courseNames = remember(courses) { courses.associate { it.code.uppercase() to it.name } }
    val codes = remember { Datesheet.all.filter { !it.lab }.map { it.code } }

    var code by rememberSaveable(initialSubject) { mutableStateOf(initialSubject.trim()) }
    var open by rememberSaveable { mutableStateOf("") }
    var studied by remember { mutableStateOf(Study.studied(context)) }
    val selectedName = if (code.uppercase().endsWith("-LAB")) {
        val baseCode = code.uppercase().removeSuffix("-LAB")
        courseNames[baseCode]?.let { "$it (Lab)" } ?: "Lab"
    } else {
        courseNames[code.uppercase()]
    }

    @Composable
    fun TopicCard(t: Topic) {
        val isOpen = open == t.id
        val isDone = t.id in studied
        val isUrdu = isUrduCourse(t.code)
        val title = t.text.substringBefore(":").trim()
        val outline = t.text.substringAfter(":", "").trim()
        val showOutline = outline.isNotEmpty() && !outline.equals(title, ignoreCase = true)
        val expText = explain.optString(t.id, "Explanation not written yet.")

        ElevatedCard(
            onClick = { open = if (isOpen) "" else t.id },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = if (isOpen) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = if (isDone) DoneGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (isDone) "Week ${t.week} • Done" else "Week ${t.week}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isDone) DoneGreen else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                Study.setStudied(context, t.id, !isDone)
                                studied = Study.studied(context)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = if (isDone) "Mark unread" else "Mark studied",
                                tint = if (isDone) DoneGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Icon(
                            imageVector = if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (isOpen) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                AnimatedVisibility(visible = isOpen) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (showOutline) {
                            Text(
                                text = "Syllabus: $outline",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (isUrdu) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = expText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = NotoNastaliqUrdu,
                                            lineHeight = 36.sp,
                                            fontSize = 16.sp
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            val sections = remember(expText) { parseStudySections(expText) }
                            sections.forEach { sec ->
                                if (sec.isTip) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Lightbulb,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = sec.heading,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                Text(
                                                    text = sec.body,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    lineHeight = 19.sp
                                                )
                                            }
                                        }
                                    }
                                } else if (sec.heading.isNotEmpty()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = sec.heading,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = sec.body,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                lineHeight = 21.sp
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = sec.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        lineHeight = 21.sp
                                    )
                                }
                            }
                        }

                        FilledTonalButton(
                            onClick = { onQuiz(t.code, t.week) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Quiz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quiz Week ${t.week}")
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (code.isBlank()) "Prepare" else "$code Prepare",
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedName != null) {
                            Text(
                                text = selectedName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (code.isNotBlank() && initialSubject.isBlank()) {
                            code = ""
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (code.isBlank()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Choose a course to prepare",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Select any course to open its week-by-week study guide.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(codes) { c ->
                    val name = courseNames[c.uppercase()] ?: c
                    val count = topics.count { it.code.equals(c, ignoreCase = true) }
                    ElevatedCard(
                        onClick = { code = c },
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
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = c,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$count topics",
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
            val courseTopics = topics.filter { it.code.equals(code, ignoreCase = true) }
            val doneCount = courseTopics.count { it.id in studied }
            val progress = if (courseTopics.isEmpty()) 0f else doneCount.toFloat() / courseTopics.size.toFloat()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$doneCount of ${courseTopics.size} topics studied",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }
                items(courseTopics, key = { it.id }) { TopicCard(it) }
            }
        }
    }
}
