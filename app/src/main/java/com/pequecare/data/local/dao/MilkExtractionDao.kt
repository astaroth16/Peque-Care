package com.pequecare.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pequecare.data.local.entity.MilkExtractionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MilkExtractionDao {
    @Query("SELECT * FROM milk_extractions WHERE childId = :childId ORDER BY date DESC, time DESC")
    fun getExtractions(childId: String): Flow<List<MilkExtractionEntity>>

    @Query("SELECT * FROM milk_extractions WHERE childId = :childId ORDER BY date DESC, time DESC")
    suspend fun getExtractionsOnce(childId: String): List<MilkExtractionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: MilkExtractionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<MilkExtractionEntity>)

    @Query("SELECT * FROM milk_extractions ORDER BY date DESC, time DESC")
    suspend fun getAllRecordsOnce(): List<MilkExtractionEntity>

    @Query("DELETE FROM milk_extractions WHERE childId = :childId")
    suspend fun deleteByChildId(childId: String)

    @Update
    suspend fun update(record: MilkExtractionEntity)

    @Delete
    suspend fun delete(record: MilkExtractionEntity)
}
