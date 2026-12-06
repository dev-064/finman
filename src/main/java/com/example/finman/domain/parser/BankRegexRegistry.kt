class BankRegexRegistry @Inject constructor(
    private val prefsRepo: AppPreferencesRepository
) {
    private var cachedRules: RegexRule = RegexRule(
        amount = "₹\\s*([\\d,]+(?:\\.\\d{1,2})?)",
        merchant = "(?:to|at|paid to)\\s+([A-Za-z0-9\\s&.-]+?)(?:\\.|\\s+via|\\s+on|$)",
        typeDebit = "debited|paid|sent",
        typeCredit = "credited|received"
    )
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    init {
        scope.launch {
            prefsRepo.regexRules.collect { rules ->
                // Use first available rule, or default if none
                cachedRules = rules.values().first() ?: cachedRules
            }
        }
    }

    suspend fun parse(notification: StatusBarNotification): ParsedTransaction? {
        // Use universal rules - no package filtering needed
        val rule = cachedRules

        val bundle = notification.notification.extras
        val bigText = bundle.getString(Notification.EXTRA_BIG_TEXT)
        val text = bundle.getString(Notification.EXTRA_TEXT)
        val title = bundle.getString(Notification.EXTRA_TITLE) ?: ""

        val content = bigText ?: text ?: return null
        val fullText = "$title. $content"

        // Skip group summary notifications (phantom transactions)
        if ((notification.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
            return null
        }

        // Negative filter: OTP, failed, promo, verification
        val lower = fullText.lowercase()
        val negativeKeywords = listOf("otp", "verification", "code", "failed", "insufficient", "reversed", "promo", "offer", "cashback")
        if (negativeKeywords.any { lower.contains(it) }) {
            return null
        }

        // Extract amount
        val amountMatch = Regex(rule.amount).find(fullText)
            ?: return null
        val amountStr = amountMatch.groupValues[1].replace(",", "")
        val amount = amountStr.toDoubleOrNull() ?: return null

        // Determine type (credit/debit)
        val type = when {
            Regex(rule.typeDebit, RegexOption.IGNORE_CASE).containsMatchIn(fullText) -> TransactionType.DEBIT
            Regex(rule.typeCredit, RegexOption.IGNORE_CASE).containsMatchIn(fullText) -> TransactionType.CREDIT
            else -> return null // Unknown type
        }

        // Extract merchant (optional)
        val merchant = Regex(rule.merchant).find(fullText)?.groupValues?.get(1)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        return ParsedTransaction(
            amount = amount,
            type = type,
            merchant = merchant,
            sourcePackage = notification.packageName,
            rawText = fullText
        )
    }
}