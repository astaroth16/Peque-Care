package com.pequecare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vaccine_records",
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
        Index(value = ["childId", "catalogKey"]),
        Index(value = ["childId", "recommendedAgeMonths"])
    ]
)
data class VaccineRecordEntity(
    @PrimaryKey
    val id: String,
    val childId: String,
    val catalogKey: String? = null, // Clave oficial del Calendario Nacional AR o null si es adicional
    val name: String,
    val doseLabel: String, // "Única dosis", "1.ª dosis", "2.ª dosis", "Refuerzo", etc.
    val recommendedAgeMonths: Int = 0, // 0 = Recién nacido, 2, 3, 4, 5, 6, 7, 12, 15, 18, 60, 132
    val stageLabel: String = "", // "Recién nacido", "2 meses", "15 a 18 meses", "5 años", "11 años", "Adicional"
    val protectsAgainst: String = "",
    val status: String = "pendiente", // "aplicada" | "pendiente"
    val appliedDate: String? = null, // Formato: YYYY-MM-DD
    val lotNumber: String = "",
    val healthCenter: String = "",
    val isOptional: Boolean = false,
    val notes: String? = null
)
