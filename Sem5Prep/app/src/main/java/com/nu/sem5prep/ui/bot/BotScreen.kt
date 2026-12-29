package com.nu.sem5prep.ui.bot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nu.sem5prep.data.repository.AssetLoader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val kb = remember { AssetLoader.loadKnowledgeBase(context) }
    var query by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf("Bot: Ask me anything from your Semester 5 subjects (e.g., POLC, deadlock, RISC, REST, intents).")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Offline Study Bot") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Type a topic...") },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = {
                    val q = query.trim()
                    if (q.isNotEmpty()) {
                        messages.add("You: $q")
                        val match = kb.find { entry ->
                            entry.title.contains(q, true) ||
                                entry.content.contains(q, true) ||
                                entry.tags.any { tag -> q.contains(tag, true) || tag.contains(q, true) }
                        }
                        if (match != null) {
                            messages.add("Bot [${match.subjectCode} - ${match.title}]: ${match.content}")
                        } else {
                            messages.add("Bot: No exact offline match found for '$q'. Try keywords like POLC, deadlock, ray tracing, RISC, REST, or intent.")
                        }
                        query = ""
                    }
                }) {
                    Text("Ask")
                }
            }
        }
    }
}
