@Serializable
data class RegexRule(
    val amount: String,
    val merchant: String,
    val typeDebit: String,
    val typeCredit: String
)