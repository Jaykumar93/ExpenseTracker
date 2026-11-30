package com.tide.di

import com.tide.data.repo.CategoryRepositoryImpl
import com.tide.data.repo.HabitRepositoryImpl
import com.tide.data.repo.MerchantRepositoryImpl
import com.tide.data.repo.SettingsRepositoryImpl
import com.tide.data.repo.TransactionRepositoryImpl
import com.tide.domain.parse.DefaultMessageParser
import com.tide.domain.parse.MessageParser
import com.tide.domain.repo.CategoryRepository
import com.tide.domain.repo.HabitRepository
import com.tide.domain.repo.MerchantRepository
import com.tide.domain.repo.SettingsRepository
import com.tide.domain.repo.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun transactions(impl: TransactionRepositoryImpl): TransactionRepository
    @Binds @Singleton abstract fun categories(impl: CategoryRepositoryImpl): CategoryRepository
    @Binds @Singleton abstract fun merchants(impl: MerchantRepositoryImpl): MerchantRepository
    @Binds @Singleton abstract fun habits(impl: HabitRepositoryImpl): HabitRepository
    @Binds @Singleton abstract fun settings(impl: SettingsRepositoryImpl): SettingsRepository
    @Binds @Singleton abstract fun parser(impl: DefaultMessageParser): MessageParser
}
