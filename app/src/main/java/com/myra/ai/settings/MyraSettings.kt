package com.myra.ai.settings

import com.myra.ai.smart.ModeId

data class MyraSettings(
    val language: String = "en-IN",
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val readNotifications: Boolean = false,
    val readWhatsApp: Boolean = true,
    val readTelegram: Boolean = true,
    val readGmail: Boolean = true,
    val readOtherApps: Boolean = false,
    val privateNotificationMode: Boolean = true,
    val activeMode: ModeId? = null,
    val favorites: Set<String> = emptySet(),
)
