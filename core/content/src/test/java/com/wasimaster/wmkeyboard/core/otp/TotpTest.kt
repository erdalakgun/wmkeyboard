package com.wasimaster.wmkeyboard.core.otp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TotpTest {
    @Test fun matchesRfc6238Sha1EightDigitVector() {
        val account = TotpAccount(
            issuer = "RFC",
            accountName = "test",
            secret = "12345678901234567890".toByteArray(),
            digits = 8,
        )
        assertEquals("94287082", Totp.generate(account, nowMillis = 59_000L).value)
    }

    @Test fun parsesAnAuthenticatorOtpAuthUri() {
        val account = Totp.parseUri(
            "otpauth://totp/Example%3Ajane%40example.com?secret=JBSWY3DPEHPK3PXP&issuer=Example&algorithm=SHA1&digits=6&period=30",
        )
        assertEquals("Example", account.issuer)
        assertEquals("jane@example.com", account.accountName)
        assertEquals(6, account.digits)
        assertEquals(30, account.periodSeconds)
        assertEquals("SHA1", account.algorithm)
    }

    @Test fun reportsSecondsUntilTheNextCode() {
        val account = TotpAccount("Example", "jane", byteArrayOf(1, 2, 3))
        assertEquals(30, Totp.generate(account, nowMillis = 0L).secondsRemaining)
        assertEquals(1, Totp.generate(account, nowMillis = 29_000L).secondsRemaining)
    }

    @Test fun rejectsInvalidBase32AndUnsupportedOtpAuthTypes() {
        assertThrows(IllegalArgumentException::class.java) { Totp.decodeBase32("NOT*BASE32") }
        assertThrows(IllegalArgumentException::class.java) {
            Totp.parseUri("otpauth://hotp/Example:user?secret=JBSWY3DPEHPK3PXP")
        }
    }
}
