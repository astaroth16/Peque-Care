package com.pequecare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "diaper_care_records",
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
data class DiaperCareEntity(
    @PrimaryKey
    val id: String,
    val childId: String,
    val date: String, // Formato: YYYY-MM-DD
    val time: String, // Formato: HH:mm
    val recordCategory: String = "panal", // "panal" | "cuidado"
    val diaperType: String = "", // "mojado" | "sucio" | "mixto" | "seco"
    val stoolColor: String = "", // "meconio" | "mostaza" | "verdoso" | "marron" | "alerta"
    val stoolConsistency: String = "", // "liquida" | "blanda" | "pastosa" | "dura"
    val rashPresent: Boolean = false,
    val careSubtype: String = "", // "vitamina_d" | "bano" | "cordon" | "tummy_time" | "colicos" | "hito"
    val durationMinutes: Int = 0,
    val notes: String? = null
)
