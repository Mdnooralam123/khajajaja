package com.myra.ai.voice

import com.myra.ai.smart.ModeId

/**
 * Turns recognized speech (Hindi, Hinglish or English) into a [Command].
 * Pure Kotlin: no Android types, so it is covered by unit tests.
 */
object CommandParser {

    private val wakeWords = listOf("hey myra", "myra", "please", "ji")

    private val modeKeywords = mapOf(
        ModeId.DRIVING to listOf("driving", "drive", "gaadi"),
        ModeId.SLEEP to listOf("sleep", "neend"),
        ModeId.WORK to listOf("work", "office"),
        ModeId.GAME to listOf("game", "gaming"),
    )

    private val offWords = listOf("off", "band", "bandh", "disable", "khatam")
    private val stopPhrases = listOf("voice band", "chup ho jao", "chup raho", "bolna band", "ruk jao", "stop")
    private val settingsVerbs = listOf("kholo", "khol", "open", "dikhao", "dikha", "launch")
    private val readVerbs = listOf("padho", "padh", "batao", "read", "sunao", "dikhao", "dikha")
    private val reminderWords = listOf("reminder", "reminders", "remind", "yaad dilana", "yaad dila", "alarm")
    private val messageWords = listOf("reply", "draft", "bhejo", "send karo", "call karo", "call kar", "message bhej")
    private val timeWords = listOf("time", "samay", "kitne baje", "baje kya")
    private val greetWords = listOf("kya haal", "hello", "namaste", "kaise ho", "how are you", "hi")

    private val openPrefix = Regex("^(?:open|launch)\\s+(.+)$")
    private val openSuffix = Regex("^(.+?)\\s+(?:kholo|khol do|kholiye|open karo|launch karo|chalu karo|chalao)$")

    fun parse(input: String): Command {
        val raw = input.trim()
        val t = normalize(raw)
        if (t.isEmpty()) return Command.Unknown(raw)

        detectMode(t)?.let { mode ->
            val wantsOff = offWords.any { hasWord(t, it) }
            return Command.SetMode(mode, enabled = !wantsOff)
        }
        if (stopPhrases.any { containsPhrase(t, it) }) return Command.StopSpeaking
        if (hasWord(t, "settings") && settingsVerbs.any { hasWord(t, it) }) return Command.OpenSettings
        if (hasWord(t, "notification") || hasWord(t, "notifications")) {
            if (readVerbs.any { hasWord(t, it) }) return Command.ReadNotifications
        }
        if (reminderWords.any { containsPhrase(t, it) }) {
            return Command.Unsupported("Reminders aur alarm is build me abhi available nahi hain")
        }
        if (messageWords.any { containsPhrase(t, it) }) {
            return Command.Unsupported("Message reply aur call is build me abhi available nahi hain")
        }
        if (timeWords.any { containsPhrase(t, it) }) return Command.TellTime

        extractAppName(t)?.let { return Command.OpenApp(it) }

        if (greetWords.any { containsPhrase(t, it) }) return Command.Greet
        return Command.Unknown(raw)
    }

    internal fun normalize(input: String): String {
        var s = input.lowercase().replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
        for (w in wakeWords) s = s.replace(Regex("\\b${Regex.escape(w)}\\b"), " ")
        return s.replace(Regex("\\s+"), " ").trim()
    }

    private fun detectMode(t: String): ModeId? {
        // A mode keyword only counts when the sentence also says "mode" or on/off, so "game kholo" opens an app.
        val hasModeContext = hasWord(t, "mode") || hasWord(t, "on") || offWords.any { hasWord(t, it) }
        if (!hasModeContext) return null
        return modeKeywords.entries.firstOrNull { (_, words) -> words.any { hasWord(t, it) } }?.key
    }

    private fun extractAppName(t: String): String? {
        openPrefix.find(t)?.let { return it.groupValues[1].trim().ifEmpty { null } }
        openSuffix.find(t)?.let { return it.groupValues[1].trim().ifEmpty { null } }
        return null
    }

    private fun hasWord(text: String, word: String): Boolean =
        Regex("(^|\\s)${Regex.escape(word)}(\\s|$)").containsMatchIn(text)

    private fun containsPhrase(text: String, phrase: String): Boolean =
        hasWord(text, phrase)
}
