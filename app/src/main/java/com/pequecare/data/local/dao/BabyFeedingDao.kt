package com.pequecare.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pequecare.data.local.entity.BabyFeedingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BabyFeedingDao {
    @Query("SELECT * FROM baby_feedings WHERE childId = :childId ORDER BY date DESC, time DESC")
    fun getFeedings(childId: String): Flow<List<BabyFeedingEntity>>

    @Query("SELECT * FROM baby_feedings WHERE childId = :childId ORDER BY date DESC, time DESC")
    suspend fun getFeedingsOnce(childId: String): List<BabyFeedingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: BabyFeedingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<BabyFeedingEntity>)

    @Query("SELECT * FROM baby_feedings ORDER BY date DESC, time DESC")
    suspend fun getAllRecordsOnce(): List<BabyFeedingEntity>

    @Query("DELETE FROM baby_feedings WHERE childId = :childId")
    suspend fun deleteByChildId(childId: String)

    @Update
    suspend fun update(record: BabyFeedingEntity)

    @Delete
    suspend fun delete(record: BabyFeedingEntity)
}
