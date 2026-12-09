package com.pequecare.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.pequecare.data.local.entity.VaccineRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VaccineRecordDao {
    @Query("SELECT * FROM vaccine_records WHERE childId = :childId ORDER BY recommendedAgeMonths ASC, appliedDate DESC")
    fun getVaccineRecords(childId: String): Flow<List<VaccineRecordEntity>>

    @Query("SELECT * FROM vaccine_records WHERE childId = :childId ORDER BY recommendedAgeMonths ASC, appliedDate DESC")
    suspend fun getVaccineRecordsOnce(childId: String): List<VaccineRecordEntity>

    @Query("SELECT * FROM vaccine_records WHERE childId = :childId AND catalogKey = :catalogKey LIMIT 1")
    suspend fun getByCatalogKey(childId: String, catalogKey: String): VaccineRecordEntity?

    @Upsert
    suspend fun upsert(record: VaccineRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<VaccineRecordEntity>)

    @Query("SELECT * FROM vaccine_records ORDER BY recommendedAgeMonths ASC")
    suspend fun getAllRecordsOnce(): List<VaccineRecordEntity>

    @Query("DELETE FROM vaccine_records WHERE childId = :childId")
    suspend fun deleteByChildId(childId: String)

    @Update
    suspend fun update(record: VaccineRecordEntity)

    @Delete
    suspend fun delete(record: VaccineRecordEntity)
}
