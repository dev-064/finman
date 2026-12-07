package com.example.finman.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_prefs")

class AppPreferencesRepository(private val context: Context) {

    val regexRules: Flow<RegexRule> = context.appDataStore.data
        .map { prefs -> parseRegexRule(prefs[PreferencesKeys.REGEX_RULES] ?: PreferencesKeys.DEFAULT_REGEX_RULES_JSON) }
        .distinctUntilChanged()

    suspend fun updateRegexRules(rule: RegexRule) {
        context.appDataStore.edit { it[PreferencesKeys.REGEX_RULES] = ruleToJson(rule) }
    }

    val customCategories: Flow<List<String>> = context.appDataStore.data
        .map { prefs -> parseCategories(prefs[PreferencesKeys.CUSTOM_CATEGORIES] ?: "[]") }
        .distinctUntilChanged()

    suspend fun addCustomCategory(category: String) {
        context.appDataStore.edit { prefs ->
            val current = parseCategories(prefs[PreferencesKeys.CUSTOM_CATEGORIES] ?: "[]")
            if (category !in current) {
                prefs[PreferencesKeys.CUSTOM_CATEGORIES] = listToJson(current + category)
            }
        }
    }

    val onboardingComplete: Flow<Boolean> = context.appDataStore.data
        .map { it[PreferencesKeys.ONBOARDING_COMPLETE] ?: false }
        .distinctUntilChanged()

    suspend fun setOnboardingComplete(complete: Boolean) {
        context.appDataStore.edit { it[PreferencesKeys.ONBOARDING_COMPLETE] = complete }
    }

    private fun parseRegexRule(json: String): RegexRule {
        val o = JSONObject(json)
        return RegexRule(
            amount = o.getString("amount"),
            merchant = o.getString("merchant"),
            typeDebit = o.getString("typeDebit"),
            typeCredit = o.getString("typeCredit")
        )
    }

    private fun ruleToJson(rule: RegexRule): String = JSONObject()
        .put("amount", rule.amount)
        .put("merchant", rule.merchant)
        .put("typeDebit", rule.typeDebit)
        .put("typeCredit", rule.typeCredit)
        .toString()

    private fun parseCategories(json: String): List<String> {
        val arr = JSONArray(json)
        return List(arr.length()) { arr.getString(it) }
    }

    private fun listToJson(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }
}
