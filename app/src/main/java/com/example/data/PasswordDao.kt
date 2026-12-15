package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PasswordDao {

    @Query("SELECT * FROM passwords ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeAll(): Flow<List<PasswordEntity>>

    @Query("SELECT * FROM passwords ORDER BY isFavorite DESC, updatedAt DESC")
    suspend fun getAllOnce(): List<PasswordEntity>

    @Query("SELECT * FROM passwords WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PasswordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PasswordEntity): Long

    @Update
    suspend fun update(entity: PasswordEntity)

    @Query("UPDATE passwords SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE passwords SET groupId = NULL WHERE groupId = :groupId")
    suspend fun clearGroupAssignment(groupId: Long)

    @Query("UPDATE passwords SET groupId = :groupId, updatedAt = :updatedAt WHERE id IN (:entryIds)")
    suspend fun assignGroup(entryIds: List<Long>, groupId: Long?, updatedAt: Long)

    @Query("DELETE FROM passwords WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM passwords")
    suspend fun deleteAll()
}
