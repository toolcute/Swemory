package com.toolcute.swemory.ui

import android.app.Application
import android.graphics.Bitmap
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.toolcute.swemory.SwemoryApp
import com.toolcute.swemory.data.AppSettings
import com.toolcute.swemory.data.HopeMilestones
import com.toolcute.swemory.data.HopeResult
import com.toolcute.swemory.data.HopeState
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.data.SpecialChance
import com.toolcute.swemory.data.UserProfile
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.image.AvatarStore
import com.toolcute.swemory.image.VibeProcessor
import com.toolcute.swemory.util.LocationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import java.util.Random
import kotlin.math.roundToInt

data class TopStat(val label: String, val percent: Int, val count: Int)

data class VibeStat(val vibeId: Int, val count: Int, val percent: Int)

data class MemoryStats(
    val total: Int = 0,
    val special: Int = 0,
    val specialPercent: Int = 0,
    val topWeekday: TopStat? = null,
    val topHour: TopStat? = null,
    val topCity: TopStat? = null,
    val topCountry: TopStat? = null,
    val topVibe: VibeStat? = null,
    val vibeStats: List<VibeStat> = emptyList(),
    val totalBytes: Long = 0,
    val averageBytes: Long = 0,
    val located: Int = 0,
    val firstDate: Long? = null,
    val lastDate: Long? = null,
    val daysActive: Int = 0,
    val photosToday: Int = 0,
    val weekdayBreakdown: List<TopStat> = emptyList(),
    val hourBreakdown: List<TopStat> = emptyList(),
    val cityBreakdown: List<TopStat> = emptyList(),
    val countryBreakdown: List<TopStat> = emptyList(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SwemoryApp
    private val container = app.container
    val repository = container.repository
    val prefs = container.prefs
    val locationHelper: LocationHelper = container.location

    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<AppSettings> = prefs.settings
    val profile: StateFlow<UserProfile> = prefs.profile
    val hope: StateFlow<HopeState> = prefs.hope
    val deletion: StateFlow<com.toolcute.swemory.data.DeletionState> = prefs.deletion

    private val _headerCapture = MutableStateFlow(false)
    val headerCapture: StateFlow<Boolean> = _headerCapture.asStateFlow()

    fun setTheme(id: Int) = prefs.setTheme(id)

    fun setFavouriteVibe(id: Int) = prefs.setFavouriteVibe(id)

    fun setBetaOverlay(enabled: Boolean) = prefs.setBetaOverlay(enabled)

    fun setWatermark(enabled: Boolean) = prefs.setWatermark(enabled)

    fun setFontChoice(choice: Int) = prefs.setFontChoice(choice)

    fun setIconStyle(style: Int) {
        prefs.setIconStyle(style)
        com.toolcute.swemory.util.LauncherIconSwitcher.apply(getApplication(), style == 1)
    }

    fun setName(name: String) = prefs.setName(name)

    fun usePhotoAsAvatar(id: Long) = prefs.setAvatarPhoto(id)

    fun clearAvatar() = prefs.clearAvatar()

    fun setHeaderPhoto(id: Long?) = prefs.setHeaderPhoto(id)

    fun randomizeDefaultHeader() = prefs.randomizeDefaultHeader()

    fun requestHeaderCapture() {
        _headerCapture.value = true
    }

    fun cancelHeaderCapture() {
        _headerCapture.value = false
    }

    fun consumeHeaderCaptureRequest(): Boolean {
        val active = _headerCapture.value
        _headerCapture.value = false
        return active
    }

    fun savePixelAvatar(pixels: IntArray) {
        val path = AvatarStore.save(getApplication(), pixels)
        prefs.setAvatarPath(path)
    }

    /**
     * Applies the vibe effect, writes a tiny JPEG and stores the metadata.
     * This runs off the main thread. Location is already resolved by the camera.
     */
    suspend fun saveMemory(
        source: Bitmap,
        vibeId: Int,
        hintVibeId: Int,
        location: Location?,
    ): MemoryEntity = withContext(Dispatchers.Default) {
        val totalBefore = repository.count()
        val vibe = Vibes.byId(vibeId)
        val processed = VibeProcessor.process(source, vibe)
        val marked = VibeProcessor.process(source, vibe, watermark = true)
        val stamp = System.currentTimeMillis()
        val file = File(container.filesDir, "memories/sw_$stamp.jpg")
        val markedFile = File(container.filesDir, "memories/sw_${stamp}_w.jpg")
        val size = VibeProcessor.saveJpeg(processed, file)
        VibeProcessor.saveJpeg(marked, markedFile)
        val rotate = Random()
        val special = if (rotate.nextDouble() < SpecialChance.forNextPhoto(totalBefore)) 1 else 0
        val entity = MemoryEntity(
            filePath = file.absolutePath,
            watermarkedPath = markedFile.absolutePath,
            createdAt = stamp,
            lat = location?.latitude,
            lon = location?.longitude,
            vibeId = vibeId,
            hintVibeId = hintVibeId,
            specialMarks = special,
            sizeBytes = size,
        )
        val id = repository.add(entity)
        processed.recycle()
        marked.recycle()
        val saved = entity.copy(id = id)
        if (location != null) {
            viewModelScope.launch {
                val (city, country) = locationHelper.reverseGeocode(location.latitude, location.longitude)
                if (city != null || country != null) {
                    repository.updatePlace(id, city, country)
                }
            }
        }
        saved
    }

    suspend fun assignHope(id: Long): HopeResult = repository.assignHope(id)

    suspend fun exchangeTwo(first: Long, second: Long): HopeResult =
        repository.exchangeTwoForHope(first, second)

    suspend fun delete(memory: MemoryEntity): com.toolcute.swemory.data.DeleteResult =
        repository.delete(memory)

    fun awardMilestones(count: Int) {
        prefs.claimMilestones(count)
    }

    fun computeStats(memories: List<MemoryEntity>): MemoryStats {
        if (memories.isEmpty()) {
            return MemoryStats()
        }
        val total = memories.size
        val special = memories.count { it.specialMarks > 0 }
        val locale = Locale("ru")

        val weekdayCounts = memories.groupingBy {
            Instant.ofEpochMilli(it.createdAt).atZone(ZoneId.systemDefault()).dayOfWeek
                .getDisplayName(TextStyle.FULL_STANDALONE, locale)
                .replaceFirstChar { c -> c.toString().uppercase(locale) }
        }.eachCount()
        val topWeekday = weekdayCounts.maxByOrNull { it.value }?.let {
            TopStat(it.key, percent(it.value, total), it.value)
        }

        val hourCounts = memories.groupingBy {
            Instant.ofEpochMilli(it.createdAt).atZone(ZoneId.systemDefault()).hour
        }.eachCount()
        val topHour = hourCounts.maxByOrNull { it.value }?.let {
            TopStat("${it.key.toString().padStart(2, '0')}:00", percent(it.value, total), it.value)
        }

        val cityCounts = memories.mapNotNull { it.city?.trim()?.takeIf(String::isNotBlank) }
            .groupingBy { it }.eachCount()
        val topCity = cityCounts.maxByOrNull { it.value }?.let {
            TopStat(it.key, percent(it.value, total), it.value)
        }

        val countryCounts = memories.mapNotNull { it.country?.trim()?.takeIf(String::isNotBlank) }
            .groupingBy { it }.eachCount()
        val topCountry = countryCounts.maxByOrNull { it.value }?.let {
            TopStat(it.key, percent(it.value, total), it.value)
        }

        val weekdayBreakdown = weekdayCounts.entries
            .sortedByDescending { it.value }
            .map { TopStat(it.key, percent(it.value, total), it.value) }
        val hourBreakdown = hourCounts.entries
            .sortedByDescending { it.value }
            .map { TopStat("${it.key.toString().padStart(2, '0')}:00", percent(it.value, total), it.value) }
        val cityBreakdown = cityCounts.entries
            .sortedByDescending { it.value }
            .map { TopStat(it.key, percent(it.value, total), it.value) }
        val countryBreakdown = countryCounts.entries
            .sortedByDescending { it.value }
            .map { TopStat(it.key, percent(it.value, total), it.value) }

        val vibeStats = Vibes.all.map { vibe ->
            val count = memories.count { it.vibeId == vibe.id }
            VibeStat(vibe.id, count, percent(count, total))
        }.filter { it.count > 0 }.sortedByDescending { it.count }

        val now = System.currentTimeMillis()
        val todayStart = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
            .toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val first = memories.minOf { it.createdAt }
        val last = memories.maxOf { it.createdAt }
        val daysActive = ((now - first) / 86_400_000L).toInt().coerceAtLeast(1)

        return MemoryStats(
            total = total,
            special = special,
            specialPercent = percent(special, total),
            topWeekday = topWeekday,
            topHour = topHour,
            topCity = topCity,
            topCountry = topCountry,
            topVibe = vibeStats.firstOrNull(),
            vibeStats = vibeStats,
            totalBytes = memories.sumOf { it.sizeBytes },
            averageBytes = if (total > 0) memories.sumOf { it.sizeBytes } / total else 0,
            located = memories.count { it.lat != null && it.lon != null },
            firstDate = first,
            lastDate = last,
            daysActive = daysActive,
            photosToday = memories.count { it.createdAt >= todayStart },
            weekdayBreakdown = weekdayBreakdown,
            hourBreakdown = hourBreakdown,
            cityBreakdown = cityBreakdown,
            countryBreakdown = countryBreakdown,
        )
    }

    fun nextMilestone(count: Int) = HopeMilestones.nextAfter(count)

    private fun percent(value: Int, total: Int): Int =
        if (total <= 0) 0 else (value.toDouble() / total * 100.0).roundToInt()

}
