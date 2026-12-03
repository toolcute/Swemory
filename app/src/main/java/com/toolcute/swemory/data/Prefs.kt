package com.toolcute.swemory.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.SecureRandom

data class AppSettings(
    val themeId: Int = 0,
    val favouriteVibeId: Int = 2,
    val betaOverlay: Boolean = true,
    val watermark: Boolean = true,
    val fontChoice: Int = 1,
    val iconStyle: Int = 0,
)

data class UserProfile(
    val idWord: String,
    val name: String,
    val firstLaunch: Long,
    val avatarPhotoId: Long? = null,
    val avatarPath: String? = null,
    val headerPhotoId: Long? = null,
    val defaultHeader: Int = 0,
) {
    val hasCustomAvatar: Boolean get() = avatarPhotoId != null || avatarPath != null
}

data class HopeState(
    val balance: Int,
    val claimedSteps: Set<Int>,
)

data class DeletionState(
    val used: Int,
    val limit: Int,
    val remaining: Int,
    val weekKey: String,
)

/**
 * Small, durable settings store. Photos live in private app storage, only
 * counters and preferences live here.
 */
class Prefs(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("swemory_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _profile = MutableStateFlow(readProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _hope = MutableStateFlow(readHope())
    val hope: StateFlow<HopeState> = _hope.asStateFlow()

    private val _deletion = MutableStateFlow(readDeletionState())
    val deletion: StateFlow<DeletionState> = _deletion.asStateFlow()

    private fun readSettings() = AppSettings(
        themeId = prefs.getInt("theme_id", 0),
        favouriteVibeId = prefs.getInt("favourite_vibe", 2),
        betaOverlay = prefs.getBoolean("film_enabled", true),
        watermark = prefs.getBoolean("watermark", true),
        fontChoice = prefs.getInt("font_choice", 1),
        iconStyle = prefs.getInt("icon_style", 0),
    )

    private fun readProfile(): UserProfile {
        var word = prefs.getString("id_word", null)
        var firstLaunch = prefs.getLong("first_launch", 0L)
        if (word == null || firstLaunch == 0L) {
            word = IdWords.all[SecureRandom().nextInt(IdWords.all.size)]
            firstLaunch = System.currentTimeMillis()
            prefs.edit()
                .putString("id_word", word)
                .putLong("first_launch", firstLaunch)
                .apply()
        }
        var defaultHeader = prefs.getInt("default_header", -1)
        if (defaultHeader !in 0..2) {
            defaultHeader = SecureRandom().nextInt(3)
            prefs.edit().putInt("default_header", defaultHeader).apply()
        }
        return UserProfile(
            idWord = word,
            name = prefs.getString("user_name", "") ?: "",
            firstLaunch = firstLaunch,
            avatarPhotoId = prefs.getLong("avatar_photo_id", -1L).takeIf { it > 0 },
            avatarPath = prefs.getString("avatar_path", null),
            headerPhotoId = prefs.getLong("header_photo_id", -1L).takeIf { it > 0 },
            defaultHeader = defaultHeader,
        )
    }

    private fun readHope(): HopeState {
        val stored = prefs.getStringSet("hope_claimed", null)
        val claimed = stored ?: setOf("0").also { first ->
            // Very first launch: the pantry starts with one Hope label.
            prefs.edit()
                .putStringSet("hope_claimed", first)
                .putInt("hope_balance", 1)
                .apply()
        }
        return HopeState(
            balance = prefs.getInt("hope_balance", 0),
            claimedSteps = claimed.mapNotNull { it.toIntOrNull() }.toSet(),
        )
    }

    fun setTheme(id: Int) = updateSettings { copy(themeId = id) }

    fun setFavouriteVibe(id: Int) = updateSettings { copy(favouriteVibeId = id) }

    fun setBetaOverlay(enabled: Boolean) = updateSettings { copy(betaOverlay = enabled) }

    fun setWatermark(enabled: Boolean) = updateSettings { copy(watermark = enabled) }

    fun setFontChoice(choice: Int) = updateSettings { copy(fontChoice = choice.coerceIn(0, 2)) }

    fun setIconStyle(style: Int) = updateSettings { copy(iconStyle = style.coerceIn(0, 1)) }

    private fun updateSettings(block: AppSettings.() -> AppSettings) {
        val updated = _settings.value.block()
        prefs.edit()
            .putInt("theme_id", updated.themeId)
            .putInt("favourite_vibe", updated.favouriteVibeId)
            .putBoolean("film_enabled", updated.betaOverlay)
            .putBoolean("watermark", updated.watermark)
            .putInt("font_choice", updated.fontChoice)
            .putInt("icon_style", updated.iconStyle)
            .apply()
        _settings.value = updated
    }

    fun setName(name: String) {
        prefs.edit().putString("user_name", name.trim()).apply()
        _profile.value = _profile.value.copy(name = name.trim())
    }

    fun setAvatarPhoto(photoId: Long?) {
        val edit = prefs.edit()
        if (photoId == null) edit.remove("avatar_photo_id") else edit.putLong("avatar_photo_id", photoId)
        edit.apply()
        _profile.value = _profile.value.copy(
            avatarPhotoId = photoId,
            avatarPath = if (photoId != null) null else _profile.value.avatarPath,
        )
    }

    fun setAvatarPath(path: String?) {
        val edit = prefs.edit()
        if (path == null) edit.remove("avatar_path") else edit.putString("avatar_path", path)
        edit.apply()
        _profile.value = _profile.value.copy(
            avatarPath = path,
            avatarPhotoId = if (path != null) null else _profile.value.avatarPhotoId,
        )
    }

    fun clearAvatar() {
        prefs.edit().remove("avatar_photo_id").remove("avatar_path").apply()
        _profile.value = _profile.value.copy(avatarPhotoId = null, avatarPath = null)
    }

    fun setHeaderPhoto(photoId: Long?) {
        val edit = prefs.edit()
        if (photoId == null) edit.remove("header_photo_id") else edit.putLong("header_photo_id", photoId)
        edit.apply()
        _profile.value = _profile.value.copy(headerPhotoId = photoId)
    }

    fun randomizeDefaultHeader() {
        var next = SecureRandom().nextInt(3)
        if (next == _profile.value.defaultHeader) next = (next + 1) % 3
        prefs.edit()
            .putInt("default_header", next)
            .remove("header_photo_id")
            .apply()
        _profile.value = _profile.value.copy(headerPhotoId = null, defaultHeader = next)
    }

    /**
     * Credits every milestone that has been reached and not claimed yet.
     * Returns how many new Hope labels were granted.
     */
    @Synchronized
    fun claimMilestones(photoCount: Int): Int {
        val current = _hope.value
        val reached = HopeMilestones.steps.filter { it.photos <= photoCount }
        val fresh = reached.filter { it.photos !in current.claimedSteps }
        if (fresh.isEmpty()) return 0
        val claimed = current.claimedSteps + fresh.map { it.photos }
        val balance = current.balance + fresh.size
        prefs.edit()
            .putStringSet("hope_claimed", claimed.map { it.toString() }.toSet())
            .putInt("hope_balance", balance)
            .apply()
        _hope.value = HopeState(balance, claimed)
        return fresh.size
    }

    @Synchronized
    fun spendHope(): Boolean {
        val current = _hope.value
        if (current.balance <= 0) return false
        val balance = current.balance - 1
        prefs.edit().putInt("hope_balance", balance).apply()
        _hope.value = current.copy(balance = balance)
        return true
    }

    @Synchronized
    fun addHope(count: Int = 1) {
        val current = _hope.value
        val balance = current.balance + count
        prefs.edit().putInt("hope_balance", balance).apply()
        _hope.value = current.copy(balance = balance)
    }

    /**
     * A small guardrail: five deletions per ISO week. The counter rolls over
     * by itself on Monday and never blocks deleting an ordinary photo before
     * the weekly limit is reached.
     */
    @Synchronized
    fun tryConsumeDeletion(): Boolean {
        val key = currentWeekKey()
        val storedKey = prefs.getString("delete_week_key", null)
        val used = if (storedKey == key) prefs.getInt("delete_week_count", 0) else 0
        if (used >= WEEKLY_DELETE_LIMIT) {
            if (storedKey != key) {
                prefs.edit()
                    .putString("delete_week_key", key)
                    .putInt("delete_week_count", 0)
                    .apply()
            }
            _deletion.value = DeletionState(used.coerceAtMost(WEEKLY_DELETE_LIMIT), WEEKLY_DELETE_LIMIT, 0, key)
            return false
        }
        val next = used + 1
        prefs.edit()
            .putString("delete_week_key", key)
            .putInt("delete_week_count", next)
            .apply()
        _deletion.value = DeletionState(next, WEEKLY_DELETE_LIMIT, (WEEKLY_DELETE_LIMIT - next).coerceAtLeast(0), key)
        return true
    }

    private fun readDeletionState(): DeletionState {
        val key = currentWeekKey()
        val storedKey = prefs.getString("delete_week_key", null)
        val used = if (storedKey == key) prefs.getInt("delete_week_count", 0) else 0
        if (storedKey != key) {
            prefs.edit()
                .putString("delete_week_key", key)
                .putInt("delete_week_count", 0)
                .apply()
        }
        return DeletionState(used.coerceIn(0, WEEKLY_DELETE_LIMIT), WEEKLY_DELETE_LIMIT, (WEEKLY_DELETE_LIMIT - used).coerceAtLeast(0), key)
    }

    private fun currentWeekKey(): String {
        val date = java.time.LocalDate.now()
        val weeks = java.time.temporal.WeekFields.ISO
        val year = date.get(weeks.weekBasedYear())
        val week = date.get(weeks.weekOfWeekBasedYear())
        return "$year-$week"
    }

    companion object {
        const val WEEKLY_DELETE_LIMIT = 5
    }
}
