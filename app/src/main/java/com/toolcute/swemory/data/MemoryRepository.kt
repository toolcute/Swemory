package com.toolcute.swemory.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

class MemoryRepository(
    private val context: Context,
    private val dao: MemoryDao,
    private val prefs: Prefs,
) {
    private val hopeMutex = Mutex()
    private val deleteMutex = Mutex()

    val memories: Flow<List<MemoryEntity>> = dao.observeAll()

    val totalBytes: Flow<Long> = dao.observeAll().map { list -> list.sumOf { it.sizeBytes } }

    suspend fun allMemories(): List<MemoryEntity> = dao.getAll()

    suspend fun get(id: Long): MemoryEntity? = dao.getById(id)

    suspend fun add(memory: MemoryEntity): Long {
        val id = dao.insert(memory)
        prefs.claimMilestones(dao.count())
        return id
    }

    suspend fun updatePlace(id: Long, city: String?, country: String?) {
        dao.setPlace(id, city, country)
    }

    suspend fun assignHope(id: Long): HopeResult = hopeMutex.withLock {
        val memory = dao.getById(id) ?: return@withLock HopeResult.NotEnough
        if (memory.specialMarks >= MemoryDao.MAX_SPECIAL_MARKS) return@withLock HopeResult.AlreadyFull
        if (prefs.hope.value.balance <= 0) return@withLock HopeResult.NotEnough
        if (!dao.assignHope(id)) return@withLock HopeResult.AlreadyFull
        prefs.spendHope()
        HopeResult.Ok
    }

    suspend fun exchangeTwoForHope(firstId: Long, secondId: Long): HopeResult = hopeMutex.withLock {
        if (!dao.exchangeTwoForHope(firstId, secondId)) HopeResult.InvalidSelection
        else {
            prefs.addHope(1)
            HopeResult.Ok
        }
    }

    suspend fun applyTwoToOne(firstId: Long, secondId: Long, targetId: Long): HopeResult =
        hopeMutex.withLock {
            if (!dao.applyTwoToTarget(firstId, secondId, targetId)) HopeResult.InvalidSelection
            else HopeResult.Ok
        }

    suspend fun delete(memory: MemoryEntity): DeleteResult = deleteMutex.withLock {
        if (memory.specialMarks > 0) return@withLock DeleteResult.Special
        if (!prefs.tryConsumeDeletion()) return@withLock DeleteResult.WeeklyLimit
        dao.delete(memory)
        if (prefs.profile.value.headerPhotoId == memory.id) {
            prefs.setHeaderPhoto(null)
        }
        runCatching { File(memory.filePath).delete() }
        memory.watermarkedPath?.let { runCatching { File(it).delete() } }
        DeleteResult.Ok
    }

    suspend fun deleteFile(uri: Uri) {
        runCatching { context.contentResolver.delete(uri, null, null) }
    }
}

enum class DeleteResult {
    Ok,
    Special,
    WeeklyLimit,
}

enum class HopeResult {
    Ok,
    NotEnough,
    AlreadyFull,
    InvalidSelection,
}
