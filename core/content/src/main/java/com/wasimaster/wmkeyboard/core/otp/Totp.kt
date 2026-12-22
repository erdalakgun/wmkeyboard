package com.wasimaster.wmkeyboard.core.otp

import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * RFC 6238 TOTP support for accounts explicitly imported by the user.
 *
 * This class deliberately does not read data from other authenticator apps.
 * Callers are responsible for storing the decoded secret in an encrypted
 * device-local store; never log a [TotpAccount.secret].
 */
data class TotpAccount(
    val issuer: String,
    val accountName: String,
    val secret: ByteArray,
    val algorithm: String = "SHA1",
    val digits: Int = 6,
    val periodSeconds: Int = 30,
) {
    override fun equals(other: Any?): Boolean =
        other is TotpAccount &&
            issuer == other.issuer &&
            accountName == other.accountName &&
            secret.contentEquals(other.secret) &&
            algorithm == other.algorithm &&
            digits == other.digits &&
            periodSeconds == other.periodSeconds

    override fun hashCode(): Int = 31 * accountName.hashCode() + secret.contentHashCode()
}

data class TotpCode(val value: String, val secondsRemaining: Int)

object Totp {
    private const val BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    /** Parse an otpauth://totp URI copied or exported by an authenticator. */
    fun parseUri(uri: String): TotpAccount {
        val parsed = java.net.URI(uri)
        require(parsed.scheme.equals("otpauth", ignoreCase = true)) { "Not an otpauth URI" }
        require(parsed.host.equals("totp", ignoreCase = true)) { "Only TOTP accounts are supported" }

        val params = parsed.rawQuery.orEmpty().split('&')
            .filter { it.isNotBlank() }
            .associate { part ->
                val pieces = part.split('=', limit = 2)
                decode(pieces[0]) to decode(pieces.getOrElse(1) { "" })
            }
        val secretText = params["secret"] ?: error("The URI has no secret")
        val secret = decodeBase32(secretText)
        val label = decode(parsed.rawPath.orEmpty().removePrefix("/"))
        val labelParts = label.split(':', limit = 2)
        val pathIssuer = labelParts.firstOrNull().orEmpty().takeIf { labelParts.size == 2 }.orEmpty()
        val account = if (labelParts.size == 2) labelParts[1] else label
        val algorithm = params["algorithm"]?.uppercase() ?: "SHA1"
        require(algorithm in setOf("SHA1", "SHA256", "SHA512")) { "Unsupported TOTP algorithm" }
        val digits = params["digits"]?.toIntOrNull() ?: 6
        val period = params["period"]?.toIntOrNull() ?: 30
        require(digits in 6..8) { "TOTP digits must be 6, 7 or 8" }
        require(period in 1..300) { "Invalid TOTP period" }

        return TotpAccount(
            issuer = params["issuer"]?.takeIf { it.isNotBlank() } ?: pathIssuer,
            accountName = account,
            secret = secret,
            algorithm = algorithm,
            digits = digits,
            periodSeconds = period,
        )
    }

    /** Generate a code for the supplied wall-clock time in milliseconds. */
    fun generate(account: TotpAccount, nowMillis: Long = System.currentTimeMillis()): TotpCode {
        require(account.secret.isNotEmpty()) { "TOTP secret is empty" }
        require(account.digits in 6..8) { "TOTP digits must be 6, 7 or 8" }
        require(account.periodSeconds > 0) { "TOTP period must be positive" }
        val seconds = nowMillis / 1_000L
        val counter = seconds / account.periodSeconds
        val data = ByteArray(8) { index -> (counter ushr (56 - index * 8)).toByte() }
        val mac = Mac.getInstance("Hmac${account.algorithm}")
        mac.init(SecretKeySpec(account.secret, mac.algorithm))
        val hash = mac.doFinal(data)
        val offset = hash.last().toInt() and 0x0f
        val binary = ((hash[offset].toInt() and 0x7f) shl 24) or
            ((hash[offset + 1].toInt() and 0xff) shl 16) or
            ((hash[offset + 2].toInt() and 0xff) shl 8) or
            (hash[offset + 3].toInt() and 0xff)
        val modulus = when (account.digits) { 6 -> 1_000_000; 7 -> 10_000_000; else -> 100_000_000 }
        val code = (binary % modulus).toString().padStart(account.digits, '0')
        val remaining = account.periodSeconds - (seconds % account.periodSeconds).toInt()
        return TotpCode(code, remaining)
    }

    fun decodeBase32(value: String): ByteArray {
        val clean = value.uppercase().filterNot { it == ' ' || it == '-' || it == '=' }
        require(clean.isNotEmpty()) { "Base32 secret is empty" }
        val output = ArrayList<Byte>()
        var buffer = 0
        var bits = 0
        for (char in clean) {
            val digit = BASE32.indexOf(char)
            require(digit >= 0) { "Invalid Base32 secret" }
            buffer = (buffer shl 5) or digit
            bits += 5
            if (bits >= 8) {
                bits -= 8
                output += ((buffer ushr bits) and 0xff).toByte()
            }
        }
        return output.toByteArray()
    }

    private fun decode(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())
}
