package com.nu.sem5prep.ui.flashcards

import com.nu.sem5prep.data.Study
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nu.sem5prep.ui.theme.NotoNastaliqUrdu
import com.nu.sem5prep.ui.theme.isUrduCourse
import com.nu.sem5prep.data.datastore.SettingsDataStore
import com.nu.sem5prep.data.db.AppDatabase
import com.nu.sem5prep.data.db.entities.Bookmark
import com.nu.sem5prep.data.model.FlashcardItem
import com.nu.sem5prep.data.repository.AssetLoader
import kotlinx.coroutines.launch
import kotlin.random.Random

private val MasteredGreen = Color(0xFF2E7D32)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardScreen(
    subjectCode: String,
    showBack: Boolean = true,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.get(context) }
    val courses = remember { AssetLoader.loadCourses(context) }
    val courseNames = remember(courses) { courses.associate { it.code.uppercase() to it.name } }
    val allCards = remember { AssetLoader.loadFlashcards(context) }
    val bookmarks by db.bookmarkDao().all().collectAsState(initial = emptyList())
    val bookmarkedIds = remember(bookmarks) {
        bookmarks.filter { it.type == "flashcard" }.map { it.itemId }.toSet()
    }

    var activeFilter by remember(subjectCode) { mutableStateOf(subjectCode.trim()) }
    var showCoursePicker by remember(subjectCode) { mutableStateOf(subjectCode.isBlank()) }
    var shuffleSeed by remember { mutableLongStateOf(System.nanoTime()) }
    val queue = remember { mutableStateListOf<FlashcardItem>() }
    val masteredIds = remember { mutableStateListOf<String>() }

    var index by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }

    // Only the Saved deck depends on bookmarks; other decks must not rebuild mid-review.
    val savedKey = if (activeFilter == "__SAVED__") bookmarkedIds else emptySet()
    val baseDeck = remember(activeFilter, shuffleSeed, savedKey) {
        val filtered = when {
            activeFilter == "__DUE__" -> allCards.filter { Study.isDue(context, it.id) }
            activeFilter == "__SAVED__" -> allCards.filter { bookmarkedIds.contains(it.id) }
            activeFilter.isBlank() -> allCards
            else -> allCards.filter { it.subjectCode.trim().equals(activeFilter, ignoreCase = true) }
        }
        filtered.shuffled(Random(shuffleSeed))
    }

    LaunchedEffect(baseDeck) {
        queue.clear()
        queue.addAll(baseDeck)
        masteredIds.clear()
        index = 0
        flipped = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val activeCourseName = if (activeFilter.uppercase().endsWith("-LAB")) {
                        val baseCode = activeFilter.uppercase().removeSuffix("-LAB")
                        courseNames[baseCode]?.let { "$it (Lab)" } ?: "Lab"
                    } else {
                        courseNames[activeFilter.uppercase()]
                    }
                    val label = when {
                        showCoursePicker -> "Flashcards"
                        activeFilter == "__DUE__" -> "Due today"
                        activeFilter == "__SAVED__" -> "Saved Cards"
                        activeFilter.isBlank() -> "All Courses"
                        else -> "$activeFilter Flashcards"
                    }
                    Column {
                        Text(label, fontWeight = FontWeight.Bold)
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
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Choose deck")
                        }
                    } else if (showBack) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (!showCoursePicker) {
                        IconButton(onClick = { shuffleSeed = System.nanoTime() }) {
                            Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle flashcards")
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showCoursePicker) {
                val dueCount = remember(allCards, queue.size) { allCards.count { Study.isDue(context, it.id) } }

                Text(
                    text = "Choose a flashcard deck",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Select a course or review deck to begin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ElevatedCard(
                    onClick = {
                        activeFilter = ""
                        shuffleSeed = System.nanoTime()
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
                            Text("All Courses (Mixed Deck)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${allCards.size} card(s) • Shuffled", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ElevatedCard(
                        onClick = {
                            activeFilter = "__DUE__"
                            shuffleSeed = System.nanoTime()
                            showCoursePicker = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Due today", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("$dueCount card(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    ElevatedCard(
                        onClick = {
                            activeFilter = "__SAVED__"
                            shuffleSeed = System.nanoTime()
                            showCoursePicker = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Saved cards", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${bookmarkedIds.size} card(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                courses.forEach { course ->
                    val cCount = allCards.count { it.subjectCode.trim().equals(course.code, ignoreCase = true) }
                    ElevatedCard(
                        onClick = {
                            activeFilter = course.code
                            shuffleSeed = System.nanoTime()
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
                                    text = "$cCount card(s)",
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
                FilterChip(
                    selected = activeFilter.isBlank(),
                    onClick = {
                        activeFilter = ""
                        shuffleSeed = System.nanoTime()
                    },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = activeFilter == "__DUE__",
                    onClick = {
                        activeFilter = "__DUE__"
                        shuffleSeed = System.nanoTime()
                    },
                    label = { Text("Due today") }
                )
                FilterChip(
                    selected = activeFilter == "__SAVED__",
                    onClick = {
                        activeFilter = "__SAVED__"
                        shuffleSeed = System.nanoTime()
                    },
                    label = { Text("Saved (${bookmarkedIds.size})") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )

            }

            if (queue.isEmpty()) {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (activeFilter == "__SAVED__") "No bookmarked flashcards yet." else if (activeFilter == "__DUE__") "No cards due today." else "No flashcards available.",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (activeFilter == "__SAVED__") {
                            Text(
                                text = "Tap the bookmark icon on any card to save it here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                return@Column
            }

            val safeIndex = index.coerceIn(0, queue.lastIndex)
            val card = queue[safeIndex]
            val isSaved = bookmarkedIds.contains(card.id)
            val progress = (safeIndex + 1).toFloat() / queue.size.toFloat()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Card ${safeIndex + 1} of ${queue.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Got it: ${masteredIds.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MasteredGreen,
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

            val cardColor by animateColorAsState(
                targetValue = if (flipped) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                label = "flashcardBgColor"
            )
            val cardContentColor = if (flipped) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }

            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp)
                    .clickable {
                        flipped = !flipped
                        if (flipped) {
                            scope.launch { SettingsDataStore.recordStudyActivity(context) }
                        }
                    },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = cardColor,
                    contentColor = cardContentColor
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (flipped) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (flipped) "ANSWER" else "QUESTION • TAP TO FLIP",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = card.subjectCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                scope.launch {
                                    if (isSaved) {
                                        db.bookmarkDao().remove(card.id)
                                    } else {
                                        db.bookmarkDao().add(
                                            Bookmark(
                                                itemId = card.id,
                                                type = "flashcard",
                                                subjectCode = card.subjectCode
                                            )
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove bookmark" else "Bookmark flashcard",
                                tint = if (isSaved) MaterialTheme.colorScheme.primary else cardContentColor
                            )
                        }
                    }

                    val isUrduCard = isUrduCourse(card.subjectCode)
                    CompositionLocalProvider(LocalLayoutDirection provides if (isUrduCard) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        Text(
                            text = if (flipped) card.back else card.front,
                            style = if (isUrduCard) MaterialTheme.typography.titleLarge.copy(fontFamily = NotoNastaliqUrdu, lineHeight = 40.sp, fontSize = 20.sp) else MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (flipped && card.note.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = card.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    flipped = !flipped
                    if (flipped) {
                        scope.launch { SettingsDataStore.recordStudyActivity(context) }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = if (flipped) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (flipped) "Hide Answer" else "Reveal Answer")
            }

            if (flipped) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            Study.grade(context, card.id, card.subjectCode, false)
                            queue.removeAt(safeIndex)
                            queue.add((safeIndex + 3).coerceAtMost(queue.size), card)
                            flipped = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Still learning")
                    }

                    Button(
                        onClick = {
                            Study.grade(context, card.id, card.subjectCode, true)
                            if (!masteredIds.contains(card.id)) masteredIds.add(card.id)
                            index = (safeIndex + 1) % queue.size
                            flipped = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MasteredGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Got it")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        index = if (safeIndex > 0) safeIndex - 1 else queue.lastIndex
                        flipped = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Previous")
                }

                Button(
                    onClick = {
                        index = (safeIndex + 1) % queue.size
                        flipped = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Next")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
