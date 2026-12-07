package com.example.finman.data.local.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferencesKeys {
    val REGEX_RULES = stringPreferencesKey("regex_rules")
    val CUSTOM_CATEGORIES = stringPreferencesKey("custom_categories")
    val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")

    // Universal regex patterns applied to every notification (no per-package whitelisting).
    val DEFAULT_REGEX_RULES_JSON: String = """
        {
          "amount": "(?i)(?:\\u20b9|Rs\\.?|INR)[\\s\\u00A0]*([\\d,]+(?:\\.\\d{1,2})?)",
          "merchant": "(?:to|at|paid to)\\s+([A-Za-z0-9\\s&.-]+?)(?:\\.|\\s+via|\\s+on|$)",
          "typeDebit": "debited|paid|sent|spent|withdrawn",
          "typeCredit": "credited|received|deposited|refund"
        }
    """.trimIndent()
}