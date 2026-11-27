package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.SoundEngine
import com.example.data.MicroTaskEntity
import com.example.data.PdfBookEntity
import com.example.ui.components.AnimeArtActionButton
import com.example.ui.components.AnimeEmblemType
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun PdfReaderScreen(
    books: List<PdfBookEntity>,
    selectedBook: PdfBookEntity?,
    renderedBitmap: Bitmap?,
    isRendering: Boolean,
    is57mLockActive: Boolean,
    todayActiveReadingSeconds: Long,
    microTasks: List<MicroTaskEntity>,
    onSelectBook: (PdfBookEntity) -> Unit,
    onImportPdfUri: (Uri) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onToggleMicroTask: (MicroTaskEntity) -> Unit,
    onAddMicroTask: (String) -> Unit,
    onDeleteMicroTask: (Long) -> Unit
) {
    // Default false = Clean Option-Based Library Hub (PDF Viewer opens ONLY when user taps a PDF!)
    var isPdfViewerOpen by rememberSaveable { mutableStateOf(false) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportPdfUri(uri)
            isPdfViewerOpen = true
        }
    }

    val isAudioPlaying by SoundEngine.isFocusAmbiencePlaying.collectAsStateWithLifecycle()

    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpInput by remember { mutableStateOf("") }
    var showTaskDrawer by remember { mutableStateOf(false) }
    var showDeepFocusAudioModal by remember { mutableStateOf(false) }
    var newTaskTitle by remember { mutableStateOf("") }

    // Pressing Android Back while reading a PDF returns cleanly to the PDF Options Hub
    BackHandler(enabled = isPdfViewerOpen) {
        SoundEngine.playAnimeTap()
        isPdfViewerOpen = false
    }

    if (showDeepFocusAudioModal) {
        com.example.ui.components.DeepFocusAudioDialog(
            is57mLockActive = is57mLockActive,
            onDismiss = { showDeepFocusAudioModal = false }
        )
    }

    Crossfade(
        targetState = isPdfViewerOpen && selectedBook != null,
        animationSpec = tween(durationMillis = 200),
        label = "PdfHubVsViewerTransition",
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .testTag("pdf_reader_screen")
    ) { viewerActive ->
        if (viewerActive && selectedBook != null) {
            PdfDocumentViewerWindow(
                selectedBook = selectedBook,
                renderedBitmap = renderedBitmap,
                isRendering = isRendering,
                is57mLockActive = is57mLockActive,
                todayActiveReadingSeconds = todayActiveReadingSeconds,
                isAudioPlaying = isAudioPlaying,
                microTasks = microTasks,
                showTaskDrawer = showTaskDrawer,
                newTaskTitle = newTaskTitle,
                onNewTaskTitleChange = { newTaskTitle = it },
                onToggleTaskDrawer = { showTaskDrawer = !showTaskDrawer },
                onOpenAudioModal = { showDeepFocusAudioModal = true },
                onCloseViewer = {
                    SoundEngine.playAnimeTap()
                    isPdfViewerOpen = false
                },
                onPrevPage = onPrevPage,
                onNextPage = onNextPage,
                onRequestJump = {
                    jumpInput = "${selectedBook.currentPage + 1}"
                    showJumpDialog = true
                },
                onZoomIn = onZoomIn,
                onZoomOut = onZoomOut,
                onToggleMicroTask = onToggleMicroTask,
                onAddMicroTask = { title ->
                    onAddMicroTask(title)
                    newTaskTitle = ""
                },
                onDeleteMicroTask = onDeleteMicroTask
            )
        } else {
            PdfLibraryHubView(
                books = books,
                selectedBook = selectedBook,
                todayActiveReadingSeconds = todayActiveReadingSeconds,
                isAudioPlaying = isAudioPlaying,
                microTasks = microTasks,
                newTaskTitle = newTaskTitle,
                onNewTaskTitleChange = { newTaskTitle = it },
                onOpenBook = { book ->
                    SoundEngine.playAnimeTap()
                    onSelectBook(book)
                    isPdfViewerOpen = true
                },
                onImportPdf = {
                    SoundEngine.playAnimeTap()
                    pdfPickerLauncher.launch(arrayOf("application/pdf"))
                },
                onOpenAudioModal = {
                    SoundEngine.playAnimeTap()
                    showDeepFocusAudioModal = true
                },
                onToggleMicroTask = onToggleMicroTask,
                onAddMicroTask = { title ->
                    onAddMicroTask(title)
                    newTaskTitle = ""
                },
                onDeleteMicroTask = onDeleteMicroTask
            )
        }
    }

    if (showJumpDialog && selectedBook != null) {
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            containerColor = BunkerSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Go to Page (1 - ${selectedBook.totalPages})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = jumpInput,
                    onValueChange = { jumpInput = it.filter { ch -> ch.isDigit() } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Page Number") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = (jumpInput.toIntOrNull() ?: 1) - 1
                        onJumpToPage(target)
                        showJumpDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FreeCyan, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Go", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("Cancel", color = SteelSlate)
                }
            }
        )
    }
}

