package com.myra.ai.smart

/**
 * Pure rules for what each smart mode allows. Free of Android types so it can be unit tested.
 */
object ModePolicy {

    private val messagingPackages = setOf(
        "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "com.google.android.gm"
    )

    private val urgentWords = listOf("urgent", "emergency", "asap", "important", "zaroori", "jaldi")

    fun isUrgent(title: String, text: String): Boolean {
        val combined = "$title $text".lowercase()
        return urgentWords.any { combined.contains(it) }
    }

    /** Sleep mode mutes MYRA's own speech entirely. */
    fun speechAllowed(mode: ModeId?): Boolean = mode != ModeId.SLEEP

    /** Decides whether an incoming notification should be spoken aloud in the given mode. */
    fun shouldSpeakNotification(mode: ModeId?, packageName: String, urgent: Boolean): Boolean {
        return when (mode) {
            ModeId.SLEEP -> false
            ModeId.DRIVING -> urgent || packageName in messagingPackages
            ModeId.GAME -> urgent
            ModeId.WORK, null -> true
        }
    }

    /** Never read OTP-style codes aloud, even if they arrive as ordinary notifications. */
    fun looksLikeOtp(title: String, text: String): Boolean {
        val combined = "$title $text".lowercase()
        return combined.contains("otp") && Regex("\\b\\d{4,8}\\b").containsMatchIn(combined)
    }
}
