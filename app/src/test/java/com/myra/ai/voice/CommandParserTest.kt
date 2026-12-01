package com.myra.ai.voice

import com.myra.ai.smart.ModeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {

    @Test
    fun openAppInHinglishSuffixForm() {
        assertEquals(Command.OpenApp("whatsapp"), CommandParser.parse("WhatsApp kholo."))
        assertEquals(Command.OpenApp("youtube"), CommandParser.parse("YouTube kholo"))
    }

    @Test
    fun openAppInEnglishPrefixForm() {
        assertEquals(Command.OpenApp("spotify"), CommandParser.parse("open Spotify"))
    }

    @Test
    fun settingsCommandIsNotTreatedAsAppName() {
        assertEquals(Command.OpenSettings, CommandParser.parse("Settings kholo."))
        assertEquals(Command.OpenSettings, CommandParser.parse("Alarm lagane ke liye mujhe settings dikhao"))
    }

    @Test
    fun wakeWordIsStripped() {
        assertEquals(Command.Greet, CommandParser.parse("Hey MYRA, kya haal hai?"))
    }

    @Test
    fun stopPhrasesStopSpeaking() {
        assertEquals(Command.StopSpeaking, CommandParser.parse("Voice band karo"))
        assertEquals(Command.StopSpeaking, CommandParser.parse("MYRA, chup ho jao"))
        assertEquals(Command.StopSpeaking, CommandParser.parse("stop"))
    }

    @Test
    fun modeOnAndOff() {
        assertEquals(Command.SetMode(ModeId.DRIVING, true), CommandParser.parse("Driving mode on karo"))
        assertEquals(Command.SetMode(ModeId.SLEEP, true), CommandParser.parse("Sleep mode on karo"))
        assertEquals(Command.SetMode(ModeId.GAME, true), CommandParser.parse("Game mode on karo"))
        assertEquals(Command.SetMode(ModeId.DRIVING, false), CommandParser.parse("driving mode band karo"))
    }

    @Test
    fun gameWithoutModeWordOpensApp() {
        assertEquals(Command.OpenApp("game"), CommandParser.parse("game kholo"))
    }

    @Test
    fun notificationReadRequest() {
        assertEquals(Command.ReadNotifications, CommandParser.parse("Aaj ke important notifications padho."))
    }

    @Test
    fun reminderIsReportedAsUnsupportedNotFaked() {
        val cmd = CommandParser.parse("Mujhe paanch minute baad yaad dilana")
        assertTrue(cmd is Command.Unsupported)
    }

    @Test
    fun replyIsReportedAsUnsupported() {
        val cmd = CommandParser.parse("Is message ka reply draft karo")
        assertTrue(cmd is Command.Unsupported)
    }

    @Test
    fun unknownCommandIsNotGuessed() {
        assertTrue(CommandParser.parse("xyzzy plugh") is Command.Unknown)
    }

    @Test
    fun emptyInputIsUnknown() {
        assertTrue(CommandParser.parse("   ") is Command.Unknown)
    }
}
