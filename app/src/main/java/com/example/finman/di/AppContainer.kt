package com.example.finman.di

import android.content.Context
import com.example.finman.data.local.datastore.AppPreferencesRepository
import com.example.finman.data.local.db.AppDatabase
import com.example.finman.data.transactionrepository.TransactionRepository
import com.example.finman.data.transactionrepository.TransactionRepositoryImpl
import com.example.finman.domain.parser.BankRegexRegistry
import com.example.finman.domain.usecase.DeleteTransactionUseCase
import com.example.finman.domain.usecase.ExportTransactionsUseCase
import com.example.finman.domain.usecase.GetMonthlySummaryUseCase
import com.example.finman.domain.usecase.GetTransactionsUseCase
import com.example.finman.domain.usecase.SaveTransactionUseCase
import com.example.finman.presentation.overlay.OverlayLauncher
import com.example.finman.presentation.overlay.OverlayLauncherImpl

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
