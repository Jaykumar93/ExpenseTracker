package com.tide.capture

import android.content.Context
import com.tide.domain.repo.HabitRepository
import com.tide.domain.repo.SettingsRepository
import com.tide.domain.repo.TransactionRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** Lets receivers, services and workers (which Hilt does not construct) reach the singletons. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface CaptureEntryPoint {
    fun orchestrator(): CaptureOrchestrator
    fun scanner(): InboxScanner
    fun transactions(): TransactionRepository
    fun habits(): HabitRepository
    fun settings(): SettingsRepository
    fun database(): com.tide.data.db.TideDatabase

    companion object {
        fun get(context: Context): CaptureEntryPoint =
            EntryPointAccessors.fromApplication(context.applicationContext, CaptureEntryPoint::class.java)
    }
}
