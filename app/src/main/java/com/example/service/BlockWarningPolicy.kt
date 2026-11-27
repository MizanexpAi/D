package com.example.service

enum class BlockWarningCategory {
    ANTI_UNINSTALL_TAMPER,
    STUDY_HOUR_APP_BLOCK,
    DOOMSCROLL_357_COOLDOWN,
    YOUTUBE_SHORTS_BLOCK,
    WEBSITE_BLOCK
}

data class ResolvedBlockWarning(
    val category: BlockWarningCategory,
    val badgeText: String,
    val titleText: String,
    val timerDisplayText: String,
    val bodyMessage: String,
    val voiceSpeechText: String,
    val returnButtonText: String,
    val toastText: String,
    val accentHex: Int
)

/**
 * Pure, deterministic context-aware warning copy & voice resolver.
 */
object BlockWarningPolicy {

    fun resolve(
        category: BlockWarningCategory,
        targetLabel: String,
        remainingTimerText: String,
        customStudyMessage: String = ""
    ): ResolvedBlockWarning {
        val cleanTarget = targetLabel.trim().ifBlank { "App" }
        val cleanTimer = remainingTimerText.trim().ifBlank { "Active Lock" }
        val cleanCustomStudy = customStudyMessage.trim()

        return when (category) {
            BlockWarningCategory.ANTI_UNINSTALL_TAMPER -> ResolvedBlockWarning(
                category = category,
                badgeText = "🔒 [ SECURITY // ANTI-UNINSTALL SHIELD ]",
                titleText = "🛡️ Uninstall & Tamper Blocked",
                timerDisplayText = "🔐 Protection Lock: $cleanTimer",
                bodyMessage = "Uninstalling Coramin OS, disabling Device Admin or Accessibility, or tampering with system time is locked until your timer expires.",
                voiceSpeechText = "Security alert! Uninstall and tamper protection is active. Coramin OS cannot be removed or disabled until your lock timer expires.",
                returnButtonText = "🔒 Keep Protection Active",
                toastText = "🔒 Anti-Uninstall Guard Active • Uninstall / Settings Tamper Blocked!",
                accentHex = 0xFFF43F5E.toInt()
            )

            BlockWarningCategory.STUDY_HOUR_APP_BLOCK -> {
                val body = if (cleanCustomStudy.isNotBlank()) {
                    cleanCustomStudy
                } else {
                    "Study Schedule Active! $cleanTarget is locked during study hours."
                }
                val voice = if (cleanCustomStudy.isNotBlank()) {
                    "Study hour active! $cleanTarget is locked. $cleanCustomStudy"
                } else {
                    "Study hour active! $cleanTarget is locked. Return to your study session now."
                }
                ResolvedBlockWarning(
                    category = category,
                    badgeText = "📚 [ STUDY SCHEDULE // FOCUS LOCK ]",
                    titleText = "⚔️ $cleanTarget Sealed (Study Hour)",
                    timerDisplayText = "⏳ Study Lock: $cleanTimer",
                    bodyMessage = body,
                    voiceSpeechText = voice,
                    returnButtonText = "📚 Return to Study",
                    toastText = "📚 Study Hour Lock • $cleanTarget Locked ($cleanTimer)",
                    accentHex = 0xFF38BDF8.toInt()
                )
            }

            BlockWarningCategory.DOOMSCROLL_357_COOLDOWN -> ResolvedBlockWarning(
                category = category,
                badgeText = "⏳ [ FREE-TIME // 3/57 COOLDOWN ]",
                titleText = "⏳ $cleanTarget Locked (3/57 Rule)",
                timerDisplayText = "⏱️ Cooldown Remaining: $cleanTimer",
                bodyMessage = "Your 3-minute scroll allowance has ended. $cleanTarget is locked for $cleanTimer. (YouTube study lectures remain allowed)",
                voiceSpeechText = "Three minute scroll limit reached. $cleanTarget is on cooldown lock for $cleanTimer. Take a break from scrolling.",
                returnButtonText = "🏠 Back to Home",
                toastText = "⏳ 3/57 Cooldown ($cleanTimer): $cleanTarget Locked!",
                accentHex = 0xFFF59E0B.toInt()
            )

            BlockWarningCategory.YOUTUBE_SHORTS_BLOCK -> ResolvedBlockWarning(
                category = category,
                badgeText = "🎬 [ SHORTS SHIELD // CLASS SAFE ]",
                titleText = "🎬 YouTube Shorts Blocked",
                timerDisplayText = "🎓 Classes Allowed • $cleanTimer",
                bodyMessage = "YouTube Shorts & Reels are blocked. Normal YouTube study lectures and long-form videos remain allowed.",
                voiceSpeechText = "YouTube Shorts blocked! Normal study classes and lectures remain allowed.",
                returnButtonText = "🎓 Back to Study Videos",
                toastText = "🎬 YouTube Shorts Blocked! Normal study lectures allowed.",
                accentHex = 0xFFFB7185.toInt()
            )

            BlockWarningCategory.WEBSITE_BLOCK -> ResolvedBlockWarning(
                category = category,
                badgeText = "🌐 [ WEB SHIELD // SITE BLOCKED ]",
                titleText = "🌐 Distracting Website Blocked",
                timerDisplayText = "🛡️ Web Filter: $cleanTimer",
                bodyMessage = "$cleanTarget is blocked during study hours. Close the tab and return to your focus session.",
                voiceSpeechText = "Blocked website detected during study hours. Close the distracting tab and return to study.",
                returnButtonText = "📚 Back to Focus",
                toastText = "🌐 $cleanTarget Blocked during Study Hours!",
                accentHex = 0xFFA855F7.toInt()
            )
        }
    }
}
