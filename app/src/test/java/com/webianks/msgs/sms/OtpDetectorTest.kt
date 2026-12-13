package com.webianks.msgs.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OtpDetectorTest {

    @Test
    fun findsPlainCode() {
        assertEquals("482913", OtpDetector.find("Your verification code is 482913. Don't share it."))
    }

    @Test
    fun findsSplitCode() {
        assertEquals("123456", OtpDetector.find("123-456 is your login code"))
        assertEquals("654321", OtpDetector.find("Use OTP 654 321 to continue"))
    }

    @Test
    fun ignoresMessagesWithoutKeyword() {
        assertNull(OtpDetector.find("See you at 1830 near gate 4521"))
    }

    @Test
    fun ignoresAmountsAndLongNumbers() {
        assertNull(OtpDetector.find("Your code: paid 1,250.00 to 9876543210"))
    }

    @Test
    fun skipsShortNumbersBeforeTheCode() {
        assertEquals("7731", OtpDetector.find("Use PIN 7731 within 5 minutes"))
    }
}
