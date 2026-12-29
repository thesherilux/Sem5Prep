package com.nu.sem5prep.ui.prepare

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nu.sem5prep.data.Datesheet
import com.nu.sem5prep.data.Study
import com.nu.sem5prep.data.Topic
import com.nu.sem5prep.data.repository.AssetLoader
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrepareScreen(initialSubject: String, onQuiz: (code: String, week: Int) -> Unit) {
    val context = LocalContext.current
    val topics = remember {
        AssetLoader.loadOutlines(context).flatMap { o ->
            o.theoryWeeks
                .filterNot { it.content.contains("EXAM") || it.content.contains("REVISION") }
                .map { Topic(o.courseCode, it.week, it.content) }
        }
    }
    val explain = remember { JSONObject(context.assets.open("explain.json").bufferedReader().use { it.readText() }) }
    val codes = remember { Datesheet.all.filter { !it.lab }.map { it.code } }
    var code by rememberSaveable(initialSubject) {
        mutableStateOf(initialSubject.ifBlank { Datesheet.all.firstOrNull { it.daysAway() > 0 }?.code ?: codes.first() })
    }
    var open by rememberSaveable { mutableStateOf("") }
    var studied by remember { mutableStateOf(Study.studied(context)) }
    val plan = Study.plan(topics, studied)

    @Composable
    fun TopicCard(t: Topic, section: String) {
        val key = section + t.id
        Card(onClick = { open = if (open == key) "" else key }, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(8.dp)) {
                Checkbox(checked = t.id in studied, onCheckedChange = {
                    Study.setStudied(context, t.id, it)
                    studied = Study.studied(context)
                })
                Column(Modifier.weight(1f).padding(top = 12.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${t.code}, week ${t.week}", style = MaterialTheme.typography.labelSmall)
                    Text(t.text.substringBefore(":"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (open == key) {
                        Text("Outline: " + t.text.substringAfter(": "), style = MaterialTheme.typography.bodySmall)
                        Text(explain.optString(t.id, "Explanation not written yet."), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { onQuiz(t.code, t.week) }) { Text("Quiz this week") }
                    }
                }
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Prepare", fontWeight = FontWeight.Bold) }) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text("Today’s plan", style = MaterialTheme.typography.titleLarge)
                val done = plan.count { it.id in studied }
                Text(if (plan.isEmpty()) "Nothing left to schedule." else "$done of ${plan.size} topics done",
                    style = MaterialTheme.typography.bodySmall)
            }
            items(plan, key = { "plan" + it.id }) { TopicCard(it, "plan") }
            item {
                Text("All topics", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    codes.forEach { c -> FilterChip(selected = code == c, onClick = { code = c }, label = { Text(c) }) }
                }
            }
            items(topics.filter { it.code == code }, key = { it.id }) { TopicCard(it, "all") }
        }
    }
}
