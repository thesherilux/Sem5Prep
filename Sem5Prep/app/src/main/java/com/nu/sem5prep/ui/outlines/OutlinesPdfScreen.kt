package com.nu.sem5prep.ui.outlines

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.input.pointer.PointerEventPass
import kotlinx.coroutines.launch
import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private data class PdfBookmark(val label: String, val pageIndex: Int)

private val OutlinesBookmarks = listOf(
    PdfBookmark("Cover", 0),
    PdfBookmark("Table of Contents", 4),
    PdfBookmark("GEN-121 • Introduction to Management", 13),
    PdfBookmark("GEN-128 • Teaching of Quran-II", 19),
    PdfBookmark("CCC-352 • Operating Systems", 25),
    PdfBookmark("CDC-353 • HCI & Computer Graphics", 31),
    PdfBookmark("CDC-333 • Computer Architecture", 38),
    PdfBookmark("CDE-371 • Web Technologies", 42),
    PdfBookmark("CDE-315 • Mobile Application Development", 49)
)

fun outlinePdfPageForCourse(code: String): Int = when (code.trim().uppercase()) {
    "GEN-121" -> 13
    "GEN-128" -> 19
    "CCC-352" -> 25
    "CDC-353" -> 31
    "CDC-333" -> 38
    "CDE-371" -> 42
    "CDE-315" -> 49
    else -> 0
}

private fun ensurePdfCached(context: Context, assetName: String): File {
    val stamp = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
    }.getOrDefault(1L)
    val outFile = File(context.cacheDir, "${stamp}_$assetName")
    if (!outFile.exists() || outFile.length() == 0L) {
        outFile.parentFile?.mkdirs()
        // Copy to a temp file first so an interrupted copy is never reused
        val tmp = File(context.cacheDir, "${outFile.name}.tmp")
        context.assets.open(assetName).use { input ->
            FileOutputStream(tmp).use { output -> input.copyTo(output) }
        }
        check(tmp.renameTo(outFile)) { "Could not save $assetName" }
    }
    return outFile
}

private class PdfDoc(file: File) {
    private val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(pfd)
    private var closed = false
    val pageCount = renderer.pageCount

    @Synchronized
    fun render(index: Int, width: Int): Bitmap? {
        if (closed) return null
        return renderer.openPage(index).use { page ->
            val bmp = Bitmap.createBitmap(width, width * page.height / page.width, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bmp
        }
    }

    @Synchronized
    fun close() {
        if (closed) return
        closed = true
        renderer.close()
        pfd.close()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutlinesPdfScreen(initialPage: Int = 0, onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var doc by remember { mutableStateOf<PdfDoc?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val res = withContext(Dispatchers.IO) {
            runCatching { PdfDoc(ensurePdfCached(context, "outlines.pdf")) }
        }
        doc = res.getOrNull()
        loadError = res.exceptionOrNull()?.localizedMessage
    }
    DisposableEffect(doc) { onDispose { doc?.close() } }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = initialPage)
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var menu by remember { mutableStateOf(false) }
    val current by remember {
        derivedStateOf {
            val info = list.layoutInfo
            info.visibleItemsInfo.lastOrNull { it.offset <= info.viewportEndOffset / 2 }?.index
                ?: list.firstVisibleItemIndex
        }
    }
    val renderWidth = (context.resources.displayMetrics.widthPixels * 2).coerceAtMost(1440)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Course outlines", fontWeight = FontWeight.Bold)
                        doc?.let { Text("Page ${current + 1} of ${it.pageCount}", style = MaterialTheme.typography.labelSmall) }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (zoom > 1f) TextButton(onClick = { zoom = 1f }) { Text("Fit width") }
                    Box {
                        TextButton(onClick = { menu = true }) { Text("Courses") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            OutlinesBookmarks.forEach { bm ->
                                DropdownMenuItem(
                                    text = { Text(bm.label) },
                                    onClick = {
                                        menu = false
                                        scope.launch { list.scrollToItem(bm.pageIndex) }
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        val activeDoc = doc
        if (activeDoc == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (loadError == null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Loading course outlines PDF…", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    Text(
                        "Couldn’t open the outlines PDF ($loadError). Reinstall the app to restore it.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            return@Scaffold
        }
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                // Takes over only for two fingers, so one-finger scrolling stays native.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } >= 2) {
                                zoom = (zoom * event.calculateZoom()).coerceIn(1f, 3f)
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
        ) {
            val pageWidth = maxWidth * zoom
            Box(Modifier.horizontalScroll(rememberScrollState())) {
                LazyColumn(
                    state = list,
                    modifier = Modifier.width(pageWidth).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(activeDoc.pageCount) { i ->
                        val bitmap by produceState<Bitmap?>(null, i) {
                            value = withContext(Dispatchers.IO) { runCatching { activeDoc.render(i, renderWidth) }.getOrNull() }
                        }
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(595f / 842f).background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            val b = bitmap
                            if (b == null) CircularProgressIndicator()
                            else Image(b.asImageBitmap(), "Outline page ${i + 1}", Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}
