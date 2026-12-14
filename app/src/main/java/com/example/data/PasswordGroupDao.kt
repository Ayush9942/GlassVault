package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PasswordGroupDao {

    @Query("SELECT * FROM password_groups ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<PasswordGroupEntity>>

    @Query("SELECT * FROM password_groups WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PasswordGroupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PasswordGroupEntity): Long

    @Update
    suspend fun update(entity: PasswordGroupEntity)

    @Query("DELETE FROM password_groups WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM password_groups")
    suspend fun deleteAll()
}
