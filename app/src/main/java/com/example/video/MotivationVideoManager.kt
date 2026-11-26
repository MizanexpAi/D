package com.example.video

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class MotivationVideoClip(
    val id: String,
    val filePath: String,
    val displayName: String,
    val addedAtMs: Long = System.currentTimeMillis()
) {
    val localFilePath: String get() = filePath
    fun existsOnDisk(): Boolean = filePath.isNotBlank() && File(filePath).exists() && File(filePath).length() > 0L
}

enum class MotivationRotationMode(
    val title: String,
    val bengaliSubtitle: String
) {
    EVERY_ENTRY(
        title = "Every Entry (1 → 2 → 3)",
        bengaliSubtitle = "একবার ঢুকলে ১ম ভিডিও, পরের বার ঢুকলে পরের ভিডিও আসবে"
    ),
    HOURLY(
        title = "Hourly Rotation (1h → Next)",
        bengaliSubtitle = "প্রতি ঘন্টা পর পর সিরিয়াল অনুযায়ী পরের ভিডিওটি আসবে"
    )
}

data class MotivationVideoConfig(
    val isEnabled: Boolean,
    val videoFilePath: String?,
    val videoDisplayName: String,
    val warningMessage: String,
    val alsoSpeakWarningAloud: Boolean,
    val clips: List<MotivationVideoClip> = emptyList(),
    val rotationMode: MotivationRotationMode = MotivationRotationMode.EVERY_ENTRY,
    val nextSequenceIndex: Int = 0
) {
    val enabled: Boolean get() = isEnabled
    val localFilePath: String? get() = videoFilePath
    val displayName: String get() = videoDisplayName
    val voiceWarningEnabled: Boolean get() = alsoSpeakWarningAloud
    val playlist: List<MotivationVideoClip> get() = clips
    val nextUpIndex: Int get() = nextSequenceIndex

    val hasCustomVideoFile: Boolean
        get() = clips.isNotEmpty() || (!videoFilePath.isNullOrBlank() && File(videoFilePath).exists() && File(videoFilePath).length() > 0L)

    fun resolvePreviewOrNextClip(): MotivationVideoClip? {
        if (clips.isEmpty()) return null
        val idx = when (rotationMode) {
            MotivationRotationMode.EVERY_ENTRY -> Math.floorMod(nextSequenceIndex, clips.size)
            MotivationRotationMode.HOURLY -> {
                val currentHourBucket = (System.currentTimeMillis() / 3_600_000L).toInt()
                Math.floorMod(currentHourBucket + nextSequenceIndex, clips.size)
            }
        }
        return clips[idx]
    }
}

/**
 * Multi-Video Motivational Playlist & Rotation Engine:
 * - Supports adding multiple motivational videos (MP4/WebM/MKV) into an ordered playlist.
 * - Supports two automatic rotation modes:
 *     1. EVERY_ENTRY: 1st block/entry plays Video #1, 2nd block/entry plays Video #2, 3rd plays Video #3, cycling continuously.
 *     2. HOURLY: Rotates to the next video in the queue every hour.
 */
object MotivationVideoManager {

    private const val PREFS_NAME = "coramin_os_prefs"
    private const val KEY_MOTIVATION_ENABLED = "motivation_video_enabled"
    private const val KEY_MOTIVATION_PATH = "motivation_video_file_path"
    private const val KEY_MOTIVATION_NAME = "motivation_video_display_name"
    private const val KEY_MOTIVATION_QUOTE = "motivation_warning_quote"
    private const val KEY_MOTIVATION_VOICE = "motivation_also_speak_voice"
    private const val KEY_MOTIVATION_PLAYLIST_JSON = "motivation_video_playlist_v2_json"
    private const val KEY_MOTIVATION_ROTATION_MODE = "motivation_video_rotation_mode"
    private const val KEY_MOTIVATION_NEXT_INDEX = "motivation_video_next_seq_index"

    @Synchronized
    fun loadConfig(context: Context): MotivationVideoConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val clips = loadValidClipsLocked(prefs)
        val modeName = prefs.getString(KEY_MOTIVATION_ROTATION_MODE, MotivationRotationMode.EVERY_ENTRY.name)
            ?: MotivationRotationMode.EVERY_ENTRY.name
        val rotationMode = runCatching { MotivationRotationMode.valueOf(modeName) }
            .getOrDefault(MotivationRotationMode.EVERY_ENTRY)
        val rawIdx = prefs.getInt(KEY_MOTIVATION_NEXT_INDEX, 0).coerceAtLeast(0)
        val safeIdx = if (clips.isNotEmpty()) Math.floorMod(rawIdx, clips.size) else 0

