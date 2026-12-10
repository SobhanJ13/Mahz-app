package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomEffectDao {
    @Query("SELECT * FROM custom_effects ORDER BY createdAt DESC")
    fun getAllEffects(): Flow<List<CustomEffectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEffect(effect: CustomEffectEntity): Long

    @Query("DELETE FROM custom_effects WHERE id = :id")
    suspend fun deleteEffectById(id: Long)
}
