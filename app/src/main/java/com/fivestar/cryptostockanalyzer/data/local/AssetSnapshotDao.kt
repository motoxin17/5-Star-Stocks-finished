package com.fivestar.cryptostockanalyzer.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fivestar.cryptostockanalyzer.data.model.AssetType
import kotlinx.coroutines.flow.Flow

@Dao
interface AssetSnapshotDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSnapshots(snapshots: List<AssetSnapshotEntity>)

    @Query(
        """
        SELECT * FROM asset_snapshots
        WHERE asset_id = :assetId
        ORDER BY captured_at DESC
        LIMIT 1 OFFSET 1
        """
    )
    suspend fun getPreviousSnapshot(assetId: String): AssetSnapshotEntity?

    @Query(
        """
        SELECT * FROM asset_snapshots
        WHERE captured_at IN (
            SELECT MAX(captured_at)
            FROM asset_snapshots
            GROUP BY asset_id
        )
        """
    )
    fun observeLatestSnapshots(): Flow<List<AssetSnapshotEntity>>

    @Query(
        """
        SELECT * FROM asset_snapshots
        WHERE captured_at IN (
            SELECT MAX(captured_at)
            FROM asset_snapshots
            GROUP BY asset_id
        )
        """
    )
    suspend fun getLatestSnapshots(): List<AssetSnapshotEntity>

    @Query(
        """
        DELETE FROM asset_snapshots
        WHERE captured_at < :olderThan
        """
    )
    suspend fun deleteOlderThan(olderThan: Long)

    @Query(
        """
        SELECT MAX(captured_at) FROM asset_snapshots
        WHERE asset_type = :assetType
        """
    )
    suspend fun getLatestTimestampForType(assetType: AssetType): Long?
}
