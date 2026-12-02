package de.yanneckreiss.mlkittutorial.core.di

import android.content.Context
import de.yanneckreiss.mlkittutorial.core.database.AppDatabase
import de.yanneckreiss.mlkittutorial.entry.data.local.EntryDao
import de.yanneckreiss.mlkittutorial.topup.data.TopUpDao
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
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.build(context)
    }

    @Provides
    @Singleton
    fun provideEntryDao(database: AppDatabase): EntryDao {
        return database.entryDao()
    }

    @Provides
    @Singleton
    fun provideTopUpDao(database: AppDatabase): TopUpDao = database.topUpDao()
}
