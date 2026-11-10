package com.example.video

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class MotivationVideoConfig(
    val isEnabled: Boolean,
    val videoFilePath: String?,
    val videoDisplayName: String,
    val warningMessage: String,
    val alsoSpeakWarningAloud: Boolean
) {
    val enabled: Boolean get() = isEnabled
    val localFilePath: String? get() = videoFilePath
    val displayName: String get() = videoDisplayName
    val voiceWarningEnabled: Boolean get() = alsoSpeakWarningAloud

    val hasCustomVideoFile: Boolean
        get() = !videoFilePath.isNullOrBlank() && File(videoFilePath).exists() && File(videoFilePath).length() > 0L
}

/**
 * Manages the user's Custom Motivational Video (MP4/WebM/MKV) copied to internal app storage
 * so it automatically plays inside the Warning Shield whenever the user wastes time or opens a blocked app!
 */
object MotivationVideoManager {

    private const val KEY_MOTIVATION_ENABLED = "motivation_video_enabled"
    private const val KEY_MOTIVATION_PATH = "motivation_video_file_path"
    private const val KEY_MOTIVATION_NAME = "motivation_video_display_name"
    private const val KEY_MOTIVATION_QUOTE = "motivation_warning_quote"
    private const val KEY_MOTIVATION_VOICE = "motivation_also_speak_voice"

    fun loadConfig(context: Context): MotivationVideoConfig {
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val path = prefs.getString(KEY_MOTIVATION_PATH, null)
        val validPath = if (!path.isNullOrBlank() && File(path).exists()) path else null
        return MotivationVideoConfig(
            isEnabled = prefs.getBoolean(KEY_MOTIVATION_ENABLED, true),
            videoFilePath = validPath,
            videoDisplayName = if (validPath != null) {
                prefs.getString(KEY_MOTIVATION_NAME, "Custom_Motivation.mp4") ?: "Custom_Motivation.mp4"
            } else {
                "No custom video selected yet (Voice + Visual Warning Active)"
            },
            warningMessage = prefs.getString(
                KEY_MOTIVATION_QUOTE,
                "সময় নষ্ট বন্ধ করো! মনে করে দেখো কেন তুমি শুরু করেছিলে—এখনই পড়ায় ফিরে যাও!"
            ) ?: "সময় নষ্ট বন্ধ করো! মনে করে দেখো কেন তুমি শুরু করেছিলে—এখনই পড়ায় ফিরে যাও!",
            alsoSpeakWarningAloud = prefs.getBoolean(KEY_MOTIVATION_VOICE, true)
        )
    }

    fun saveSettings(
        context: Context,
        enabled: Boolean,
        voiceWarningEnabled: Boolean,
        warningMessage: String
    ) {
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_MOTIVATION_ENABLED, enabled)
            .putString(KEY_MOTIVATION_QUOTE, warningMessage.ifBlank { "সময় নষ্ট বন্ধ করো! এখনই পড়ায় ফিরে যাও!" })
            .putBoolean(KEY_MOTIVATION_VOICE, voiceWarningEnabled)
            .apply()
    }

    fun importCustomVideoFromUri(context: Context, uri: Uri): Boolean {
        return try {
            val dir = File(context.filesDir, "motivation").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }

            val displayName = queryFileName(context, uri) ?: "Motivation_Video.mp4"
            val destFile = File(dir, "custom_motivation_${System.currentTimeMillis()}.mp4")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return false

            if (!destFile.exists() || destFile.length() == 0L) {
                destFile.delete()
                return false
            }

            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putBoolean(KEY_MOTIVATION_ENABLED, true)
                .putString(KEY_MOTIVATION_PATH, destFile.absolutePath)
                .putString(KEY_MOTIVATION_NAME, displayName)
                .apply()

            true
        } catch (_: Throwable) {
            false
        }
    }

    fun clearCustomVideo(context: Context) {
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val path = prefs.getString(KEY_MOTIVATION_PATH, null)
        if (!path.isNullOrBlank()) {
            runCatching { File(path).delete() }
        }
        prefs.edit()
            .remove(KEY_MOTIVATION_PATH)
            .remove(KEY_MOTIVATION_NAME)
            .apply()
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
