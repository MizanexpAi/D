package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class QuickNoteCategory(
    val label: String,
    val badge: String,
    val placeholder: String
) {
    PDF_NOTE(
        label = "PDF Study Note",
        badge = "📘 Page Note",
        placeholder = "Write key formula, theorem, or page summary..."
    ),
    BRAIN_DUMP(
        label = "Thought Parking",
        badge = "🧠 Brain Dump",
        placeholder = "Park an urgent distracting thought to revisit after lock..."
    ),
    ACTION_TASK(
        label = "Quick Task",
        badge = "⚡ Study Task",
        placeholder = "Add an action step to your study checklist..."
    )
}

data class QuickCaptureNote(
    val id: Long,
    val content: String,
    val category: QuickNoteCategory,
    val bookPageContext: String,
    val timestamp: Long,
    val isSyncedToJournal: Boolean = false
)

object QuickCaptureStore {
    private const val PREFS_NAME = "coramin_quick_capture_prefs"
    private const val KEY_NOTES = "quick_capture_notes_v1"

    fun loadNotes(context: Context): List<QuickCaptureNote> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_NOTES, null)
        if (raw.isNullOrBlank()) {
            val defaults = defaultSeedNotes()
            saveNotes(context, defaults)
            return defaults
        }
        return raw.split("\n---\n").mapNotNull { block ->
            val parts = block.split("|||", limit = 6)
            if (parts.size < 6) return@mapNotNull null
            QuickCaptureNote(
                id = parts[0].toLongOrNull() ?: System.currentTimeMillis(),
                content = parts[1],
                category = runCatching { QuickNoteCategory.valueOf(parts[2]) }
                    .getOrDefault(QuickNoteCategory.PDF_NOTE),
                bookPageContext = parts[3],
                timestamp = parts[4].toLongOrNull() ?: System.currentTimeMillis(),
                isSyncedToJournal = parts[5].toBoolean()
            )
        }
    }

    fun saveNotes(context: Context, notes: List<QuickCaptureNote>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val serialized = notes.joinToString("\n---\n") { note ->
            val safeText = note.content.replace("|||", " ").replace("\n---\n", " ")
            val safeBook = note.bookPageContext.replace("|||", " ")
            "${note.id}|||$safeText|||${note.category.name}|||$safeBook|||${note.timestamp}|||${note.isSyncedToJournal}"
        }
        prefs.edit().putString(KEY_NOTES, serialized).apply()
    }

    private fun defaultSeedNotes(): List<QuickCaptureNote> {
        val now = System.currentTimeMillis()
        return listOf(
            QuickCaptureNote(
                id = now - 3600_000L,
                content = "Key Rule: During the 57m Hard Lock, park any random urge or reminder here instead of switching tabs.",
                category = QuickNoteCategory.BRAIN_DUMP,
                bookPageContext = "Coramin Tactical Manual • Page 1",
                timestamp = now - 3600_000L,
                isSyncedToJournal = false
            ),
            QuickCaptureNote(
                id = now - 1800_000L,
                content = "Reviewspaced repetition interval: Day 1 -> Day 3 -> Day 7 -> Day 14 -> Day 20 Mastery.",
                category = QuickNoteCategory.PDF_NOTE,
                bookPageContext = "Deep Work Architecture • Page 2",
                timestamp = now - 1800_000L,
                isSyncedToJournal = true
            )
        )
    }
}

/**
 * Persistent, floating 'Quick Capture' note-taking overlay that stays accessible on screen
 * during PDF reading or focus sessions so students can capture urgent thoughts, formulas,
 * or tasks without leaving the 57-minute lockdown state.
 */
