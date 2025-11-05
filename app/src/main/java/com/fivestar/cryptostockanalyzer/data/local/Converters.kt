package com.fivestar.cryptostockanalyzer.data.local

import androidx.room.TypeConverter
import com.fivestar.cryptostockanalyzer.data.model.AssetType

class Converters {

    @TypeConverter
    fun fromAssetType(assetType: AssetType): String = assetType.name

    @TypeConverter
    fun toAssetType(name: String): AssetType = AssetType.valueOf(name)
}
