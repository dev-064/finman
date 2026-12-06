data class TransactionParser(
    val regexRegistry: BankRegexRegistry
) {
    suspend fun parse(sbn: StatusBarNotification): ParsedTransaction? =
        regexRegistry.parse(sbn)
}