@Composable
fun QuickCaptureFloatingOverlay(
    currentBookTitle: String?,
    currentBookPage: Int,
    currentBookTotalPages: Int,
    is57mLockActive: Boolean,
    remainingCycleSeconds: Int,
    onAddMicroTask: (String) -> Unit,
    onSyncNoteToJournal: (String) -> Unit,
    onUserStudyActivity: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var notes by remember { mutableStateOf(QuickCaptureStore.loadNotes(context)) }
    var isExpanded by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(QuickNoteCategory.PDF_NOTE) }
    var noteDraft by remember { mutableStateOf("") }
    var selectedFilterCategory by remember { mutableStateOf<QuickNoteCategory?>(null) }

    // Draggable offset for the floating button so it never blocks content
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val bookContextLabel = remember(currentBookTitle, currentBookPage, currentBookTotalPages) {
        if (!currentBookTitle.isNullOrBlank()) {
            "$currentBookTitle • Page ${currentBookPage + 1}/${currentBookTotalPages.coerceAtLeast(1)}"
        } else {
            "Active 57/3 Focus Session"
        }
    }

    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.US) }

    val quickTags = listOf(
        "💡 Key Concept: ",
        "📐 Formula: ",
        "❓ Look Up After Lock: ",
        "🔥 Exam Tip: "
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomEnd
    ) {
        // 1. Compact Corner Quick Capture Icon Button (Positioned above bottom toolbar & draggable so it never covers controls)
        if (!isExpanded) {
            Surface(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .padding(end = 12.dp, bottom = 62.dp)
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    }
                    .clickable {
                        onUserStudyActivity()
                        isExpanded = true
                    }
                    .testTag("fab_quick_capture_overlay"),
                color = ObsidianBlack,
                shape = CircleShape,
                shadowElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    RoyalViolet.copy(alpha = 0.9f),
                                    FreeCyan.copy(alpha = 0.8f)
                                )
                            )
                        )
                        .border(1.5.dp, FreeCyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = "Quick Capture Note",
                        tint = TerminalWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. Expanded Floating Quick Capture Overlay Panel
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.62f))
                    .clickable { isExpanded = false }
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) { }
                        .testTag("quick_capture_overlay_panel"),
                    color = BunkerSurface,
                    shape = RoundedCornerShape(26.dp),
                    shadowElevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        RoyalViolet.copy(alpha = 0.18f),
                                        BunkerSurface,
                                        ObsidianBlack
                                    )
                                )
                            )
                            .border(1.5.dp, FreeCyan.copy(alpha = 0.6f), RoundedCornerShape(26.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Header: Title + Lockdown Safe Badge + Minimize Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FreeCyan.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = null,
                                        tint = FreeCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Quick Capture Scratchpad",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TerminalWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            color = FreeGreen.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = if (is57mLockActive) "Lockdown Safe" else "Break Window",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FreeGreen,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Auto-tagged: $bookContextLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreeCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(
                                onClick = { isExpanded = false },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(ElevatedBunker)
                                    .testTag("btn_close_quick_capture")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Minimize Quick Capture",
                                    tint = TerminalWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Category Selector Pills (PDF Study Note / Brain Dump / Quick Task)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickNoteCategory.entries.forEach { cat ->
                                val selected = selectedCategory == cat
                                val catColor = when (cat) {
                                    QuickNoteCategory.PDF_NOTE -> FreeCyan
                                    QuickNoteCategory.BRAIN_DUMP -> WarningAmber
                                    QuickNoteCategory.ACTION_TASK -> FreeGreen
                                }

                                Surface(
                                    color = if (selected) catColor.copy(alpha = 0.2f) else ElevatedBunker.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) catColor else BorderHairline,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedCategory = cat }
                                        .testTag("quick_note_cat_${cat.name}")
                                ) {
                                    Text(
                                        text = cat.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) TerminalWhite else SteelSlate,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        // 1-Tap Quick Prefix Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickTags.forEach { tagPrefix ->
                                Surface(
                                    color = ObsidianBlack.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .border(1.dp, BorderHairline, RoundedCornerShape(50))
                                        .clickable {
                                            if (!noteDraft.startsWith(tagPrefix)) {
                                                noteDraft = "$tagPrefix$noteDraft"
                                            }
                                            onUserStudyActivity()
                                        }
                                ) {
                                    Text(
                                        text = tagPrefix.trim(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelSlate,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Input Field + Save Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = noteDraft,
                                onValueChange = {
                                    noteDraft = it
                                    onUserStudyActivity()
                                },
                                placeholder = {
                                    Text(
                                        text = selectedCategory.placeholder,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                maxLines = 3,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_quick_capture_note")
                            )

                            Button(
                                onClick = {
                                    val trimmed = noteDraft.trim()
                                    if (trimmed.isNotEmpty()) {
                                        val newNote = QuickCaptureNote(
                                            id = System.currentTimeMillis(),
                                            content = trimmed,
                                            category = selectedCategory,
                                            bookPageContext = bookContextLabel,
                                            timestamp = System.currentTimeMillis(),
                                            isSyncedToJournal = selectedCategory == QuickNoteCategory.PDF_NOTE
                                        )
                                        val updated = listOf(newNote) + notes
                                        notes = updated
                                        QuickCaptureStore.saveNotes(context, updated)

                                        if (selectedCategory == QuickNoteCategory.ACTION_TASK) {
                                            onAddMicroTask(trimmed)
                                        } else if (selectedCategory == QuickNoteCategory.PDF_NOTE) {
                                            onSyncNoteToJournal("[$bookContextLabel] $trimmed")
                                        }

                                        noteDraft = ""
                                        onUserStudyActivity()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FreeCyan,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                modifier = Modifier.testTag("btn_save_quick_capture")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Send,
                                    contentDescription = "Save Quick Note",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Filter Tabs for Saved Notes
                        val filteredNotes = remember(notes, selectedFilterCategory) {
                            if (selectedFilterCategory == null) notes
                            else notes.filter { it.category == selectedFilterCategory }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Captured Notes (${filteredNotes.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChipPill(
                                    label = "All",
                                    selected = selectedFilterCategory == null,
                                    onClick = { selectedFilterCategory = null }
                                )
                                QuickNoteCategory.entries.forEach { cat ->
                                    FilterChipPill(
                                        label = cat.badge.substringAfter(" "),
                                        selected = selectedFilterCategory == cat,
                                        onClick = { selectedFilterCategory = cat }
                                    )
                                }
                            }
                        }

                        // Saved Notes List
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 210.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredNotes, key = { it.id }) { note ->
                                val badgeColor = when (note.category) {
                                    QuickNoteCategory.PDF_NOTE -> FreeCyan
                                    QuickNoteCategory.BRAIN_DUMP -> WarningAmber
                                    QuickNoteCategory.ACTION_TASK -> FreeGreen
                                }

                                Surface(
                                    color = ObsidianBlack.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_note_item_${note.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                1.dp,
                                                badgeColor.copy(alpha = 0.3f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    color = badgeColor.copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Text(
                                                        text = note.category.badge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = badgeColor,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.sp,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "${note.bookPageContext} • ${timeFormat.format(Date(note.timestamp))}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SteelSlate,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (!note.isSyncedToJournal) {
                                                    IconButton(
                                                        onClick = {
                                                            onSyncNoteToJournal("[${note.bookPageContext}] ${note.content}")
                                                            val updated = notes.map {
                                                                if (it.id == note.id) it.copy(isSyncedToJournal = true) else it
                                                            }
                                                            notes = updated
                                                            QuickCaptureStore.saveNotes(context, updated)
                                                        },
                                                        modifier = Modifier.size(26.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.BookmarkAdded,
                                                            contentDescription = "Save to Study Journal",
                                                            tint = FreeGreen,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val updated = notes.filterNot { it.id == note.id }
                                                        notes = updated
                                                        QuickCaptureStore.saveNotes(context, updated)
                                                    },
                                                    modifier = Modifier.size(26.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.DeleteOutline,
                                                        contentDescription = "Delete Note",
                                                        tint = SteelSlate,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = note.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TerminalWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) FreeCyan.copy(alpha = 0.2f) else ElevatedBunker,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) FreeCyan else SteelSlate,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
