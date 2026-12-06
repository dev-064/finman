object PreferencesKeys {
    // JSON string: List<RegexRule> - universal rules applied to all notifications
    val REGEX_RULES = stringPreferencesKey("regex_rules")

    // JSON string: List<String> custom categories
    val CUSTOM_CATEGORIES = stringPreferencesKey("custom_categories")

    // Boolean: onboarding completed
    val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")

    // Default regex rules seeded on first install - universal patterns for SMS/notification parsing
    const val DEFAULT_REGEX_RULES_JSON = """{
          "amount": "₹\\s*([\d,]+(?:\.\d{1,2})?)",
          "merchant": "(?:to|at|paid to)\\s+([A-Za-z0-9\\s&.-]+?)(?:\\.|\\s+via|\\s+on|$)",
          "typeDebit": "debited|paid|sent",
          "typeCredit": "credited|received"
        }""".trimIndent()
}