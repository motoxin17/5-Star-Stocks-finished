package com.fivestar.cryptostockanalyzer.data.mapper

import com.fivestar.cryptostockanalyzer.data.local.AssetSnapshotEntity
import com.fivestar.cryptostockanalyzer.data.model.FinancialAsset
import com.fivestar.cryptostockanalyzer.data.model.FinancialAssetMetrics

fun FinancialAsset.toEntity(): AssetSnapshotEntity = AssetSnapshotEntity(
    assetId = id,
    name = name,
    symbol = symbol,
    assetType = type,
    price = price,
    change24h = change24hPercent,
    change7d = metrics.change7dPercent,
    change14d = metrics.change14dPercent,
    change30d = metrics.change30dPercent,
    performanceScore = performanceScore,
    imageUrl = imageUrl,
    capturedAt = lastUpdated
)

fun AssetSnapshotEntity.toDomain(): FinancialAsset = FinancialAsset(
    id = assetId,
    name = name,
    symbol = symbol,
    type = assetType,
    price = price,
    change24hPercent = change24h,
    metrics = FinancialAssetMetrics(
        change7dPercent = change7d,
        change14dPercent = change14d,
        change30dPercent = change30d
    ),
    performanceScore = performanceScore,
    imageUrl = imageUrl,
    lastUpdated = capturedAt
)
