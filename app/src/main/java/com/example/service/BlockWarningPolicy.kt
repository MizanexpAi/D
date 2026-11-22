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
 * Guarantees that Anti-Uninstall / Tamper alerts, Study Hour app blocks,
 * Free-Time 3/57 Cooldown blocks, YouTube Shorts blocks, and Website blocks
 * each display and speak their own accurate, distinct warning message.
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
                bodyMessage = "Coramin OS আনইনস্টল করা, Device Admin বা Accessibility বন্ধ করা এবং সময় পরিবর্তন করা সম্পূর্ণ নিষিদ্ধ! তোমার লক টাইমার শেষ না হওয়া পর্যন্ত সিকিউরিটি গার্ড সক্রিয় থাকবে।",
                voiceSpeechText = "Security alert! Uninstall and tamper protection is active. Coramin OS cannot be removed or disabled until your lock timer expires.",
                returnButtonText = "🔒 Keep Protection Active",
                toastText = "🔒 Anti-Uninstall Guard Active • Uninstall / Settings Tamper Blocked!",
                accentHex = 0xFFF43F5E.toInt()
            )

            BlockWarningCategory.STUDY_HOUR_APP_BLOCK -> {
                val body = if (cleanCustomStudy.isNotBlank()) {
                    cleanCustomStudy
                } else {
                    "এখন তোমার স্টাডি শিডিউল চলছে! $cleanTarget বন্ধ করে পড়াশোনায় মনোযোগ দাও।"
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
                    toastText = "📚 Study Hour Lock • $cleanTarget বন্ধ ($cleanTimer)",
                    accentHex = 0xFF38BDF8.toInt()
                )
            }

            BlockWarningCategory.DOOMSCROLL_357_COOLDOWN -> ResolvedBlockWarning(
                category = category,
                badgeText = "⏳ [ FREE-TIME // 3/57 COOLDOWN ]",
                titleText = "⏳ $cleanTarget Locked (3/57 Rule)",
                timerDisplayText = "⏱️ Cooldown Remaining: $cleanTimer",
                bodyMessage = "তোমার ৩ মিনিটের ফ্রি স্ক্রল টাইম শেষ হয়ে গেছে! অযথা স্ক্রলিং আটকাতে $cleanTarget এখন $cleanTimer এর জন্য লক রাখা হয়েছে। (YouTube-এ ক্লাস ভিডিও ফ্রি চলবে)",
                voiceSpeechText = "Three minute scroll limit reached. $cleanTarget is on cooldown lock for $cleanTimer. Take a break from scrolling.",
                returnButtonText = "🏠 Back to Home",
                toastText = "⏳ 3/57 Cooldown ($cleanTimer): $cleanTarget লক করা হয়েছে!",
                accentHex = 0xFFF59E0B.toInt()
            )

            BlockWarningCategory.YOUTUBE_SHORTS_BLOCK -> ResolvedBlockWarning(
                category = category,
                badgeText = "🎬 [ SHORTS SHIELD // CLASS SAFE ]",
                titleText = "🎬 YouTube Shorts Blocked",
                timerDisplayText = "🎓 Classes Allowed • $cleanTimer",
                bodyMessage = "YouTube Shorts / Reels অযথা সময় নষ্ট করে তাই ব্লক করা হয়েছে। তবে তোমার পড়াশোনার নরমাল YouTube ক্লাস ও লম্বা ভিডিও স্বাভাবিকভাবেই চলবে!",
                voiceSpeechText = "YouTube Shorts blocked! Normal study classes and lectures remain allowed.",
                returnButtonText = "🎓 Back to Study Videos",
                toastText = "🎬 YouTube Shorts ব্লক! নরমাল ক্লাস ও স্টাডি ভিডিও চলবে।",
                accentHex = 0xFFFB7185.toInt()
            )

            BlockWarningCategory.WEBSITE_BLOCK -> ResolvedBlockWarning(
                category = category,
                badgeText = "🌐 [ WEB SHIELD // SITE BLOCKED ]",
                titleText = "🌐 Distracting Website Blocked",
                timerDisplayText = "🛡️ Web Filter: $cleanTimer",
                bodyMessage = "স্টাডি আওয়ারে $cleanTarget ওয়েবসাইটটি ব্লক করা আছে! ব্রাউজারে অযথা সময় নষ্ট না করে পড়াশোনায় ফিরে যাও।",
                voiceSpeechText = "Blocked website detected during study hours. Close the distracting tab and return to study.",
                returnButtonText = "📚 Back to Focus",
                toastText = "🌐 স্টাডি আওয়ারে $cleanTarget ওয়েবসাইট ব্লক করা আছে!",
                accentHex = 0xFFA855F7.toInt()
            )
        }
    }
}