/**
 * Clean Option-Based Reader Library Hub:
 * Keeps the screen spacious and distraction-free until you tap a PDF book to open the Reader Window.
 */
@Composable
private fun PdfLibraryHubView(
    books: List<PdfBookEntity>,
    selectedBook: PdfBookEntity?,
    todayActiveReadingSeconds: Long,
    isAudioPlaying: Boolean,
    microTasks: List<MicroTaskEntity>,
    newTaskTitle: String,
    onNewTaskTitleChange: (String) -> Unit,
    onOpenBook: (PdfBookEntity) -> Unit,
    onImportPdf: () -> Unit,
    onOpenAudioModal: () -> Unit,
    onToggleMicroTask: (MicroTaskEntity) -> Unit,
    onAddMicroTask: (String) -> Unit,
    onDeleteMicroTask: (Long) -> Unit
) {
    val completedTasks = microTasks.count { it.isCompletedToday }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("pdf_library_hub"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Grimoire Archive Header Banner
        val bannerShape = RoundedCornerShape(16.dp)
        Surface(
            color = Color.Transparent,
            shape = bannerShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(bannerShape)
                .border(1.2.dp, RoyalViolet, bannerShape)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.anime_grimoire_banner_1794714264098),
                    contentDescription = "Study Archive Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianBlack.copy(alpha = 0.88f),
                                    ObsidianBlack.copy(alpha = 0.56f),
                                    BunkerSurface.copy(alpha = 0.86f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "STUDY READER LIBRARY",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = WarningAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "${books.size} PDFs Ready • Tap any PDF to open",
                            style = MaterialTheme.typography.titleSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(1.dp, FreeGreen, RoundedCornerShape(50))
                    ) {
                        Text(
                            text = "${todayActiveReadingSeconds / 60L}m Read",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = FreeGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // 2. Quick Action Options Row (+ Import PDF  |  Focus Audio 40Hz)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimeArtActionButton(
                title = "+ Import PDF",
                artRes = R.drawable.anime_grimoire_banner_1794714264098,
                accentColor = RoyalViolet,
                emblem = AnimeEmblemType.GRIMOIRE_RUNE,
                height = 46.dp,
                onClick = onImportPdf,
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("btn_upload_pdf")
            )

            Surface(
                modifier = Modifier
                    .weight(0.9f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenAudioModal)
                    .testTag("deep_focus_mini_player_bar"),
                color = if (isAudioPlaying) FreeGreen.copy(alpha = 0.18f) else BunkerSurface,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            1.1.dp,
                            if (isAudioPlaying) FreeGreen else BorderHairline,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Focus Audio",
                        tint = if (isAudioPlaying) FreeGreen else FreeCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isAudioPlaying) "40Hz ON" else "Focus Audio",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isAudioPlaying) FreeGreen else TerminalWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // 3. Resume Last Opened PDF Card (Quick 1-Tap Entry into PDF Window)
        if (selectedBook != null) {
            val pct = (((selectedBook.currentPage + 1).toFloat() / selectedBook.totalPages.coerceAtLeast(1)) * 100f)
                .toInt()
                .coerceIn(0, 100)
            Surface(
                color = BunkerSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.3.dp, FreeCyan.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    .clickable { onOpenBook(selectedBook) }
                    .testTag("card_resume_selected_pdf")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(FreeCyan.copy(alpha = 0.16f))
                                    .border(1.dp, FreeCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = "PDF Book",
                                    tint = FreeCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CONTINUE READING",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = FreeCyan,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = selectedBook.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Page ${selectedBook.currentPage + 1} / ${selectedBook.totalPages} ($pct%)",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = SteelSlate,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Surface(
                            color = FreeCyan,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Open PDF",
                                    tint = ObsidianBlack,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Open PDF",
                                    color = ObsidianBlack,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = FreeCyan,
                        trackColor = ElevatedBunker
                    )
                }
            }
        }

        // 4. All PDF Books Option List
        Text(
            text = "PDF BOOKS & SHELF (${books.size})",
            fontFamily = JetBrainsMonoFontFamily,
            color = FreeCyan,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )

        if (books.isEmpty()) {
            Surface(
                color = BunkerSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = FreeCyan,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "No PDF imported yet — tap '+ Import PDF' above",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TerminalWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                books.forEach { book ->
                    val isCurrent = selectedBook?.id == book.id
                    val progressFrac = ((book.currentPage + 1).toFloat() / book.totalPages.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Surface(
                        color = if (isCurrent) ElevatedBunker else BunkerSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = 1.dp,
                                color = if (isCurrent) FreeCyan.copy(alpha = 0.6f) else BorderHairline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onOpenBook(book) }
                            .testTag("book_chip_${book.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCurrent) FreeCyan.copy(alpha = 0.16f) else ObsidianBlack.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = if (isCurrent) FreeCyan else SteelSlate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Page ${book.currentPage + 1}/${book.totalPages}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = SteelSlate,
                                        fontSize = 10.5.sp
                                    )
                                    LinearProgressIndicator(
                                        progress = { progressFrac },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = if (isCurrent) FreeCyan else FreeGreen,
                                        trackColor = ObsidianBlack
                                    )
                                }
                            }
                            Surface(
                                color = FreeCyan.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.border(1.dp, FreeCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                            ) {
                                Text(
                                    text = "Open",
                                    color = FreeCyan,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Today's Study Checklist (Always cleanly visible on the Reader Hub!)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BunkerSurface,
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, FreeGreen.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✅ Session Study Checklist",
                        style = MaterialTheme.typography.titleSmall,
                        color = TerminalWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        color = FreeGreen.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("toggle_micro_tasks_button")
                    ) {
                        Text(
                            text = "$completedTasks/${microTasks.size} Done",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = FreeGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTaskTitle,
                        onValueChange = onNewTaskTitleChange,
                        placeholder = { Text("Add a chapter or study goal...", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_micro_task")
                    )
                    Button(
                        onClick = {
                            if (newTaskTitle.isNotBlank()) {
                                onAddMicroTask(newTaskTitle)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FreeGreen, contentColor = ObsidianBlack),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("btn_add_micro_task")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Task")
                    }
                }

                microTasks.forEach { task ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleMicroTask(task) }
                            .testTag("micro_task_item_${task.id}"),
                        color = ElevatedBunker.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (task.isCompletedToday) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = "Toggle Task",
                                    tint = if (task.isCompletedToday) FreeGreen else SteelSlate,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (task.isCompletedToday) SteelSlate else TerminalWhite,
                                    textDecoration = if (task.isCompletedToday) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteMicroTask(task.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Task",
                                    tint = SteelSlate,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Extra bottom breathing room for floating quick capture pill
        Spacer(modifier = Modifier.height(64.dp))
    }
}

/**
 * Full-Viewport On-Demand PDF Reader Window:
 * Opens ONLY when the user explicitly taps a PDF from the Reader Library Hub.
 */
@Composable
private fun PdfDocumentViewerWindow(
    selectedBook: PdfBookEntity,
    renderedBitmap: Bitmap?,
    isRendering: Boolean,
    is57mLockActive: Boolean,
    todayActiveReadingSeconds: Long,
    isAudioPlaying: Boolean,
    microTasks: List<MicroTaskEntity>,
    showTaskDrawer: Boolean,
    newTaskTitle: String,
    onNewTaskTitleChange: (String) -> Unit,
    onToggleTaskDrawer: () -> Unit,
    onOpenAudioModal: () -> Unit,
    onCloseViewer: () -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onRequestJump: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onToggleMicroTask: (MicroTaskEntity) -> Unit,
    onAddMicroTask: (String) -> Unit,
    onDeleteMicroTask: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("pdf_document_viewer_window"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Clean PDF Viewer Top Bar: [← Back] [Book Title] [Audio] [Tasks]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = ElevatedBunker,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, FreeCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onCloseViewer)
                    .testTag("btn_pdf_back_to_library")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to PDF Library",
                        tint = FreeCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Books",
                        style = MaterialTheme.typography.labelSmall,
                        color = FreeCyan,
                        fontWeight = FontWeight.ExtraBold,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            Text(
                text = selectedBook.title,
                style = MaterialTheme.typography.titleSmall,
                color = TerminalWhite,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Surface(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenAudioModal)
                    .testTag("deep_focus_mini_player_bar"),
                color = if (isAudioPlaying) FreeGreen.copy(alpha = 0.2f) else BunkerSurface,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .border(1.dp, if (isAudioPlaying) FreeGreen else BorderHairline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Focus Audio",
                        tint = if (isAudioPlaying) FreeGreen else FreeCyan,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            val completedTasks = microTasks.count { it.isCompletedToday }
            Surface(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleTaskDrawer)
                    .testTag("toggle_micro_tasks_button"),
                color = if (showTaskDrawer) FreeGreen.copy(alpha = 0.2f) else BunkerSurface,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .border(1.dp, if (showTaskDrawer) FreeGreen else BorderHairline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Tasks",
                        tint = FreeGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "$completedTasks/${microTasks.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }

        // Optional Expandable Checklist Drawer inside PDF Viewer
        if (showTaskDrawer) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = BunkerSurface,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FreeGreen.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick Study Checklist",
                            style = MaterialTheme.typography.labelLarge,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = onToggleTaskDrawer, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = SteelSlate, modifier = Modifier.size(16.dp))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newTaskTitle,
                            onValueChange = onNewTaskTitleChange,
                            placeholder = { Text("Add study goal...", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { if (newTaskTitle.isNotBlank()) onAddMicroTask(newTaskTitle) },
                            colors = ButtonDefaults.buttonColors(containerColor = FreeGreen, contentColor = ObsidianBlack),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add")
                        }
                    }
                    microTasks.take(3).forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleMicroTask(task) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (task.isCompletedToday) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = "Toggle",
                                    tint = if (task.isCompletedToday) FreeGreen else SteelSlate,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (task.isCompletedToday) SteelSlate else TerminalWhite,
                                    textDecoration = if (task.isCompletedToday) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteMicroTask(task.id) }, modifier = Modifier.size(22.dp)) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = SteelSlate, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // 2. Full-Viewport PDF Page Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BunkerSurface)
                .border(1.dp, BorderHairline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .testTag("pdf_canvas_container"),
            contentAlignment = Alignment.Center
        ) {
            if (isRendering) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = FreeCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Rendering crisp textbook page...",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelSlate
                    )
                }
            } else if (renderedBitmap != null) {
                val vScroll = rememberScrollState()
                val hScroll = rememberScrollState()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(vScroll)
                        .horizontalScroll(hScroll)
                        .padding(6.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Image(
                        bitmap = renderedBitmap.asImageBitmap(),
                        contentDescription = "PDF Page Render",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
            } else {
                Text(
                    text = "Unable to render PDF page",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelSlate
                )
            }
        }

        // 3. Compact Bottom Reader Controls Bar
        val todayMin = todayActiveReadingSeconds / 60
        val todaySec = todayActiveReadingSeconds % 60
        val readingProgress = ((selectedBook.currentPage + 1).toFloat() / selectedBook.totalPages.coerceAtLeast(1)).coerceIn(0f, 1f)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BunkerSurface,
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderHairline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                LinearProgressIndicator(
                    progress = { readingProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50)),
                    color = FreeCyan,
                    trackColor = ElevatedBunker
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPrevPage,
                            enabled = selectedBook.currentPage > 0,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("btn_pdf_prev_page")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous Page",
                                tint = if (selectedBook.currentPage > 0) TerminalWhite else SteelSlate
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onRequestJump)
                                .testTag("btn_pdf_jump_page"),
                            color = ElevatedBunker,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Page ${selectedBook.currentPage + 1} / ${selectedBook.totalPages}",
                                style = MaterialTheme.typography.labelMedium,
                                color = FreeCyan,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        IconButton(
                            onClick = onNextPage,
                            enabled = selectedBook.currentPage < selectedBook.totalPages - 1,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("btn_pdf_next_page")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next Page",
                                tint = if (selectedBook.currentPage < selectedBook.totalPages - 1) TerminalWhite else SteelSlate
                            )
                        }
                    }

                    Text(
                        text = String.format(Locale.US, "Read %02d:%02d", todayMin, todaySec),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (is57mLockActive) FreeGreen else SteelSlate,
                        fontWeight = FontWeight.SemiBold,
                        softWrap = false,
                        maxLines = 1
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onZoomOut,
                            enabled = selectedBook.zoomPercent > 80,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("btn_pdf_zoom_out")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomOut,
                                contentDescription = "Zoom Out",
                                tint = if (selectedBook.zoomPercent > 80) TerminalWhite else SteelSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "${selectedBook.zoomPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold,
                            softWrap = false,
                            maxLines = 1
                        )
                        IconButton(
                            onClick = onZoomIn,
                            enabled = selectedBook.zoomPercent < 220,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("btn_pdf_zoom_in")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomIn,
                                contentDescription = "Zoom In",
                                tint = if (selectedBook.zoomPercent < 220) TerminalWhite else SteelSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
