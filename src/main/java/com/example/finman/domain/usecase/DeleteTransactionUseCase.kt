class DeleteTransactionUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(transaction: TransactionEntity) = repository.delete(transaction)
}