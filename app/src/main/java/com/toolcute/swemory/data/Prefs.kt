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
    val betaOverlay: Boolean = false,
    val watermark: Boolean = true,
)

data class UserProfile(
    val idWord: String,
    val name: String,
    val firstLaunch: Long,
    val avatarPhotoId: Long? = null,
    val avatarPath: String? = null,
) {
    val hasCustomAvatar: Boolean get() = avatarPhotoId != null || avatarPath != null
}

data class HopeState(
    val balance: Int,
    val claimedSteps: Set<Int>,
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

    private fun readSettings() = AppSettings(
        themeId = prefs.getInt("theme_id", 0),
        favouriteVibeId = prefs.getInt("favourite_vibe", 2),
        betaOverlay = prefs.getBoolean("beta_overlay", false),
        watermark = prefs.getBoolean("watermark", true),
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
        return UserProfile(
            idWord = word,
            name = prefs.getString("user_name", "") ?: "",
            firstLaunch = firstLaunch,
            avatarPhotoId = prefs.getLong("avatar_photo_id", -1L).takeIf { it > 0 },
            avatarPath = prefs.getString("avatar_path", null),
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

    private fun updateSettings(block: AppSettings.() -> AppSettings) {
        val updated = _settings.value.block()
        prefs.edit()
            .putInt("theme_id", updated.themeId)
            .putInt("favourite_vibe", updated.favouriteVibeId)
            .putBoolean("beta_overlay", updated.betaOverlay)
            .putBoolean("watermark", updated.watermark)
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
}
