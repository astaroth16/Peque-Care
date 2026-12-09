package com.pequecare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "baby_feedings",
    foreignKeys = [
        ForeignKey(
            entity = ChildProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["childId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["childId"]),
        Index(value = ["date"]),
        Index(value = ["childId", "date", "time"])
    ]
)
data class BabyFeedingEntity(
    @PrimaryKey
    val id: String,
    val childId: String,
    val date: String, // Formato: YYYY-MM-DD
    val time: String, // Formato: HH:mm
    val feedingType: String, // "lactancia" | "formula" | "leche_extraida" | "leche_vaca"
    val breastSide: String? = null, // "izquierdo" | "derecho" | "ambos"
    val leftDurationMinutes: Int = 0,
    val rightDurationMinutes: Int = 0,
    val totalDurationMinutes: Int = 0,
    val amountMl: Int? = null,
    val formulaBrand: String = "",
    val notes: String? = null
)
