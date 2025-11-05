package com.fivestar.cryptostockanalyzer.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [AssetSnapshotEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class CryptoStockDatabase : RoomDatabase() {
    abstract fun assetSnapshotDao(): AssetSnapshotDao
}
