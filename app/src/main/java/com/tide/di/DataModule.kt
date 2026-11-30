package com.tide.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.tide.data.db.CandidateDao
import com.tide.data.db.CategoryDao
import com.tide.data.db.HabitDao
import com.tide.data.db.MerchantDao
import com.tide.data.db.SeenKeyDao
import com.tide.data.db.TideDatabase
import com.tide.data.db.TxnDao
import com.tide.data.db.UnreadableDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides @Singleton
    fun database(@ApplicationContext context: Context): TideDatabase = TideDatabase.build(context)

    @Provides fun txnDao(db: TideDatabase): TxnDao = db.txns()
    @Provides fun categoryDao(db: TideDatabase): CategoryDao = db.categories()
    @Provides fun merchantDao(db: TideDatabase): MerchantDao = db.merchants()
    @Provides fun habitDao(db: TideDatabase): HabitDao = db.habits()
    @Provides fun candidateDao(db: TideDatabase): CandidateDao = db.candidates()
    @Provides fun unreadableDao(db: TideDatabase): UnreadableDao = db.unreadable()
    @Provides fun seenKeyDao(db: TideDatabase): SeenKeyDao = db.seenKeys()

    @Provides @Singleton
    fun preferences(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(produceFile = { context.preferencesDataStoreFile("settings") })
}
