package com.pequecare.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pequecare.data.local.entity.DiaperCareEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaperCareDao {
    @Query("SELECT * FROM diaper_care_records WHERE childId = :childId ORDER BY date DESC, time DESC")
    fun getDiaperCareRecords(childId: String): Flow<List<DiaperCareEntity>>

    @Query("SELECT * FROM diaper_care_records WHERE childId = :childId ORDER BY date DESC, time DESC")
    suspend fun getDiaperCareRecordsOnce(childId: String): List<DiaperCareEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: DiaperCareEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<DiaperCareEntity>)

    @Query("SELECT * FROM diaper_care_records ORDER BY date DESC, time DESC")
    suspend fun getAllRecordsOnce(): List<DiaperCareEntity>

    @Query("DELETE FROM diaper_care_records WHERE childId = :childId")
    suspend fun deleteByChildId(childId: String)

    @Update
    suspend fun update(record: DiaperCareEntity)

    @Delete
    suspend fun delete(record: DiaperCareEntity)
}
