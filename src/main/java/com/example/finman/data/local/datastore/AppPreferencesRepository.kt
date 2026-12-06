class AppPreferencesRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val dataStore: DataStore<Preferences> = context.preferencesDataStore("app_prefs")

    // Regex rules - universal rules applied to all notifications
    val regexRules: Flow<Map<String, RegexRule>> = dataStore.data
        .map { prefs ->
            val json = prefs[PreferencesKeys.REGEX_RULES] ?: PreferencesKeys.DEFAULT_REGEX_RULES_JSON
            parseRegexRules(json)
        }
        .distinctUntilChanged()

    suspend fun updateRegexRules(rules: Map<String, RegexRule>) {
        dataStore.edit { it[PreferencesKeys.REGEX_RULES] = toJson(rules) }
    }

    // Custom categories
    val customCategories: Flow<List<String>> = dataStore.data
        .map { prefs ->
            val json = prefs[PreferencesKeys.CUSTOM_CATEGORIES] ?: "[]"
            parseCategories(json)
        }
        .distinctUntilChanged()

    suspend fun addCustomCategory(category: String) {
        dataStore.edit { prefs ->
            val current = prefs[PreferencesKeys.CUSTOM_CATEGORIES]?.let { parseCategories(it) } ?: emptyList()
            if (category !in current) {
                it[PreferencesKeys.CUSTOM_CATEGORIES] = toJson(current + category)
            }
        }
    }

    // Onboarding flag
    val onboardingComplete: Flow<Boolean> = dataStore.data
        .map { it[PreferencesKeys.ONBOARDING_COMPLETE] ?: false }
        .distinctUntilChanged()

    suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { it[PreferencesKeys.ONBOARDING_COMPLETE] = complete }
    }
}