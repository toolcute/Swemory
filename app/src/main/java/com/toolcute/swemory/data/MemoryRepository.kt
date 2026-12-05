package com.toolcute.swemory.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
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

    private val ownerKey: String get() = prefs.activeSpaceKey

    @OptIn(ExperimentalCoroutinesApi::class)
    val memories: Flow<List<MemoryEntity>> = prefs.account
        .map { it.activeSpaceKey }
        .distinctUntilChanged()
        .flatMapLatest { dao.observeAll(it) }

    val totalBytes: Flow<Long> = memories.map { list -> list.sumOf { it.sizeBytes } }

    suspend fun allMemories(): List<MemoryEntity> = dao.getAll(ownerKey)

    suspend fun count(): Int = dao.count(ownerKey)

    suspend fun get(id: Long): MemoryEntity? = dao.getById(id, ownerKey)

    suspend fun add(memory: MemoryEntity): Long {
        val space = ownerKey
        val id = dao.insert(memory.copy(ownerKey = space))
        prefs.claimMilestones(dao.count(space))
        return id
    }

    suspend fun updatePlace(id: Long, city: String?, country: String?) {
        dao.setPlace(id, city, country)
    }

    suspend fun assignHope(id: Long): HopeResult = hopeMutex.withLock {
        val memory = dao.getById(id, ownerKey) ?: return@withLock HopeResult.NotEnough
        if (memory.specialMarks >= MemoryDao.MAX_SPECIAL_MARKS) return@withLock HopeResult.AlreadyFull
        if (prefs.hope.value.balance <= 0) return@withLock HopeResult.NotEnough
        if (!dao.assignHope(id)) return@withLock HopeResult.AlreadyFull
        prefs.spendHope()
        HopeResult.Ok
    }

    suspend fun exchangeTwoForHope(firstId: Long, secondId: Long): HopeResult = hopeMutex.withLock {
        val space = ownerKey
        val first = dao.getById(firstId, space) ?: return@withLock HopeResult.InvalidSelection
        val second = dao.getById(secondId, space) ?: return@withLock HopeResult.InvalidSelection
        if (!dao.exchangeTwoForHope(first.id, second.id)) HopeResult.InvalidSelection
        else {
            prefs.addHope(1)
            HopeResult.Ok
        }
    }

    suspend fun delete(memory: MemoryEntity): DeleteResult = deleteMutex.withLock {
        if (memory.ownerKey != ownerKey) return@withLock DeleteResult.WeeklyLimit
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
