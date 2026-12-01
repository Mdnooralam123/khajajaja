package com.myra.ai.voice

import com.myra.ai.smart.ModeId

/** Every action MYRA can perform. The assistant never executes anything outside this list. */
sealed interface Command {
    data class OpenApp(val name: String) : Command
    data object OpenSettings : Command
    data object StopSpeaking : Command
    data class SetMode(val mode: ModeId, val enabled: Boolean) : Command
    data object Greet : Command
    data object TellTime : Command
    data object ReadNotifications : Command
    data class Unsupported(val feature: String) : Command
    data class Unknown(val raw: String) : Command
}
