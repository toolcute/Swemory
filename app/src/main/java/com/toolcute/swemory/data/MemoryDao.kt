package com.toolcute.swemory.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {

    @Query("SELECT * FROM memories WHERE ownerKey = :ownerKey ORDER BY createdAt DESC")
    fun observeAll(ownerKey: String): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE ownerKey = :ownerKey ORDER BY createdAt DESC")
    suspend fun getAll(ownerKey: String): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE id = :id AND ownerKey = :ownerKey")
    suspend fun getById(id: Long, ownerKey: String): MemoryEntity?

    @Query("SELECT COUNT(*) FROM memories WHERE ownerKey = :ownerKey")
    suspend fun count(ownerKey: String): Int

    @Query("UPDATE memories SET ownerKey = :newOwner WHERE ownerKey = :oldOwner")
    suspend fun reassignOwner(oldOwner: String, newOwner: String)

    @Insert
    suspend fun insert(memory: MemoryEntity): Long

    @Update
    suspend fun update(memory: MemoryEntity)

    @Delete
    suspend fun delete(memory: MemoryEntity)

    @Query("UPDATE memories SET city = :city, country = :country WHERE id = :id")
    suspend fun setPlace(id: Long, city: String?, country: String?)

}
