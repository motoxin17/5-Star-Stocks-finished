package com.fivestar.cryptostockanalyzer.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fivestar.cryptostockanalyzer.data.model.AssetType

@Entity(tableName = "asset_snapshots")
data class AssetSnapshotEntity(
    @PrimaryKey(autoGenerate = true)
    val snapshotId: Long = 0,
    @ColumnInfo(name = "asset_id")
    val assetId: String,
    val name: String,
    val symbol: String,
    @ColumnInfo(name = "asset_type")
    val assetType: AssetType,
    val price: Double,
    @ColumnInfo(name = "change_24h")
    val change24h: Double,
    @ColumnInfo(name = "change_7d")
    val change7d: Double?,
    @ColumnInfo(name = "change_14d")
    val change14d: Double?,
    @ColumnInfo(name = "change_30d")
    val change30d: Double?,
    @ColumnInfo(name = "performance_score")
    val performanceScore: Double,
    @ColumnInfo(name = "image_url")
    val imageUrl: String?,
    @ColumnInfo(name = "captured_at")
    val capturedAt: Long
)
