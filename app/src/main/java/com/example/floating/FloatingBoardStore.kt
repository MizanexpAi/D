package com.example.floating

import android.content.Context
import com.example.data.CoraminDatabase
import com.example.data.MicroTaskEntity
import com.example.service.CoraminFocusAccessibilityService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import java.util.UUID

enum class FloatingCardType(val badgeLabel: String, val defaultAccentHex: Int) {
    NIGHT_TASK("🌙 NIGHT", 0xFF00F59B.toInt()),
    STUDY_SCHEDULE("📅 STUDY", 0xFF00E5FF.toInt()),
    QUICK_TASK("⚡ FOCUS", 0xFFFFC700.toInt())
}

enum class FloatingClockStatus {
    UNTIMED,
    UPCOMING,
    RUNNING_CALM,
    RUNNING_WARNING,
    RUNNING_URGENT,
    OVERDUE
}

data class FloatingClockSnapshot(
    val remainingFraction: Float, // 1.0f -> 0.0f depleting circular sweep
    val compactText: String,      // Inside 68dp app-icon clock e.g. "2h 15m", "42m", "04:19", "TIME UP"
    val detailText: String,       // Inside expanded popup e.g. "1h 45m left • Ends 12:50 PM"
    val status: FloatingClockStatus
)

data class FloatingCardItem(
    val id: String,
    val title: String,
    val timeLabel: String = "",
    val startMinuteOfDay: Int = -1, // 0..1439, -1 if untimed
    val endMinuteOfDay: Int = -1,   // 0..1439, -1 if untimed
    val type: FloatingCardType = FloatingCardType.NIGHT_TASK,
    val accentHex: Int = type.defaultAccentHex,
    val isCompleted: Boolean = false,
    val completedEpochDay: Long = -1L,
    val isPinnedToFloat: Boolean = true,
    val isExpanded: Boolean = false, // Default false = compact App-Icon sized transparent clock!
    val posX: Int = -1,
    val posY: Int = -1,
    val scheduleSlotKey: String? = null,
    val linkedMicroTaskId: Long? = null,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    fun hasTimerWindow(): Boolean = startMinuteOfDay in 0..1439 && endMinuteOfDay in 0..1439 && startMinuteOfDay != endMinuteOfDay

    fun displayWindowLabel(): String {
        return if (hasTimerWindow()) {
            CoraminFocusAccessibilityService.formatMinuteWindow12h(startMinuteOfDay, endMinuteOfDay)
        } else {
            timeLabel
        }
    }
}

object FloatingBoardStore {
    private const val PREFS_NAME = "coramin_os_prefs"
    private const val KEY_FLOATING_ITEMS_JSON = "floating_board_items_v1_json"
    private const val KEY_INCLUDE_STUDY_SCHEDULE = "floating_board_include_schedule"
    private const val KEY_DELETED_SCHEDULE_SLOTS = "floating_board_deleted_sched_slots"
    private const val KEY_BOARD_ACTIVE = "floating_board_is_active"
    private const val KEY_LAST_DAILY_SYNC_EPOCH = "floating_board_last_sync_epoch"
    private const val KEY_GLASS_OPACITY_PERCENT = "floating_board_glass_opacity_pct"

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _items = MutableStateFlow<List<FloatingCardItem>>(emptyList())
    val items: StateFlow<List<FloatingCardItem>> = _items.asStateFlow()

    private val _isBoardActive = MutableStateFlow(false)
    val isBoardActive: StateFlow<Boolean> = _isBoardActive.asStateFlow()

    private val _includeStudySchedule = MutableStateFlow(true)
    val includeStudySchedule: StateFlow<Boolean> = _includeStudySchedule.asStateFlow()

    // Default 42% translucent glass so wallpaper / PDF subtly shows through like a transparent watch
    private val _glassOpacityPercent = MutableStateFlow(42)
    val glassOpacityPercent: StateFlow<Int> = _glassOpacityPercent.asStateFlow()

