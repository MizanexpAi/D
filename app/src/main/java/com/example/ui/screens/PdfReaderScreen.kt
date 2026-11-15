package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportPdfUri(uri)
        }
    }

    val isAudioPlaying by SoundEngine.isFocusAmbiencePlaying.collectAsStateWithLifecycle()

    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpInput by remember { mutableStateOf("") }
    var showTaskDrawer by remember { mutableStateOf(false) }
    var showDeepFocusAudioModal by remember { mutableStateOf(false) }
    var newTaskTitle by remember { mutableStateOf("") }

    if (showDeepFocusAudioModal) {
        com.example.ui.components.DeepFocusAudioDialog(
            is57mLockActive = is57mLockActive,
            onDismiss = { showDeepFocusAudioModal = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("pdf_reader_screen"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 0. Compact Anime Grimoire Sanctuary Header Banner
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, RoyalViolet.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.anime_grimoire_banner_1794714264098),
                    contentDescription = "Anime Grimoire Archive Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianBlack.copy(alpha = 0.90f),
                                    ObsidianBlack.copy(alpha = 0.65f),
                                    BunkerSurface.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ARCANE GRIMOIRE ARCHIVE",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = FreeCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        Text(
                            text = selectedBook?.title ?: "Astral Study Sanctuary",
                            style = MaterialTheme.typography.titleSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(1.dp, FreeGreen.copy(alpha = 0.6f), RoundedCornerShape(50))
                    ) {
                        Text(
                            text = "${(todayActiveReadingSeconds / 60L)}M EXP",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = FreeGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // 1. Ultra-Compact Top Toolbar: + PDF | Book Chips | Focus Audio | Tasks
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalViolet,
                    contentColor = TerminalWhite
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("btn_upload_pdf")
            ) {
                Icon(
                    imageVector = Icons.Default.FileUpload,
                    contentDescription = "Import PDF",
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "+ PDF",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    softWrap = false,
                    maxLines = 1
                )
            }

            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(books, key = { it.id }) { book ->
                    val isSelected = selectedBook?.id == book.id
                    Surface(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectBook(book) }
                            .testTag("book_chip_${book.id}"),
                        color = if (isSelected) FreeCyan.copy(alpha = 0.18f) else BunkerSurface,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) FreeCyan else BorderHairline,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = if (isSelected) FreeCyan else SteelSlate,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) TerminalWhite else SteelSlate,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Compact Focus Audio Pill (keeps testTag for mini player bar)
            Surface(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showDeepFocusAudioModal = true }
                    .testTag("deep_focus_mini_player_bar"),
                color = if (isAudioPlaying) FreeGreen.copy(alpha = 0.2f) else BunkerSurface,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (isAudioPlaying) FreeGreen else BorderHairline,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Focus Audio",
                        tint = if (isAudioPlaying) FreeGreen else FreeCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isAudioPlaying) "40Hz ON" else "Audio",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAudioPlaying) FreeGreen else TerminalWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            val completedTasks = microTasks.count { it.isCompletedToday }
            Surface(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showTaskDrawer = !showTaskDrawer }
                    .testTag("toggle_micro_tasks_button"),
                color = if (showTaskDrawer) FreeGreen.copy(alpha = 0.2f) else BunkerSurface,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (showTaskDrawer) FreeGreen else BorderHairline,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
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

        // Optional Expandable Study Checklist Drawer
        if (showTaskDrawer) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = BunkerSurface,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 4.dp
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
                            text = "Session Study Checklist",
                            style = MaterialTheme.typography.titleSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { showTaskDrawer = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Tasks",
                                tint = SteelSlate,
                                modifier = Modifier.size(16.dp)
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
                            onValueChange = { newTaskTitle = it },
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
                                    newTaskTitle = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FreeGreen, contentColor = ObsidianBlack),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("btn_add_micro_task")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Task")
                        }
                    }

                    microTasks.take(4).forEach { task ->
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
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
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
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (task.isCompletedToday) SteelSlate else TerminalWhite,
                                        textDecoration = if (task.isCompletedToday) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteMicroTask(task.id) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete Task",
                                        tint = SteelSlate,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Massive Full-Viewport PDF Document Canvas (80%+ of screen height!)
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
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = FreeCyan,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Select a book above or tap '+ PDF' to open your textbook",
                        style = MaterialTheme.typography.titleSmall,
                        color = TerminalWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 3. Compact Single-Row Bottom Reader Controls + Reading Timer
        if (selectedBook != null) {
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
                                    .clickable {
                                        jumpInput = "${selectedBook.currentPage + 1}"
                                        showJumpDialog = true
                                    }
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
                            text = String.format("Read %02d:%02d", todayMin, todaySec),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (is57mLockActive) FreeGreen else SteelSlate,
                            fontWeight = FontWeight.SemiBold,
                            softWrap = false,
                            maxLines = 1
                        )

                        // Zoom Controls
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
