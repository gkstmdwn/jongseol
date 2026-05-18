package com.example.privacygalleryscanner.data.risk

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RiskImageEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class RiskImageDatabase : RoomDatabase() {
    abstract fun riskImageDao(): RiskImageDao
}