    /**
     * Pure countdown clock math for a floating session window [startMinuteOfDay .. endMinuteOfDay].
     * Computes exact depleting circular progress (1.0f -> 0.0f) and psychological urgency status.
     */
    fun computeSessionClockSnapshot(
        item: FloatingCardItem,
        nowSecondsOfDay: Int = run {
            val t = LocalTime.now()
            t.hour * 3600 + t.minute * 60 + t.second
        }
    ): FloatingClockSnapshot {
        if (!item.hasTimerWindow()) {
            val routineBadge = formatRoutineBadgeForClock(item.title)
            val shortLabel = routineBadge.ifBlank { item.timeLabel.ifBlank { "TASK" } }
            return FloatingClockSnapshot(
                remainingFraction = 1f,
                compactText = shortLabel,
                detailText = if (item.timeLabel.isNotBlank()) item.timeLabel else "Tap ✓ Done when finished",
                status = FloatingClockStatus.UNTIMED
            )
        }

        val normalizedNowSec = Math.floorMod(nowSecondsOfDay, 86400)
        val startSec = item.startMinuteOfDay * 60
        val endSec = item.endMinuteOfDay * 60
        val isOvernight = endSec < startSec
        val totalDurationSec = if (!isOvernight) {
            (endSec - startSec).coerceAtLeast(60)
        } else {
            ((86400 - startSec) + endSec).coerceAtLeast(60)
        }

        val isInside = if (!isOvernight) {
            normalizedNowSec in startSec until endSec
        } else {
            normalizedNowSec >= startSec || normalizedNowSec < endSec
        }

        if (isInside) {
            val elapsedSec = if (!isOvernight) {
                (normalizedNowSec - startSec).coerceAtLeast(0)
            } else if (normalizedNowSec >= startSec) {
                normalizedNowSec - startSec
            } else {
                (86400 - startSec) + normalizedNowSec
            }
            val remainingSec = (totalDurationSec - elapsedSec).coerceAtLeast(0)
            val fraction = (remainingSec.toFloat() / totalDurationSec.toFloat()).coerceIn(0f, 1f)
            val status = when {
                fraction <= 0.15f || remainingSec <= 300 -> FloatingClockStatus.RUNNING_URGENT
                fraction <= 0.40f -> FloatingClockStatus.RUNNING_WARNING
                else -> FloatingClockStatus.RUNNING_CALM
            }
            val endLabel = CoraminFocusAccessibilityService.formatMinuteOfDay12h(item.endMinuteOfDay)
            return FloatingClockSnapshot(
                remainingFraction = fraction,
                compactText = formatCompactRemaining(remainingSec),
                detailText = "${formatCompactRemaining(remainingSec)} left • Ends $endLabel",
                status = status
            )
        }

        // Not inside: determine if upcoming later today or already passed (overdue)
        val isOverdue = if (!isOvernight) {
            normalizedNowSec >= endSec
        } else {
            // For overnight (e.g. 22:00 - 02:00), after 02:00 until 4h later is overdue, otherwise upcoming tonight
            normalizedNowSec in endSec until (endSec + 4 * 3600).coerceAtMost(startSec)
        }

        return if (isOverdue) {
            val endLabel = CoraminFocusAccessibilityService.formatMinuteOfDay12h(item.endMinuteOfDay)
            FloatingClockSnapshot(
                remainingFraction = 0.04f,
                compactText = "TIME UP",
                detailText = "Ended at $endLabel • Finish & tap ✓ Done!",
                status = FloatingClockStatus.OVERDUE
            )
        } else {
            val untilStartSec = if (startSec > normalizedNowSec) {
                startSec - normalizedNowSec
            } else {
                (86400 - normalizedNowSec) + startSec
            }
            val startLabel = CoraminFocusAccessibilityService.formatMinuteOfDay12h(item.startMinuteOfDay)
            val routineBadge = formatRoutineBadgeForClock(item.title)
            FloatingClockSnapshot(
                remainingFraction = 1f,
                compactText = if (routineBadge.isNotBlank()) routineBadge else formatClockShort24or12(item.startMinuteOfDay),
                detailText = "Starts $startLabel (in ${formatCompactRemaining(untilStartSec)})",
                status = FloatingClockStatus.UPCOMING
            )
        }
    }

