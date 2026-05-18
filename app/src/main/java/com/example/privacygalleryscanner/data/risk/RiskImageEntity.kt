package com.example.privacygalleryscanner.data.risk

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class RiskImageStatus {
    PENDING,
    REVIEWED,
    IGNORED,
    MASKED,
}

@Entity(
    tableName = "risk_images",
    indices = [
        Index(value = ["mediaId"], unique = true),
        Index(value = ["status"]),
    ],
)
data class RiskImageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val mediaId: Long,
    val uri: String,
    val score: Float,
    val status: String,
    val detectedText: String?,
    val reasonsJson: String?,
    val createdAt: Long,
)
