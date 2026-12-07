package com.dev064.finman.di

import android.content.Context
import com.dev064.finman.data.local.datastore.AppPreferencesRepository
import com.dev064.finman.data.local.db.AppDatabase
import com.dev064.finman.data.transactionrepository.TransactionRepository
import com.dev064.finman.data.transactionrepository.TransactionRepositoryImpl
import com.dev064.finman.domain.parser.BankRegexRegistry
import com.dev064.finman.domain.usecase.DeleteTransactionUseCase
import com.dev064.finman.domain.usecase.ExportTransactionsUseCase
import com.dev064.finman.domain.usecase.GetMonthlySummaryUseCase
import com.dev064.finman.domain.usecase.GetTransactionsUseCase
import com.dev064.finman.domain.usecase.SaveTransactionUseCase
import com.dev064.finman.presentation.overlay.OverlayLauncher
import com.dev064.finman.presentation.overlay.OverlayLauncherImpl

class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val appDatabase: AppDatabase = AppDatabase.getDatabase(appContext)
    val transactionRepository: TransactionRepository =
        TransactionRepositoryImpl(appDatabase.transactionDao())
    val preferencesRepository: AppPreferencesRepository = AppPreferencesRepository(appContext)
    val bankRegexRegistry: BankRegexRegistry = BankRegexRegistry(preferencesRepository)
    val overlayLauncher: OverlayLauncher = OverlayLauncherImpl(appContext)

    val saveTransaction = SaveTransactionUseCase(transactionRepository)
    val getTransactions = GetTransactionsUseCase(transactionRepository)
    val getMonthlySummary = GetMonthlySummaryUseCase(transactionRepository)
    val exportTransactions = ExportTransactionsUseCase(transactionRepository, appContext)
    val deleteTransaction = DeleteTransactionUseCase(transactionRepository)
}