    private fun formatRoutineBadgeForClock(rawTitle: String): String {
        val clean = rawTitle.trim().replace(Regex("\\s+"), " ")
        if (clean.isBlank()) return ""
        return if (clean.length <= 18) clean else clean.take(17).trimEnd() + "…"
    }

    private fun formatCompactRemaining(remainingSec: Int): String {
        val safe = remainingSec.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return when {
            hrs >= 1 -> "${hrs}h ${mins}m"
            mins >= 10 -> "${mins}m"
            else -> String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatClockShort24or12(minuteOfDay: Int): String {
        val safe = minuteOfDay.coerceIn(0, 1439)
        val h24 = safe / 60
        val m = safe % 60
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        val suffix = if (h24 < 12) "a" else "p"
        return String.format(Locale.US, "%d:%02d%s", h12, m, suffix)
    }

    @Synchronized
    fun ensureLoaded(context: Context): List<FloatingCardItem> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val includeSched = prefs.getBoolean(KEY_INCLUDE_STUDY_SCHEDULE, true)
        _includeStudySchedule.value = includeSched
        _isBoardActive.value = prefs.getBoolean(KEY_BOARD_ACTIVE, false)
        _glassOpacityPercent.value = prefs.getInt(KEY_GLASS_OPACITY_PERCENT, 42).coerceIn(22, 88)

        val rawJson = prefs.getString(KEY_FLOATING_ITEMS_JSON, null)
        val parsed = deserializeItems(rawJson).toMutableList()
        val today = LocalDate.now().toEpochDay()
        val lastSyncDay = prefs.getLong(KEY_LAST_DAILY_SYNC_EPOCH, -1L)

        var mutated = false

        // On a new calendar day, reset Study Schedule floating clocks fresh for today
        if (lastSyncDay != today) {
            for (i in parsed.indices) {
                val item = parsed[i]
                if (item.type == FloatingCardType.STUDY_SCHEDULE &&
                    item.isCompleted &&
                    item.completedEpochDay < today
                ) {
                    parsed[i] = item.copy(isCompleted = false, completedEpochDay = -1L, isExpanded = false)
                    mutated = true
                }
            }
            prefs.edit().putLong(KEY_LAST_DAILY_SYNC_EPOCH, today).apply()
        }

        if (includeSched) {
            if (mergeStudyScheduleSlots(prefs, parsed)) {
                mutated = true
            }
        } else {
            val removed = parsed.removeAll { it.type == FloatingCardType.STUDY_SCHEDULE }
            if (removed) mutated = true
        }

        if (mutated) {
            persistLocked(prefs, parsed)
        }
        _items.value = parsed.toList()
        return parsed
    }

    fun getActiveFloatingItems(context: Context): List<FloatingCardItem> {
        return ensureLoaded(context).filter { !it.isCompleted && it.isPinnedToFloat }
    }

    @Synchronized
    fun setBoardActiveFlag(context: Context, active: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_BOARD_ACTIVE, active).apply()
        _isBoardActive.value = active
    }

