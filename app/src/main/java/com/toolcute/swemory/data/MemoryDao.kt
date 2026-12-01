package com.toolcute.swemory.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {

    @Query("SELECT * FROM memories ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY createdAt DESC")
    suspend fun getAll(): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE id = :id")
    suspend fun getById(id: Long): MemoryEntity?

    @Query("SELECT COUNT(*) FROM memories")
    suspend fun count(): Int

    @Insert
    suspend fun insert(memory: MemoryEntity): Long

    @Update
    suspend fun update(memory: MemoryEntity)

    @Delete
    suspend fun delete(memory: MemoryEntity)

    @Query("UPDATE memories SET specialMarks = :marks WHERE id = :id")
    suspend fun setSpecialMarks(id: Long, marks: Int)

    @Query("UPDATE memories SET city = :city, country = :country WHERE id = :id")
    suspend fun setPlace(id: Long, city: String?, country: String?)

    /**
     * Gives one Hope label to a photo. The label only sticks when the photo
     * still has room for another mark. Returns true when something changed.
     */
    @Transaction
    suspend fun assignHope(id: Long): Boolean {
        val memory = getById(id) ?: return false
        if (memory.specialMarks >= MAX_SPECIAL_MARKS) return false
        setSpecialMarks(id, memory.specialMarks + 1)
        return true
    }

    /**
     * Takes one mark from two different special photos and frees a Hope label.
     */
    @Transaction
    suspend fun exchangeTwoForHope(firstId: Long, secondId: Long): Boolean {
        if (firstId == secondId) return false
        val first = getById(firstId) ?: return false
        val second = getById(secondId) ?: return false
        if (first.specialMarks < 1 || second.specialMarks < 1) return false
        setSpecialMarks(firstId, first.specialMarks - 1)
        setSpecialMarks(secondId, second.specialMarks - 1)
        return true
    }

    /**
     * Moves two special marks from two donor photos onto one ordinary photo.
     * The target receives two marks, the donors lose one each.
     */
    @Transaction
    suspend fun applyTwoToTarget(firstDonorId: Long, secondDonorId: Long, targetId: Long): Boolean {
        if (firstDonorId == secondDonorId) return false
        if (targetId == firstDonorId || targetId == secondDonorId) return false
        val first = getById(firstDonorId) ?: return false
        val second = getById(secondDonorId) ?: return false
        val target = getById(targetId) ?: return false
        if (first.specialMarks < 1 || second.specialMarks < 1) return false
        if (target.specialMarks != 0) return false
        setSpecialMarks(firstDonorId, first.specialMarks - 1)
        setSpecialMarks(secondDonorId, second.specialMarks - 1)
        setSpecialMarks(targetId, 2)
        return true
    }

    companion object {
        const val MAX_SPECIAL_MARKS = 2
    }
}
