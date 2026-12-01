package com.myra.ai.smart

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModePolicyTest {

    @Test
    fun sleepMutesEverything() {
        assertFalse(ModePolicy.speechAllowed(ModeId.SLEEP))
        assertFalse(ModePolicy.shouldSpeakNotification(ModeId.SLEEP, "com.whatsapp", urgent = true))
    }

    @Test
    fun drivingSpeaksMessagingApps() {
        assertTrue(ModePolicy.shouldSpeakNotification(ModeId.DRIVING, "com.whatsapp", urgent = false))
        assertFalse(ModePolicy.shouldSpeakNotification(ModeId.DRIVING, "com.example.shop", urgent = false))
    }

    @Test
    fun otpLikeContentIsDetected() {
        assertTrue(ModePolicy.looksLikeOtp("Bank", "Your OTP is 482913"))
        assertFalse(ModePolicy.looksLikeOtp("Friend", "Dinner at 8"))
    }

    @Test
    fun urgentKeywordsAreDetected() {
        assertTrue(ModePolicy.isUrgent("Mom", "urgent call me"))
        assertFalse(ModePolicy.isUrgent("Mom", "good night"))
    }
}