    @Synchronized
    fun setGlassOpacityPercent(context: Context, percent: Int) {
        val clamped = percent.coerceIn(22, 88)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_GLASS_OPACITY_PERCENT, clamped).apply()
        _glassOpacityPercent.value = clamped
    }

    @Synchronized
    fun setIncludeStudySchedule(context: Context, include: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit().putBoolean(KEY_INCLUDE_STUDY_SCHEDULE, include)
        if (include) {
            // Re-enabling Study Schedule restores any previously deleted schedule slots cleanly
            editor.remove(KEY_DELETED_SCHEDULE_SLOTS)
        }
        editor.apply()
        _includeStudySchedule.value = include
        ensureLoaded(context)
    }

    @Synchronized
    fun addFloatingTask(
        context: Context,
        title: String,
        timeLabel: String = "",
        startMinuteOfDay: Int = -1,
        endMinuteOfDay: Int = -1,
        type: FloatingCardType = FloatingCardType.NIGHT_TASK,
        accentHex: Int = type.defaultAccentHex,
        linkedMicroTaskId: Long? = null
    ): FloatingCardItem? {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return null

        val list = ensureLoaded(context).toMutableList()
        if (linkedMicroTaskId != null) {
            val existing = list.firstOrNull { it.linkedMicroTaskId == linkedMicroTaskId }
            if (existing != null) {
                val updated = existing.copy(isCompleted = false, isPinnedToFloat = true, title = cleanTitle)
                list[list.indexOf(existing)] = updated
                saveList(context, list)
                return updated
            }
        }

        val resolvedLabel = if (startMinuteOfDay in 0..1439 && endMinuteOfDay in 0..1439 && startMinuteOfDay != endMinuteOfDay) {
            CoraminFocusAccessibilityService.formatMinuteWindow12h(startMinuteOfDay, endMinuteOfDay)
        } else {
            timeLabel.trim()
        }

        val item = FloatingCardItem(
            id = "ft_${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            timeLabel = resolvedLabel,
            startMinuteOfDay = startMinuteOfDay,
            endMinuteOfDay = endMinuteOfDay,
            type = type,
            accentHex = accentHex,
            isCompleted = false,
            isPinnedToFloat = true,
            isExpanded = false,
            linkedMicroTaskId = linkedMicroTaskId
        )
        list.add(0, item)
        if (type != FloatingCardType.STUDY_SCHEDULE && item.hasTimerWindow()) {
            applyRoutineTitleToMatchingSlotLocked(context, list, cleanTitle, startMinuteOfDay, endMinuteOfDay)
        }
        saveList(context, list)
        return item
    }

    @Synchronized
    fun updateFloatingTask(
        context: Context,
        itemId: String,
        newTitle: String,
        newStartMinuteOfDay: Int,
        newEndMinuteOfDay: Int,
        newAccentHex: Int
    ): FloatingCardItem? {
        val cleanTitle = newTitle.trim()
        if (cleanTitle.isEmpty()) return null
        val list = ensureLoaded(context).toMutableList()
        val idx = list.indexOfFirst { it.id == itemId }
        if (idx < 0) return null

        val hasWindow = newStartMinuteOfDay in 0..1439 &&
            newEndMinuteOfDay in 0..1439 &&
            newStartMinuteOfDay != newEndMinuteOfDay
        val resolvedLabel = if (hasWindow) {
            CoraminFocusAccessibilityService.formatMinuteWindow12h(newStartMinuteOfDay, newEndMinuteOfDay)
        } else {
            ""
        }

        val updated = list[idx].copy(
            title = cleanTitle,
            startMinuteOfDay = if (hasWindow) newStartMinuteOfDay else -1,
            endMinuteOfDay = if (hasWindow) newEndMinuteOfDay else -1,
            timeLabel = resolvedLabel,
            accentHex = newAccentHex
        )
        list[idx] = updated
        if (updated.type == FloatingCardType.STUDY_SCHEDULE && updated.scheduleSlotKey != null) {
            persistSlotSubjectPref(context, updated.scheduleSlotKey, cleanTitle)
        } else if (hasWindow) {
            applyRoutineTitleToMatchingSlotLocked(context, list, cleanTitle, newStartMinuteOfDay, newEndMinuteOfDay)
        }
        saveList(context, list)
        return updated
    }

    @Synchronized
    fun syncStudySlotRoutine(
        context: Context,
        slotKey: String,
        subjectName: String,
        startMinuteOfDay: Int,
        endMinuteOfDay: Int
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cleanSubject = subjectName.trim()
        persistSlotSubjectPref(context, slotKey, cleanSubject)
        val deletedSlots = prefs.getStringSet(KEY_DELETED_SCHEDULE_SLOTS, emptySet()).orEmpty().toMutableSet()
        if (deletedSlots.remove(slotKey)) {
            prefs.edit().putStringSet(KEY_DELETED_SCHEDULE_SLOTS, deletedSlots).apply()
        }
        val list = ensureLoaded(context).toMutableList()
        val idx = list.indexOfFirst { it.scheduleSlotKey == slotKey }
        val resolvedTitle = cleanSubject.ifBlank { defaultTitleForSlot(slotKey) }
        val formatted = CoraminFocusAccessibilityService.formatMinuteWindow12h(startMinuteOfDay, endMinuteOfDay)
        if (idx >= 0) {
            list[idx] = list[idx].copy(
                title = resolvedTitle,
                startMinuteOfDay = startMinuteOfDay,
                endMinuteOfDay = endMinuteOfDay,
                timeLabel = formatted
            )
            saveList(context, list)
        }
    }

    @Synchronized
    fun importPendingMicroTasks(context: Context, microTasks: List<MicroTaskEntity>): Int {
        val list = ensureLoaded(context).toMutableList()
        var addedCount = 0
        microTasks.filter { !it.isCompletedToday }.forEach { mt ->
            if (list.none { it.linkedMicroTaskId == mt.id }) {
                list.add(
                    FloatingCardItem(
                        id = "mt_${mt.id}",
                        title = mt.title,
                        timeLabel = "Goal",
                        type = FloatingCardType.QUICK_TASK,
                        accentHex = FloatingCardType.QUICK_TASK.defaultAccentHex,
                        isCompleted = false,
                        isPinnedToFloat = true,
                        isExpanded = false,
                        linkedMicroTaskId = mt.id
                    )
                )
                addedCount++
            }
        }
        if (addedCount > 0) {
            saveList(context, list)
        }
        return addedCount
    }

    @Synchronized
    fun markItemCompleted(context: Context, itemId: String): FloatingCardItem? {
        val list = ensureLoaded(context).toMutableList()
        val idx = list.indexOfFirst { it.id == itemId }
        if (idx < 0) return null
        val today = LocalDate.now().toEpochDay()
        val updated = list[idx].copy(
            isCompleted = true,
            completedEpochDay = today,
            isExpanded = false
        )
        list[idx] = updated
        saveList(context, list)

        updated.linkedMicroTaskId?.let { microTaskId ->
            ioScope.launch {
                runCatching {
                    val dao = CoraminDatabase.getInstance(context.applicationContext).coraminDao()
                    dao.updateMicroTask(
                        MicroTaskEntity(
                            id = microTaskId,
                            title = updated.title,
                            isCompletedToday = true,
                            completedEpochDay = today
                        )
                    )
                }
            }
        }
        return updated
    }

    @Synchronized
    fun restoreItem(context: Context, itemId: String) {
        val list = ensureLoaded(context).toMutableList()
        val idx = list.indexOfFirst { it.id == itemId }
        if (idx < 0) return
        list[idx] = list[idx].copy(
            isCompleted = false,
            completedEpochDay = -1L,
            isPinnedToFloat = true,
            isExpanded = false
        )
        saveList(context, list)
    }

    @Synchronized
    fun togglePinToFloat(context: Context, itemId: String) {
        val list = ensureLoaded(context).toMutableList()
        val idx = list.indexOfFirst { it.id == itemId }
        if (idx < 0) return
        list[idx] = list[idx].copy(isPinnedToFloat = !list[idx].isPinnedToFloat)
        saveList(context, list)
    }

    @Synchronized
    fun setWindowExpanded(context: Context, itemId: String, expanded: Boolean) {
        val list = ensureLoaded(context).toMutableList()
        val idx = list.indexOfFirst { it.id == itemId }
        if (idx < 0) return
        list[idx] = list[idx].copy(isExpanded = expanded)
        saveList(context, list)
    }

    @Synchronized
    fun updateWindowPosition(context: Context, itemId: String, x: Int, y: Int) {
        val list = ensureLoaded(context).toMutableList()
        val idx = list.indexOfFirst { it.id == itemId }
        if (idx < 0) return
        list[idx] = list[idx].copy(posX = x, posY = y)
        saveList(context, list)
    }

    @Synchronized
    fun resetAllWindowPositions(context: Context) {
        val list = ensureLoaded(context).map { it.copy(posX = -1, posY = -1, isExpanded = false) }
        saveList(context, list)
    }

    @Synchronized
    fun deleteItem(context: Context, itemId: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val list = ensureLoaded(context).toMutableList()
        val target = list.firstOrNull { it.id == itemId } ?: return
        // If user deletes a Study Schedule floating window, remember so it doesn't respawn
        target.scheduleSlotKey?.let { slotKey ->
            val deletedSlots = prefs.getStringSet(KEY_DELETED_SCHEDULE_SLOTS, emptySet()).orEmpty().toMutableSet()
            deletedSlots.add(slotKey)
            prefs.edit().putStringSet(KEY_DELETED_SCHEDULE_SLOTS, deletedSlots).apply()
        }
        list.removeAll { it.id == itemId }
        saveList(context, list)
    }

    @Synchronized
    fun clearCompletedTasks(context: Context) {
        val list = ensureLoaded(context).filter {
            !it.isCompleted || it.type == FloatingCardType.STUDY_SCHEDULE
        }
        saveList(context, list)
    }

    private fun mergeStudyScheduleSlots(
        prefs: android.content.SharedPreferences,
        list: MutableList<FloatingCardItem>
    ): Boolean {
        var changed = false
        val deletedSlots = prefs.getStringSet(KEY_DELETED_SCHEDULE_SLOTS, emptySet()).orEmpty()
        val morningOn = prefs.getBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, true) && "MORNING" !in deletedSlots
        val afternoonOn = prefs.getBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, true) && "AFTERNOON" !in deletedSlots
        val nightOn = prefs.getBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, true) && "NIGHT" !in deletedSlots

        val mStart = prefs.getInt(CoraminFocusAccessibilityService.KEY_MORNING_START_MIN, 6 * 60)
        val mEnd = prefs.getInt(CoraminFocusAccessibilityService.KEY_MORNING_END_MIN, 8 * 60)
        val aStart = prefs.getInt(CoraminFocusAccessibilityService.KEY_AFTERNOON_START_MIN, 14 * 60)
        val aEnd = prefs.getInt(CoraminFocusAccessibilityService.KEY_AFTERNOON_END_MIN, 17 * 60)
        val nStart = prefs.getInt(CoraminFocusAccessibilityService.KEY_NIGHT_START_MIN, 20 * 60)
        val nEnd = prefs.getInt(CoraminFocusAccessibilityService.KEY_NIGHT_END_MIN, 23 * 60)

        val mSubject = prefs.getString(CoraminFocusAccessibilityService.KEY_MORNING_SUBJECT, "").orEmpty().trim()
        val aSubject = prefs.getString(CoraminFocusAccessibilityService.KEY_AFTERNOON_SUBJECT, "").orEmpty().trim()
        val nSubject = prefs.getString(CoraminFocusAccessibilityService.KEY_NIGHT_SUBJECT, "").orEmpty().trim()

        data class SlotSpec(
            val key: String,
            val defaultTitle: String,
            val customSubject: String,
            val enabled: Boolean,
            val startMin: Int,
            val endMin: Int,
            val color: Int
        )
        val desiredSlots = listOf(
            SlotSpec("MORNING", "Morning Study", mSubject, morningOn, mStart, mEnd, 0xFF00E5FF.toInt()),
            SlotSpec("AFTERNOON", "Afternoon Focus", aSubject, afternoonOn, aStart, aEnd, 0xFFFFC700.toInt()),
            SlotSpec("NIGHT", "Night Revision", nSubject, nightOn, nStart, nEnd, 0xFF9D4EDD.toInt())
        )

        val activeKeys = desiredSlots.filter { it.enabled }.map { it.key }.toSet()
        if (list.removeAll { it.type == FloatingCardType.STUDY_SCHEDULE && it.scheduleSlotKey !in activeKeys }) {
            changed = true
        }

        desiredSlots.forEach { slot ->
            if (!slot.enabled) return@forEach
            val existingIdx = list.indexOfFirst { it.scheduleSlotKey == slot.key }
            val formatted = CoraminFocusAccessibilityService.formatMinuteWindow12h(slot.startMin, slot.endMin)
            val matchedRoutineTask = list.firstOrNull { task ->
                task.type != FloatingCardType.STUDY_SCHEDULE &&
                    !task.isCompleted &&
                    task.hasTimerWindow() &&
                    isWindowMatchingSlot(task.startMinuteOfDay, task.endMinuteOfDay, slot.startMin, slot.endMin)
            }
            val resolvedSlotTitle = when {
                slot.customSubject.isNotBlank() -> slot.customSubject
                matchedRoutineTask != null -> matchedRoutineTask.title
                else -> slot.defaultTitle
            }

            if (existingIdx >= 0) {
                val cur = list[existingIdx]
                val curIsDefault = isDefaultSlotTitle(cur.title)
                val nextTitle = when {
                    slot.customSubject.isNotBlank() && curIsDefault -> slot.customSubject
                    curIsDefault && matchedRoutineTask != null -> matchedRoutineTask.title
                    else -> cur.title
                }
                val nextStart = if (cur.hasTimerWindow()) cur.startMinuteOfDay else slot.startMin
                val nextEnd = if (cur.hasTimerWindow()) cur.endMinuteOfDay else slot.endMin
                val nextLabel = if (cur.hasTimerWindow()) cur.timeLabel else formatted
                if (nextTitle != cur.title || nextStart != cur.startMinuteOfDay || nextEnd != cur.endMinuteOfDay) {
                    list[existingIdx] = cur.copy(
                        title = nextTitle,
                        startMinuteOfDay = nextStart,
                        endMinuteOfDay = nextEnd,
                        timeLabel = nextLabel
                    )
                    changed = true
                }
            } else {
                list.add(
                    FloatingCardItem(
                        id = "sched_${slot.key}",
                        title = resolvedSlotTitle,
                        timeLabel = formatted,
                        startMinuteOfDay = slot.startMin,
                        endMinuteOfDay = slot.endMin,
                        type = FloatingCardType.STUDY_SCHEDULE,
                        accentHex = slot.color,
                        isCompleted = false,
                        isPinnedToFloat = true,
                        isExpanded = false,
                        scheduleSlotKey = slot.key
                    )
                )
                changed = true
            }
        }
        return changed
    }

    private fun isDefaultSlotTitle(title: String): Boolean {
        val clean = title.trim()
        return clean == "Morning Study" || clean == "Afternoon Focus" || clean == "Night Revision"
    }

    private fun defaultTitleForSlot(slotKey: String): String {
        return when (slotKey) {
            "MORNING" -> "Morning Study"
            "AFTERNOON" -> "Afternoon Focus"
            "NIGHT" -> "Night Revision"
            else -> "Focus Session"
        }
    }

    private fun persistSlotSubjectPref(context: Context, slotKey: String, subjectName: String) {
        val prefKey = when (slotKey) {
            "MORNING" -> CoraminFocusAccessibilityService.KEY_MORNING_SUBJECT
            "AFTERNOON" -> CoraminFocusAccessibilityService.KEY_AFTERNOON_SUBJECT
            "NIGHT" -> CoraminFocusAccessibilityService.KEY_NIGHT_SUBJECT
            else -> return
        }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(prefKey, subjectName.trim())
            .apply()
    }

    private fun isWindowMatchingSlot(taskStartMin: Int, taskEndMin: Int, slotStartMin: Int, slotEndMin: Int): Boolean {
        if (taskStartMin !in 0..1439 || slotStartMin !in 0..1439) return false
        val rawDiff = kotlin.math.abs(taskStartMin - slotStartMin)
        val circularDiff = minOf(rawDiff, 1440 - rawDiff)
        if (circularDiff <= 90) return true
        return CoraminFocusAccessibilityService.isNowInMinuteWindow(taskStartMin, slotStartMin, slotEndMin)
    }

    private fun applyRoutineTitleToMatchingSlotLocked(
        context: Context,
        list: MutableList<FloatingCardItem>,
        routineTitle: String,
        startMin: Int,
        endMin: Int
    ) {
        val clean = routineTitle.trim()
        if (clean.isEmpty()) return
        for (i in list.indices) {
            val item = list[i]
            if (item.type == FloatingCardType.STUDY_SCHEDULE &&
                item.hasTimerWindow() &&
                isWindowMatchingSlot(startMin, endMin, item.startMinuteOfDay, item.endMinuteOfDay) &&
                isDefaultSlotTitle(item.title)
            ) {
                list[i] = item.copy(title = clean)
                item.scheduleSlotKey?.let { persistSlotSubjectPref(context, it, clean) }
            }
        }
    }

    private fun saveList(context: Context, list: List<FloatingCardItem>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        persistLocked(prefs, list)
        _items.value = list.toList()
    }

    private fun persistLocked(prefs: android.content.SharedPreferences, list: List<FloatingCardItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("timeLabel", item.timeLabel)
                put("startMinuteOfDay", item.startMinuteOfDay)
                put("endMinuteOfDay", item.endMinuteOfDay)
                put("type", item.type.name)
                put("accentHex", item.accentHex)
                put("isCompleted", item.isCompleted)
                put("completedEpochDay", item.completedEpochDay)
                put("isPinnedToFloat", item.isPinnedToFloat)
                put("isExpanded", item.isExpanded)
                put("posX", item.posX)
                put("posY", item.posY)
                if (item.scheduleSlotKey != null) put("scheduleSlotKey", item.scheduleSlotKey)
                if (item.linkedMicroTaskId != null) put("linkedMicroTaskId", item.linkedMicroTaskId)
                put("createdAtMs", item.createdAtMs)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_FLOATING_ITEMS_JSON, arr.toString()).apply()
    }

    private fun deserializeItems(rawJson: String?): List<FloatingCardItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val typeName = o.optString("type", FloatingCardType.NIGHT_TASK.name)
                    val type = runCatching { FloatingCardType.valueOf(typeName) }
                        .getOrDefault(FloatingCardType.NIGHT_TASK)
                    add(
                        FloatingCardItem(
                            id = o.optString("id", "ft_$i"),
                            title = o.optString("title", "Focus Session"),
                            timeLabel = o.optString("timeLabel", ""),
                            startMinuteOfDay = o.optInt("startMinuteOfDay", -1),
                            endMinuteOfDay = o.optInt("endMinuteOfDay", -1),
                            type = type,
                            accentHex = o.optInt("accentHex", type.defaultAccentHex),
                            isCompleted = o.optBoolean("isCompleted", false),
                            completedEpochDay = o.optLong("completedEpochDay", -1L),
                            isPinnedToFloat = o.optBoolean("isPinnedToFloat", true),
                            isExpanded = o.optBoolean("isExpanded", false),
                            posX = o.optInt("posX", -1),
                            posY = o.optInt("posY", -1),
                            scheduleSlotKey = if (o.has("scheduleSlotKey")) o.optString("scheduleSlotKey") else null,
                            linkedMicroTaskId = if (o.has("linkedMicroTaskId")) o.optLong("linkedMicroTaskId") else null,
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
