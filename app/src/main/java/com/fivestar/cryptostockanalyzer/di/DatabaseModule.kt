package com.fivestar.cryptostockanalyzer.di

import android.content.Context
import androidx.room.Room
import com.fivestar.cryptostockanalyzer.data.local.AssetSnapshotDao
import com.fivestar.cryptostockanalyzer.data.local.CryptoStockDatabase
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
    fun provideDatabase(
        @ApplicationContext context: Context
    ): CryptoStockDatabase {
        return Room.databaseBuilder(
            context,
            CryptoStockDatabase::class.java,
            "crypto_stock_database"
        ).fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideAssetSnapshotDao(
        database: CryptoStockDatabase
    ): AssetSnapshotDao = database.assetSnapshotDao()
}