        val activeClip = if (clips.isNotEmpty()) {
            when (rotationMode) {
                MotivationRotationMode.EVERY_ENTRY -> clips[safeIdx]
                MotivationRotationMode.HOURLY -> {
                    val hourBucket = (System.currentTimeMillis() / 3_600_000L).toInt()
                    clips[Math.floorMod(hourBucket + safeIdx, clips.size)]
                }
            }
        } else {
            null
        }

        val validPath = activeClip?.filePath
        val displaySummary = when {
            clips.size > 1 && activeClip != null ->
                "${clips.size} Videos • Next: #${clips.indexOf(activeClip) + 1} ${activeClip.displayName}"
            activeClip != null ->
                activeClip.displayName
            else ->
                "No custom video selected yet (Voice + Visual Warning Active)"
        }

        return MotivationVideoConfig(
            isEnabled = prefs.getBoolean(KEY_MOTIVATION_ENABLED, true),
            videoFilePath = validPath,
            videoDisplayName = displaySummary,
            warningMessage = prefs.getString(
                KEY_MOTIVATION_QUOTE,
                "Stop wasting time! Remember why you started—return to your study now!"
            ) ?: "Stop wasting time! Remember why you started—return to your study now!",
            alsoSpeakWarningAloud = prefs.getBoolean(KEY_MOTIVATION_VOICE, true),
            clips = clips,
            rotationMode = rotationMode,
            nextSequenceIndex = safeIdx
        )
    }

    /**
     * Called each time the block shield / intercept dialog opens:
     * - Returns the current video clip to play right now.
     * - When in [MotivationRotationMode.EVERY_ENTRY] mode, immediately advances the pointer to the NEXT video
     *   so the very next time the user enters a blocked app, the next video in the queue plays!
     */
    @Synchronized
    fun consumeNextVideoForIntercept(context: Context): MotivationVideoConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cfg = loadConfig(context)
        if (cfg.clips.isEmpty()) return cfg
        val chosen = cfg.resolvePreviewOrNextClip() ?: cfg.clips.first()
        if (cfg.rotationMode == MotivationRotationMode.EVERY_ENTRY && cfg.clips.size > 1) {
            val nextIdx = (cfg.nextSequenceIndex + 1) % cfg.clips.size
            val nextClip = cfg.clips[nextIdx]
            prefs.edit()
                .putInt(KEY_MOTIVATION_NEXT_INDEX, nextIdx)
                .putString(KEY_MOTIVATION_PATH, nextClip.filePath)
                .putString(KEY_MOTIVATION_NAME, nextClip.displayName)
                .apply()
            return cfg.copy(
                videoFilePath = chosen.filePath,
                videoDisplayName = chosen.displayName,
                nextSequenceIndex = nextIdx
            )
        }
        return cfg.copy(
            videoFilePath = chosen.filePath,
            videoDisplayName = chosen.displayName
        )
    }

    @Synchronized
    fun setRotationMode(context: Context, mode: MotivationRotationMode) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_MOTIVATION_ROTATION_MODE, mode.name)
            .apply()
    }

    @Synchronized
    fun setNextSequenceIndex(context: Context, index: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val clips = loadValidClipsLocked(prefs)
        val safe = if (clips.isNotEmpty()) Math.floorMod(index, clips.size) else 0
        prefs.edit()
            .putInt(KEY_MOTIVATION_NEXT_INDEX, safe)
            .apply()
    }

    @Synchronized
    fun saveSettings(
        context: Context,
        enabled: Boolean,
        voiceWarningEnabled: Boolean,
        warningMessage: String
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_MOTIVATION_ENABLED, enabled)
            .putString(KEY_MOTIVATION_QUOTE, warningMessage.ifBlank { "Stop wasting time! Return to your study now!" })
            .putBoolean(KEY_MOTIVATION_VOICE, voiceWarningEnabled)
            .apply()
    }

    /**
     * Appends a single motivational video to the playlist without deleting existing videos!
     */
    @Synchronized
    fun importCustomVideoFromUri(context: Context, uri: Uri): Boolean {
        return importMultipleVideosFromUris(context, listOf(uri)) > 0
    }

    /**
     * Imports one or multiple motivational videos into the rotation playlist.
     */
    @Synchronized
    fun importMultipleVideosFromUris(context: Context, uris: List<Uri>): Int {
        if (uris.isEmpty()) return 0
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentClips = loadValidClipsLocked(prefs).toMutableList()
        val dir = File(context.filesDir, "motivation").apply { mkdirs() }
        var addedCount = 0

        for (uri in uris) {
            try {
                val displayName = queryFileName(context, uri) ?: "Motivation_Clip_${currentClips.size + 1}.mp4"
                val uniqueId = "vid_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
                val destFile = File(dir, "${uniqueId}.mp4")

                val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                    true
                } ?: false

                if (!copied || !destFile.exists() || destFile.length() == 0L) {
                    destFile.delete()
                    continue
                }

                currentClips.add(
                    MotivationVideoClip(
                        id = uniqueId,
                        filePath = destFile.absolutePath,
                        displayName = displayName,
                        addedAtMs = System.currentTimeMillis()
                    )
                )
                addedCount++
            } catch (_: Throwable) {
            }
        }

        if (addedCount > 0) {
            persistClipsLocked(prefs, currentClips)
            prefs.edit().putBoolean(KEY_MOTIVATION_ENABLED, true).apply()
        }
        return addedCount
    }

    @Synchronized
    fun removeVideoClip(context: Context, clipId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentClips = loadValidClipsLocked(prefs).toMutableList()
        val target = currentClips.firstOrNull { it.id == clipId } ?: return
        runCatching { File(target.filePath).delete() }
        currentClips.removeAll { it.id == clipId }
        persistClipsLocked(prefs, currentClips)
    }

    @Synchronized
    fun moveClipOrder(context: Context, clipId: String, delta: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentClips = loadValidClipsLocked(prefs).toMutableList()
        val idx = currentClips.indexOfFirst { it.id == clipId }
        if (idx < 0) return
        val newIdx = (idx + delta).coerceIn(0, currentClips.lastIndex)
        if (newIdx == idx) return
        val item = currentClips.removeAt(idx)
        currentClips.add(newIdx, item)
        persistClipsLocked(prefs, currentClips)
    }

    @Synchronized
    fun clearCustomVideo(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentClips = loadValidClipsLocked(prefs)
        currentClips.forEach { clip ->
            runCatching { File(clip.filePath).delete() }
        }
        val legacyPath = prefs.getString(KEY_MOTIVATION_PATH, null)
        if (!legacyPath.isNullOrBlank()) {
            runCatching { File(legacyPath).delete() }
        }
        prefs.edit()
            .remove(KEY_MOTIVATION_PATH)
            .remove(KEY_MOTIVATION_NAME)
            .remove(KEY_MOTIVATION_PLAYLIST_JSON)
            .putInt(KEY_MOTIVATION_NEXT_INDEX, 0)
            .apply()
    }

    private fun loadValidClipsLocked(prefs: android.content.SharedPreferences): List<MotivationVideoClip> {
        val rawJson = prefs.getString(KEY_MOTIVATION_PLAYLIST_JSON, null)
        val parsed = mutableListOf<MotivationVideoClip>()
        if (!rawJson.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(rawJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val path = obj.optString("filePath", "")
                    val clip = MotivationVideoClip(
                        id = obj.optString("id", "vid_$i"),
                        filePath = path,
                        displayName = obj.optString("displayName", "Motivation_${i + 1}.mp4"),
                        addedAtMs = obj.optLong("addedAtMs", System.currentTimeMillis())
                    )
                    if (clip.existsOnDisk()) {
                        parsed.add(clip)
                    }
                }
            }
        }

        // Auto-migrate single legacy video if playlist was empty
        if (parsed.isEmpty()) {
            val legacyPath = prefs.getString(KEY_MOTIVATION_PATH, null)
            if (!legacyPath.isNullOrBlank() && File(legacyPath).exists() && File(legacyPath).length() > 0L) {
                val legacyName = prefs.getString(KEY_MOTIVATION_NAME, "Custom_Motivation.mp4") ?: "Custom_Motivation.mp4"
                val migrated = MotivationVideoClip(
                    id = "vid_legacy_1",
                    filePath = legacyPath,
                    displayName = legacyName
                )
                parsed.add(migrated)
                persistClipsLocked(prefs, parsed)
            }
        }
        return parsed
    }

    private fun persistClipsLocked(
        prefs: android.content.SharedPreferences,
        clips: List<MotivationVideoClip>
    ) {
        val arr = JSONArray()
        clips.forEach { clip ->
            val obj = JSONObject().apply {
                put("id", clip.id)
                put("filePath", clip.filePath)
                put("displayName", clip.displayName)
                put("addedAtMs", clip.addedAtMs)
            }
            arr.put(obj)
        }
        val currentIdx = prefs.getInt(KEY_MOTIVATION_NEXT_INDEX, 0).coerceAtLeast(0)
        val safeIdx = if (clips.isNotEmpty()) Math.floorMod(currentIdx, clips.size) else 0
        val head = clips.getOrNull(safeIdx) ?: clips.firstOrNull()
        val editor = prefs.edit()
            .putString(KEY_MOTIVATION_PLAYLIST_JSON, arr.toString())
            .putInt(KEY_MOTIVATION_NEXT_INDEX, safeIdx)
        if (head != null) {
            editor.putString(KEY_MOTIVATION_PATH, head.filePath)
            editor.putString(KEY_MOTIVATION_NAME, head.displayName)
        } else {
            editor.remove(KEY_MOTIVATION_PATH)
            editor.remove(KEY_MOTIVATION_NAME)
        }
        editor.apply()
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        } catch (_: Throwable) {
            null
        }
    }
}
