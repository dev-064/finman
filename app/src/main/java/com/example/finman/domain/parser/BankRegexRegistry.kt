package com.example.finman.domain.parser

import android.app.Notification
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.finman.data.local.datastore.AppPreferencesRepository
import com.example.finman.data.local.datastore.RegexRule
import com.example.finman.data.model.ParsedTransaction
import com.example.finman.data.model.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Parses transaction details (amount / credit-debit / merchant) out of a notification.
 * Uses universal regex rules -> no package whitelisting required.
 */
class BankRegexRegistry(private val prefsRepo: AppPreferencesRepository) {

    @Volatile
    private var cachedRule: RegexRule = DEFAULT_RULE

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    init {
        scope.launch {
            prefsRepo.regexRules.collect { rule -> cachedRule = rule }
        }
    }

    suspend fun parse(notification: StatusBarNotification): ParsedTransaction? {
        val rule = cachedRule
        val pkg = notification.packageName

        // Skip group-summary (phantom) notifications
        if (notification.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) {
            Log.d(TAG, "skip pkg=$pkg reason=group_summary")
            return null
        }

        val extras = notification.notification.extras
        val bigText = extras.getString(Notification.EXTRA_BIG_TEXT)
        val text = extras.getString(Notification.EXTRA_TEXT)
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val content = bigText ?: text
        if (content.isNullOrBlank()) {
            Log.d(TAG, "skip pkg=$pkg reason=no_text title=$title")
            return null
        }
        val fullText = "$title. $content"
        Log.d(TAG, "candidate pkg=$pkg text=$fullText")

        // Negative keyword filter
        val lower = fullText.lowercase()
        val hit = NEGATIVE_KEYWORDS.firstOrNull { lower.contains(it) }
        if (hit != null) {
            Log.d(TAG, "skip pkg=$pkg reason=negative_keyword($hit) text=${fullText.take(MAX_LOG_TEXT)}")
            return null
        }

        // Amount
        val amountMatch = Regex(rule.amount).find(fullText)
        if (amountMatch == null) {
            Log.d(TAG, "skip pkg=$pkg reason=no_amount_match rule=${rule.amount}")
            return null
        }
        val amount = amountMatch.groupValues[1].replace(",", "").toDoubleOrNull()
        if (amount == null) {
            Log.d(TAG, "skip pkg=$pkg reason=amount_not_number raw=${amountMatch.value}")
            return null
        }

        // Type
        val type = when {
            Regex(rule.typeDebit, RegexOption.IGNORE_CASE).containsMatchIn(fullText) -> TransactionType.DEBIT
            Regex(rule.typeCredit, RegexOption.IGNORE_CASE).containsMatchIn(fullText) -> TransactionType.CREDIT
            else -> {
                Log.d(TAG, "skip pkg=$pkg reason=no_type_keyword amount=$amount text=${fullText.take(MAX_LOG_TEXT)}")
                return null
            }
        }

        // Merchant (optional)
        val merchant = Regex(rule.merchant).find(fullText)
            ?.groupValues?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        Log.i(TAG, "parsed amount=$amount type=$type merchant=$merchant pkg=$pkg")

        return ParsedTransaction(
            amount = amount,
            type = type,
            merchant = merchant,
            sourcePackage = notification.packageName,
            rawText = fullText
        )
    }

    companion object {
        private const val TAG = "FinmanParse"
        private const val MAX_LOG_TEXT = 200

        private val NEGATIVE_KEYWORDS = listOf(
            "otp", "verification", "code", "failed", "insufficient",
            "reversed", "promo", "offer", "cashback"
        )

        /**
         * Amount prefix must cover what banks actually write: "₹", "Rs", "Rs.", "INR",
         * case-insensitive, and allow a non-breaking space (U+00A0) after the prefix —
         * Java's \s does not match NBSP. Kept in sync with
         * AppPreferences/PreferencesKeys.DEFAULT_REGEX_RULES_JSON ("amount").
         */
        internal const val AMOUNT_REGEX =
            "(?i)(?:\\u20b9|Rs\\.?|INR)[\\s\\u00A0]*([\\d,]+(?:\\.\\d{1,2})?)"

        internal val DEFAULT_RULE = RegexRule(
            amount = AMOUNT_REGEX,
            merchant = "(?:to|at|paid to)\\s+([A-Za-z0-9\\s&.-]+?)",
            typeDebit = "debited|paid|sent|spent|withdrawn",
            typeCredit = "credited|received|deposited|refund"
        )
    }
}
