package com.aditya.moneyish.di

import androidx.room.Room
import androidx.room.RoomDatabase
import com.aditya.moneyish.core.data.BudgetRepository
import com.aditya.moneyish.core.data.CategoryRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.database.BudgetDao
import com.aditya.moneyish.core.database.CategoryDao
import com.aditya.moneyish.core.database.CategorySeed
import com.aditya.moneyish.core.database.DbPassphraseManager
import com.aditya.moneyish.core.database.MoneyishDatabase
import com.aditya.moneyish.core.database.SettingsDao
import com.aditya.moneyish.core.database.TransactionDao
import com.aditya.moneyish.core.export.BackupManager
import com.aditya.moneyish.feature.home.AddEditViewModel
import com.aditya.moneyish.feature.home.HomeViewModel
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Koin dependency graph: encrypted database (SQLCipher, passphrase wrapped by
 * Android Keystore), DAOs, repositories, backup, and view models.
 */
val appModule = module {

    single { DbPassphraseManager(androidContext()) }

    single {
        System.loadLibrary("sqlcipher")
        Room.databaseBuilder(androidContext(), MoneyishDatabase::class.java, MoneyishDatabase.NAME)
            .openHelperFactory(SupportOpenHelperFactory(get<DbPassphraseManager>().getOrCreatePassphrase()))
            .addMigrations(*MoneyishDatabase.ALL_MIGRATIONS)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .addCallback(
                object : RoomDatabase.Callback() {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        CategorySeed.onCreate(db)
                    }

                    override fun onOpen(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("UPDATE categories SET icon = 'dots' WHERE id = 8")
                    }
                },
            )
            .build()
    }

    single<TransactionDao> { get<MoneyishDatabase>().transactionDao() }
    single<CategoryDao> { get<MoneyishDatabase>().categoryDao() }
    single<BudgetDao> { get<MoneyishDatabase>().budgetDao() }
    single<SettingsDao> { get<MoneyishDatabase>().settingsDao() }
    single<com.aditya.moneyish.core.database.RecurringBillDao> { get<MoneyishDatabase>().recurringBillDao() }
    single<com.aditya.moneyish.core.database.PinnedItemDao> { get<MoneyishDatabase>().pinnedItemDao() }

    single { TransactionRepository(get()) }
    single { CategoryRepository(get()) }
    single { BudgetRepository(get()) }
    single { SettingsRepository(get()) }
    single { com.aditya.moneyish.core.data.GoalRepository(get(), get(), androidContext()) }
    single { com.aditya.moneyish.core.data.RecurringBillRepository(get(), get()) }
    single { BackupManager(get()) }
    single { com.aditya.moneyish.core.export.AutoBackupManager(androidContext(), get(), get()) }

    viewModel { HomeViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { AddEditViewModel(get(), get(), get(), get()) }
    viewModel { com.aditya.moneyish.feature.activity.ActivityViewModel(get(), get(), get()) }
    viewModel { com.aditya.moneyish.feature.insights.InsightsViewModel(get(), get(), get(), get(), androidContext()) }
    viewModel { com.aditya.moneyish.feature.moneyflow.MoneyFlowViewModel(get(), get(), get()) }
    viewModel { com.aditya.moneyish.feature.settings.SettingsViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { com.aditya.moneyish.feature.onboarding.OnboardingViewModel(get(), get(), get(), get(), get()) }
}
