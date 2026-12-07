package com.example.finman.domain.parser

import com.example.finman.data.local.datastore.PreferencesKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Guards the amount regex against the real-world bank wordings. Both copies of the rule
 * (BankRegexRegistry.AMOUNT_REGEX and PreferencesKeys.DEFAULT_REGEX_RULES_JSON) must behave
 * identically, otherwise installed apps keep the stale DataStore rule.
 */
class AmountRegexTest {

    private val kotlinRule: String = BankRegexRegistry.DEFAULT_RULE.amount
    private val jsonRule: String = amountPatternFromPreferencesJson()

    private val matching = listOf(
        "HDFC Bank. Rs 500 debited from A/c XX1234" to "500",
        "HDFC Bank. Rs. 1,250.50 debited from A/c XX1234" to "1,250.50",
        "INR 500 debited" to "500",
        "Rs 99 debited via UPI" to "99",
        "\u20b9500 debited" to "500",
        "\u20b9 1,00,000 credited" to "1,00,000",
        // non-breaking space after the currency symbol
        "\u20b9\u00a0500 debited" to "500",
        "Account debited by Rs 12,34,567.89" to "12,34,567.89"
    )

    private val notMatching = listOf(
        "500 debited",                       // no currency prefix
        "Your OTP is 123456",                // no amount
        "Rs debited",                        // prefix, no number
        "Amount: 1,250.50 debited"           // bare number
    )

    @Test
    fun kotlinRuleMatchesRealBankText() = assertRule(kotlinRule)

    @Test
    fun preferencesJsonRuleMatchesRealBankText() = assertRule(jsonRule)

    @Test
    fun bothCopiesOfRuleAreInSync() = assertEquals(kotlinRule, jsonRule)

    private fun assertRule(pattern: String) {
        val regex = Regex(pattern)
        matching.forEach { (text, expectedGroup) ->
            val match = regex.find(text)
            assertNotNull("expected match for: $text with rule: $pattern", match)
            assertEquals(expectedGroup, match!!.groupValues[1])
        }
        notMatching.forEach { text ->
            assertNull("unexpected match for: $text with rule: $pattern", regex.find(text))
        }
    }

    private fun amountPatternFromPreferencesJson(): String {
        val raw = PreferencesKeys.DEFAULT_REGEX_RULES_JSON
        val rawPattern = Regex("\"amount\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
            .find(raw)
            ?.groupValues
            ?.get(1)
            ?: error("no amount pattern in PreferencesKeys.DEFAULT_REGEX_RULES_JSON")
        return decodeJsonEscapes(rawPattern)
    }

    /** Minimal JSON string-escape decoder: enough for \\, \", \n and \uXXXX. */
    private fun decodeJsonEscapes(raw: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    'u' -> {
                        sb.append(raw.substring(i + 2, i + 6).toInt(16).toChar())
                        i += 6
                    }
                    'n' -> { sb.append('\n'); i += 2 }
                    else -> { sb.append(next); i += 2 }
                }
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}
