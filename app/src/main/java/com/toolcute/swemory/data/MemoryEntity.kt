package com.toolcute.swemory.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val filePath: String,
    val watermarkedPath: String? = null,
    val createdAt: Long,
    val lat: Double? = null,
    val lon: Double? = null,
    val city: String? = null,
    val country: String? = null,
    val vibeId: Int,
    val hintVibeId: Int? = null,
    val specialMarks: Int = 0,
    val sizeBytes: Long,
    val width: Int = 320,
    val height: Int = 320,
    @ColumnInfo(defaultValue = "cute") val ownerKey: String = "cute",
) {
    val isSpecial: Boolean get() = specialMarks > 0
}
