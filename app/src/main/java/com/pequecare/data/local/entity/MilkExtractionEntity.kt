package com.pequecare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "milk_extractions",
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
data class MilkExtractionEntity(
    @PrimaryKey
    val id: String,
    val childId: String,
    val date: String, // Formato: YYYY-MM-DD
    val time: String, // Formato: HH:mm
    val side: String = "ambos", // "ambos" | "izquierdo" | "derecho"
    val leftAmountMl: Int = 0,
    val rightAmountMl: Int = 0,
    val totalAmountMl: Int = 0,
    val durationMinutes: Int = 0,
    val storageLocation: String = "heladera", // "ambiente" | "heladera" | "congelador" | "freezer" | "consumida"
    val expirationDate: String = "", // Formato: YYYY-MM-DD o YYYY-MM-DD HH:mm
    val status: String = "almacenada", // "almacenada" | "consumida" | "descartada"
    val notes: String? = null
)
