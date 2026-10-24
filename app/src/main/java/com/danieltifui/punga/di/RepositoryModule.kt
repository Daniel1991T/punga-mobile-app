package com.danieltifui.punga.di

import com.danieltifui.punga.domain.repository.RoomTransactionRepository
import com.danieltifui.punga.domain.repository.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(
        impl: RoomTransactionRepository
    ): TransactionRepository
}