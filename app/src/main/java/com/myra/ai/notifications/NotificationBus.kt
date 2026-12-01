package com.myra.ai.notifications

import com.myra.ai.settings.MyraSettings
import com.myra.ai.smart.ModePolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationEvent(
    val key: String,
    val packageName: String,
    val appLabel: String,
    /** Empty when private mode is on or the content looks like an OTP. Content is never invented. */
    val title: String,
    val text: String,
    val timeMillis: Long,
)

/**
 * Receives notifications from [MyraNotificationListener], applies the user's settings,
 * de-duplicates, and keeps a short in-memory history. Nothing is written to disk.
 */
object NotificationBus {

    private const val MAX_FEED = 30
    private const val MAX_SEEN = 300

    @Volatile
    var settings: MyraSettings = MyraSettings()

    /** Set by the ViewModel. Receives the already-filtered text that should be spoken. */
    @Volatile
    var speaker: ((String) -> Unit)? = null

    private val seenKeys = LinkedHashSet<String>()

    private val _feed = MutableStateFlow<List<NotificationEvent>>(emptyList())
    val feed: StateFlow<List<NotificationEvent>> = _feed.asStateFlow()

    @Synchronized
    fun onPosted(
        key: String,
        packageName: String,
        appLabel: String,
        title: String,
        text: String,
        timeMillis: Long,
    ) {
        val s = settings
        if (!s.readNotifications) return
        if (!isAllowedSource(s, packageName)) return

        // Deduplicate: the same notification key is processed only once.
        if (!seenKeys.add(key)) return
        if (seenKeys.size > MAX_SEEN) seenKeys.remove(seenKeys.first())

        val otp = ModePolicy.looksLikeOtp(title, text)
        val hidden = s.privateNotificationMode || otp
        val urgent = ModePolicy.isUrgent(title, text)

        val event = NotificationEvent(
            key = key,
            packageName = packageName,
            appLabel = appLabel,
            title = if (hidden) "" else title,
            text = if (hidden) "" else text.take(MAX_SPOKEN_CHARS),
            timeMillis = timeMillis,
        )
        _feed.value = (listOf(event) + _feed.value).take(MAX_FEED)

        if (ModePolicy.shouldSpeakNotification(s.activeMode, packageName, urgent)) {
            val spoken = if (hidden) {
                "$appLabel se naya notification aaya hai."
            } else {
                "$appLabel se notification. $title. ${text.take(MAX_SPOKEN_CHARS)}"
            }
            speaker?.invoke(spoken)
        }
    }

    @Synchronized
    fun clear() {
        seenKeys.clear()
        _feed.value = emptyList()
    }

    private fun isAllowedSource(s: MyraSettings, packageName: String): Boolean = when (packageName) {
        "com.whatsapp", "com.whatsapp.w4b" -> s.readWhatsApp
        "org.telegram.messenger" -> s.readTelegram
        "com.google.android.gm" -> s.readGmail
        else -> s.readOtherApps
    }

    private const val MAX_SPOKEN_CHARS = 200
}
