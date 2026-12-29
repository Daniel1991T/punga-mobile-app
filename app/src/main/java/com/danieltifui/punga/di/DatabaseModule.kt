package com.danieltifui.punga.di

import android.content.Context
import androidx.room.Room
import com.danieltifui.punga.data.local.Migrations
import com.danieltifui.punga.data.local.PungaDatabase
import com.danieltifui.punga.data.local.SalaryDao
import com.danieltifui.punga.data.local.StatementDao
import com.danieltifui.punga.data.local.TagDao
import com.danieltifui.punga.data.local.TransactionDao
import com.danieltifui.punga.data.local.UserRuleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PungaDatabase =
        Room.databaseBuilder(context, PungaDatabase::class.java, "punga.db")
            .addMigrations(Migrations.V1_TO_V2, Migrations.V2_TO_V3, Migrations.V3_TO_V4, Migrations.V4_TO_V5, Migrations.V5_TO_V6, Migrations.V6_TO_V7)
            .build()

    @Provides
    fun provideTransactionDao(db: PungaDatabase): TransactionDao = db.transactionDao()

    @Provides
    fun provideUserRuleDao(db: PungaDatabase): UserRuleDao = db.userRuleDao()

    @Provides
    fun provideTagDao(db: PungaDatabase): TagDao = db.tagDao()

    @Provides
    fun provideStatementDao(db: PungaDatabase): StatementDao = db.statementDao()

    @Provides
    fun provideSalaryDao(db: PungaDatabase): SalaryDao = db.salaryDao()
}