package com.toolcute.swemory.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.Locale

data class AppSettings(
    val themeId: Int = 0,
    val favouriteVibeId: Int = 2,
    val betaOverlay: Boolean = true,
    val watermark: Boolean = true,
    val fontChoice: Int = 1,
    val language: String = "ru",
)

data class AccountRecord(
    val token: String,
    val userId: String,
    val name: String,
    val role: String,
    val verified: Boolean,
    val frozen: Boolean,
    val avatarUrl: String?,
    val headerUrl: String?,
    val spaceKey: String = "",
) {
    val effectiveSpace: String get() = spaceKey.ifBlank { userId }
    val isStaff: Boolean get() = role == "admin" || role == "moderator"
    val isAdmin: Boolean get() = role == "admin"
    val isStar: Boolean get() = role == "star"
}

data class AccountState(
    val onboardingDone: Boolean = false,
    val guest: Boolean = false,
    val token: String? = null,
    val userId: String? = null,
    val role: String = "user",
    val verified: Boolean = false,
    val frozen: Boolean = false,
    val avatarUrl: String? = null,
    val headerUrl: String? = null,
    val serverBase: String = "",
    val accounts: List<AccountRecord> = emptyList(),
    val activeIndex: Int = 0,
    val maxAccounts: Int = 2,
    val activeSpaceKey: String = "cute",
) {
    val isRegistered: Boolean get() = token != null && !guest
    val isStaff: Boolean get() = role == "admin" || role == "moderator"
    val isAdmin: Boolean get() = role == "admin"
    val isStar: Boolean get() = role == "star"
    val canAddAccount: Boolean get() = accounts.size < maxAccounts
}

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

    private val guestSpace: String = prefs.getString("guest_space", null)?.takeIf { it.isNotBlank() }
        ?: ("guest_" + java.util.UUID.randomUUID().toString().take(8)).also {
            prefs.edit().putString("guest_space", it).apply()
        }

    val activeSpaceKey: String get() = _account.value.activeSpaceKey

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _profile = MutableStateFlow(readProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _hope = MutableStateFlow(readHope())
    val hope: StateFlow<HopeState> = _hope.asStateFlow()

    private val _deletion = MutableStateFlow(readDeletionState())
    val deletion: StateFlow<DeletionState> = _deletion.asStateFlow()

    private val _account = MutableStateFlow(readAccount())
    val account: StateFlow<AccountState> = _account.asStateFlow()

    val serverToken: String? get() = _account.value.token
    val serverBaseOverride: String get() = _account.value.serverBase
    val language: String get() = _settings.value.language

    init {
        repairDuplicateSpaces()
        val state = _account.value
        val active = state.accounts.getOrNull(state.activeIndex)
        val storedSpace = prefs.getString("active_space", null)
        when {
            storedSpace == null -> {
                prefs.edit().putString("active_space", state.activeSpaceKey).apply()
                syncProfileId(active)
            }
            storedSpace != state.activeSpaceKey -> {
                saveSnapshot(storedSpace)
                applySnapshot(
                    state.activeSpaceKey,
                    active?.userId ?: prefs.getString("id_word", "") ?: "",
                    active?.name ?: prefs.getString("user_name", "") ?: "",
                )
            }
            else -> syncProfileId(active)
        }
    }

    private fun syncProfileId(active: AccountRecord?) {
        if (active == null) return
        if (_profile.value.idWord != active.userId || _profile.value.name != active.name) {
            prefs.edit()
                .putString("id_word", active.userId)
                .putString("user_name", active.name)
                .apply()
            _profile.value = _profile.value.copy(idWord = active.userId, name = active.name)
        }
    }

    private fun readAccount(): AccountState {
        val serverBase = prefs.getString("server_base", "") ?: ""
        val accounts = readAccounts().toMutableList()
        if (accounts.isEmpty()) {
            val legacyToken = prefs.getString("server_token", null)?.takeIf { it.isNotBlank() }
            if (legacyToken != null) {
                val uid = prefs.getString("server_user_id", null) ?: "user"
                accounts += AccountRecord(
                    token = legacyToken,
                    userId = uid,
                    name = prefs.getString("user_name", "")?.ifBlank { uid } ?: uid,
                    role = prefs.getString("server_role", "user") ?: "user",
                    verified = prefs.getBoolean("server_verified", false),
                    frozen = prefs.getBoolean("server_frozen", false),
                    avatarUrl = prefs.getString("server_avatar_url", null),
                    headerUrl = prefs.getString("server_header_url", null),
                    spaceKey = uid,
                )
                persistAccounts(accounts, 0)
            }
        }
        val rawIndex = prefs.getInt("active_account", 0)
        val index = if (accounts.isEmpty()) 0 else rawIndex.coerceIn(0, accounts.lastIndex)
        val active = accounts.getOrNull(index)
        val guest = if (accounts.isEmpty()) {
            prefs.getBoolean("guest_mode", false) || prefs.getBoolean("onboarding_done", false)
        } else {
            false
        }
        val onboarding = prefs.getBoolean("onboarding_done", false) || accounts.isNotEmpty() || guest
        return AccountState(
            onboardingDone = onboarding,
            guest = guest,
            token = active?.token,
            userId = active?.userId,
            role = active?.role ?: "user",
            verified = active?.verified ?: false,
            frozen = active?.frozen ?: false,
            avatarUrl = active?.avatarUrl,
            headerUrl = active?.headerUrl,
            serverBase = serverBase,
            accounts = accounts,
            activeIndex = index,
            maxAccounts = maxAccountsFor(accounts),
            activeSpaceKey = active?.effectiveSpace ?: guestSpace,
        )
    }

    private fun readAccounts(): List<AccountRecord> {
        val raw = prefs.getString("accounts_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val token = o.optString("token")
                val id = o.optString("id")
                if (token.isBlank() || id.isBlank()) return@mapNotNull null
                AccountRecord(
                    token = token,
                    userId = id,
                    name = o.optString("name", id),
                    role = o.optString("role", "user"),
                    verified = o.optBoolean("verified", false),
                    frozen = o.optBoolean("frozen", false),
                    avatarUrl = o.optString("avatar").takeIf { it.isNotBlank() },
                    headerUrl = o.optString("header").takeIf { it.isNotBlank() },
                    spaceKey = o.optString("space").ifBlank { id },
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistAccounts(accounts: List<AccountRecord>, activeIndex: Int) {
        val arr = JSONArray()
        accounts.forEach { a ->
            arr.put(
                JSONObject()
                    .put("token", a.token)
                    .put("id", a.userId)
                    .put("name", a.name)
                    .put("role", a.role)
                    .put("verified", a.verified)
                    .put("frozen", a.frozen)
                    .put("avatar", a.avatarUrl ?: "")
                    .put("header", a.headerUrl ?: "")
                    .put("space", a.effectiveSpace),
            )
        }
        val active = accounts.getOrNull(activeIndex)
        val edit = prefs.edit()
            .putString("accounts_json", arr.toString())
            .putInt("active_account", if (accounts.isEmpty()) 0 else activeIndex.coerceIn(0, accounts.lastIndex))
        if (active == null) {
            edit.remove("server_token")
                .putString("server_user_id", "")
        } else {
            edit.putString("active_space", active.effectiveSpace)
            edit.putString("server_token", active.token)
                .putString("server_user_id", active.userId)
                .putString("server_role", active.role)
                .putBoolean("server_verified", active.verified)
                .putBoolean("server_frozen", active.frozen)
                .putString("server_avatar_url", active.avatarUrl ?: "")
                .putString("server_header_url", active.headerUrl ?: "")
        }
        edit.apply()
    }

    private fun maxAccountsFor(accounts: List<AccountRecord>): Int =
        if (accounts.any { it.isStaff }) 4 else 2

    private fun freshAccountSpace(userId: String, accounts: List<AccountRecord>): String {
        val base = "u_" + userId.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "_")
        val used = accounts.map { it.effectiveSpace }.toSet()
        if (base !in used) return base
        var suffix = 2
        while ("${base}_$suffix" in used) suffix++
        return "${base}_$suffix"
    }

    /**
     * Older builds could let a guest space become shared by two accounts.
     * The first account keeps the data, every later duplicate gets its own
     * empty space so avatars, headers and the pantry stop leaking.
     */
    private fun repairDuplicateSpaces() {
        val state = _account.value
        if (state.accounts.size < 2) return
        val seen = HashSet<String>()
        var changed = false
        val repaired = state.accounts.map { account ->
            if (seen.add(account.effectiveSpace)) {
                account
            } else {
                changed = true
                account.copy(spaceKey = freshAccountSpace(account.userId, state.accounts))
            }
        }
        if (!changed) return
        persistAccounts(repaired, state.activeIndex)
        val active = repaired.getOrNull(state.activeIndex) ?: return
        val oldActive = state.accounts.getOrNull(state.activeIndex)
        _account.value = state.copy(accounts = repaired, activeSpaceKey = active.effectiveSpace)
        if (oldActive != null && oldActive.effectiveSpace != active.effectiveSpace) {
            applyDefaults(active.effectiveSpace, active.userId, active.name)
        }
    }

    fun firstSpaceKey(): String =
        _account.value.accounts.firstOrNull()?.effectiveSpace ?: _account.value.activeSpaceKey

    fun isSpaceMigrated(): Boolean = prefs.getBoolean("space_migrated_v15", false)

    fun markSpaceMigrated() {
        prefs.edit().putBoolean("space_migrated_v15", true).apply()
    }

    private fun reloadLocalFlows() {
        _settings.value = readSettings()
        _profile.value = readProfile()
        _hope.value = readHope()
        _deletion.value = readDeletionState()
    }

    private fun saveSnapshot(space: String) {
        if (space.isBlank()) return
        val o = JSONObject()
            .put("id_word", prefs.getString("id_word", "") ?: "")
            .put("user_name", prefs.getString("user_name", "") ?: "")
            .put("first_launch", prefs.getLong("first_launch", 0L))
            .put("avatar_photo_id", prefs.getLong("avatar_photo_id", -1L))
            .put("avatar_path", prefs.getString("avatar_path", "") ?: "")
            .put("header_photo_id", prefs.getLong("header_photo_id", -1L))
            .put("default_header", prefs.getInt("default_header", 0))
            .put("theme_id", prefs.getInt("theme_id", 0))
            .put("favourite_vibe", prefs.getInt("favourite_vibe", 2))
            .put("watermark", prefs.getBoolean("watermark", true))
            .put("font_choice", prefs.getInt("font_choice", 1))
            .put("language", prefs.getString("language", detectLanguage()) ?: detectLanguage())
            .put("hope_balance", prefs.getInt("hope_balance", 1))
            .put("delete_week_key", prefs.getString("delete_week_key", "") ?: "")
            .put("delete_week_count", prefs.getInt("delete_week_count", 0))
        val claimed = prefs.getStringSet("hope_claimed", setOf("0")) ?: setOf("0")
        val arr = JSONArray()
        claimed.forEach { arr.put(it) }
        o.put("hope_claimed", arr)
        prefs.edit().putString("snapshot_$space", o.toString()).apply()
    }

    private fun applySnapshot(space: String, fallbackId: String, fallbackName: String) {
        val raw = prefs.getString("snapshot_$space", null)
        if (raw.isNullOrBlank()) {
            applyDefaults(space, fallbackId, fallbackName)
            return
        }
        val fallbackLanguage = _settings.value.language
        val o = runCatching { JSONObject(raw) }.getOrNull()
        if (o == null) {
            applyDefaults(space, fallbackId, fallbackName)
            return
        }
        val edit = prefs.edit()
            .putString("id_word", o.optString("id_word").ifBlank { fallbackId })
            .putString("user_name", o.optString("user_name").ifBlank { fallbackName })
            .putLong("first_launch", o.optLong("first_launch", System.currentTimeMillis()))
            .putInt("default_header", o.optInt("default_header", SecureRandom().nextInt(3)))
            .putInt("theme_id", o.optInt("theme_id", 0))
            .putInt("favourite_vibe", o.optInt("favourite_vibe", 2))
            .putBoolean("watermark", o.optBoolean("watermark", true))
            .putInt("font_choice", o.optInt("font_choice", 1))
            .putString("language", o.optString("language").ifBlank { fallbackLanguage })
            .putInt("hope_balance", o.optInt("hope_balance", 1))
            .putString("delete_week_key", o.optString("delete_week_key").ifBlank { currentWeekKey() })
            .putInt("delete_week_count", o.optInt("delete_week_count", 0))
            .putString("active_space", space)
        val avatarId = o.optLong("avatar_photo_id", -1L)
        if (avatarId > 0) edit.putLong("avatar_photo_id", avatarId) else edit.remove("avatar_photo_id")
        val avatarPath = o.optString("avatar_path")
        if (avatarPath.isNotBlank()) edit.putString("avatar_path", avatarPath) else edit.remove("avatar_path")
        val headerId = o.optLong("header_photo_id", -1L)
        if (headerId > 0) edit.putLong("header_photo_id", headerId) else edit.remove("header_photo_id")
        val claimed = o.optJSONArray("hope_claimed")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
        } ?: setOf("0")
        edit.putStringSet("hope_claimed", claimed.ifEmpty { setOf("0") })
        edit.apply()
        reloadLocalFlows()
    }

    private fun applyDefaults(space: String, id: String, name: String) {
        val language = _settings.value.language
        val nextId = id.ifBlank { IdWords.all[SecureRandom().nextInt(IdWords.all.size)] }
        prefs.edit()
            .putString("id_word", nextId)
            .putString("user_name", name)
            .putLong("first_launch", System.currentTimeMillis())
            .remove("avatar_photo_id")
            .remove("avatar_path")
            .remove("header_photo_id")
            .putInt("default_header", SecureRandom().nextInt(3))
            .putInt("theme_id", 0)
            .putInt("favourite_vibe", 2)
            .putBoolean("watermark", true)
            .putInt("font_choice", 1)
            .putString("language", language)
            .putInt("hope_balance", 1)
            .putStringSet("hope_claimed", setOf("0"))
            .putString("delete_week_key", currentWeekKey())
            .putInt("delete_week_count", 0)
            .putString("active_space", space)
            .apply()
        reloadLocalFlows()
    }

    private fun readSettings() = AppSettings(
        themeId = com.toolcute.swemory.ui.theme.normalizeThemeId(prefs.getInt("theme_id", 0)),
        favouriteVibeId = prefs.getInt("favourite_vibe", 2),
        betaOverlay = true,
        watermark = prefs.getBoolean("watermark", true),
        fontChoice = prefs.getInt("font_choice", 1),
        language = prefs.getString("language", null) ?: detectLanguage(),
    )

    private fun detectLanguage(): String {
        val code = Locale.getDefault().language.lowercase(Locale.ROOT)
        return when (code) {
            "ru", "uk", "be", "kk", "uz", "ky", "tg", "tk", "hy", "az", "mo" -> "ru"
            "ja" -> "ja"
            "en" -> "en"
            else -> "en"
        }
    }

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

    fun setLanguage(code: String) {
        if (code !in listOf("ru", "en", "ja")) return
        updateSettings { copy(language = code) }
    }

    val updateSnoozeUntil: Long get() = prefs.getLong("update_snooze_until", 0L)

    fun snoozeUpdate(hours: Long = 24) {
        prefs.edit()
            .putLong("update_snooze_until", System.currentTimeMillis() + hours * 60L * 60L * 1000L)
            .apply()
    }

    fun clearUpdateSnooze() {
        prefs.edit().remove("update_snooze_until").apply()
    }

    private fun updateSettings(block: AppSettings.() -> AppSettings) {
        val updated = _settings.value.block()
        prefs.edit()
            .putInt("theme_id", updated.themeId)
            .putInt("favourite_vibe", updated.favouriteVibeId)
            .putBoolean("film_enabled", true)
            .putBoolean("watermark", updated.watermark)
            .putInt("font_choice", updated.fontChoice)
            .putString("language", updated.language)
            .apply()
        _settings.value = updated
        saveSnapshot(_account.value.activeSpaceKey)
    }

    fun completeGuestOnboarding() {
        val current = _account.value
        val space = current.activeSpaceKey
        saveSnapshot(space)
        prefs.edit()
            .putBoolean("onboarding_done", true)
            .putBoolean("guest_mode", true)
            .putString("guest_space", space)
            .putString("active_space", space)
            .remove("server_token")
            .remove("accounts_json")
            .apply()
        _account.value = current.copy(
            onboardingDone = true,
            guest = true,
            token = null,
            userId = null,
            role = "user",
            verified = false,
            frozen = false,
            avatarUrl = null,
            headerUrl = null,
            accounts = emptyList(),
            activeIndex = 0,
            maxAccounts = 2,
            activeSpaceKey = space,
        )
        reloadLocalFlows()
    }

    /**
     * Adds or updates an account and makes it active. Returns false when the
     * account limit for this device has been reached.
     *
     * When a guest registers from the welcome screen, [inheritGuestSpace] is
     * true and the current local pantry/settings become that account's space.
     * When an account is added from settings, a fresh empty space is created.
     */
    fun saveServerAccount(
        token: String,
        userId: String,
        name: String,
        role: String,
        verified: Boolean,
        frozen: Boolean,
        avatarUrl: String?,
        headerUrl: String?,
        inheritGuestSpace: Boolean = false,
    ): Boolean {
        val current = _account.value
        val list = current.accounts.toMutableList()
        val existing = list.indexOfFirst { it.userId.equals(userId, ignoreCase = true) }
        val usedSpaces = list
            .filterIndexed { i, _ -> i != existing }
            .map { it.effectiveSpace }
            .toSet()
        val mayInheritGuest = inheritGuestSpace && !current.isRegistered &&
            current.activeSpaceKey !in usedSpaces
        val targetSpace = when {
            existing >= 0 -> list[existing].effectiveSpace
            mayInheritGuest -> current.activeSpaceKey
            else -> freshAccountSpace(userId, list)
        }
        val record = AccountRecord(
            token = token,
            userId = userId,
            name = name.trim(),
            role = role,
            verified = verified,
            frozen = frozen,
            avatarUrl = avatarUrl,
            headerUrl = headerUrl,
            spaceKey = targetSpace,
        )
        val index = if (existing >= 0) {
            list[existing] = record
            existing
        } else {
            if (list.size >= maxAccountsFor(list)) return false
            list += record
            list.lastIndex
        }
        if (targetSpace != current.activeSpaceKey) saveSnapshot(current.activeSpaceKey)
        persistAccounts(list, index)
        if (targetSpace != current.activeSpaceKey) {
            if (existing >= 0) applySnapshot(targetSpace, userId, name) else applyDefaults(targetSpace, userId, name)
        } else {
            prefs.edit().putString("id_word", userId).putString("user_name", name.trim()).apply()
            reloadLocalFlows()
        }
        prefs.edit()
            .putBoolean("onboarding_done", true)
            .putBoolean("guest_mode", false)
            .putString("id_word", userId)
            .putString("user_name", name.trim())
            .apply()
        _profile.value = _profile.value.copy(idWord = userId, name = name.trim())
        _account.value = current.copy(
            onboardingDone = true,
            guest = false,
            token = token,
            userId = userId,
            role = role,
            verified = verified,
            frozen = frozen,
            avatarUrl = avatarUrl,
            headerUrl = headerUrl,
            accounts = list,
            activeIndex = index,
            maxAccounts = maxAccountsFor(list),
            activeSpaceKey = targetSpace,
        )
        _deletion.value = readDeletionState()
        return true
    }

    fun switchAccount(index: Int): Boolean {
        val current = _account.value
        val target = current.accounts.getOrNull(index) ?: return false
        if (index == current.activeIndex) return true
        saveSnapshot(current.activeSpaceKey)
        persistAccounts(current.accounts, index)
        applySnapshot(target.effectiveSpace, target.userId, target.name)
        prefs.edit()
            .putString("id_word", target.userId)
            .putString("user_name", target.name)
            .apply()
        _profile.value = _profile.value.copy(idWord = target.userId, name = target.name)
        _account.value = current.copy(
            guest = false,
            token = target.token,
            userId = target.userId,
            role = target.role,
            verified = target.verified,
            frozen = target.frozen,
            avatarUrl = target.avatarUrl,
            headerUrl = target.headerUrl,
            accounts = current.accounts,
            activeIndex = index,
            maxAccounts = maxAccountsFor(current.accounts),
            activeSpaceKey = target.effectiveSpace,
        )
        _deletion.value = readDeletionState()
        return true
    }

    fun removeAccount(index: Int) {
        val current = _account.value
        val list = current.accounts.toMutableList()
        if (index !in list.indices) return
        val removingActive = index == current.activeIndex
        if (removingActive) saveSnapshot(current.activeSpaceKey)
        list.removeAt(index)
        if (list.isEmpty()) {
            prefs.edit()
                .remove("accounts_json")
                .remove("server_token")
                .putBoolean("guest_mode", true)
                .putBoolean("onboarding_done", true)
                .putString("active_space", guestSpace)
                .apply()
            if (prefs.contains("snapshot_$guestSpace")) {
                applySnapshot(guestSpace, prefs.getString("id_word", "") ?: "", prefs.getString("user_name", "") ?: "")
            } else {
                applyDefaults(guestSpace, prefs.getString("id_word", "") ?: "", prefs.getString("user_name", "") ?: "")
            }
            _account.value = current.copy(
                guest = true,
                token = null,
                userId = null,
                role = "user",
                verified = false,
                frozen = false,
                avatarUrl = null,
                headerUrl = null,
                accounts = emptyList(),
                activeIndex = 0,
                maxAccounts = 2,
                activeSpaceKey = guestSpace,
            )
            return
        }
        val newActiveIndex = if (removingActive) {
            index.coerceAtMost(list.lastIndex)
        } else {
            val active = current.accounts[current.activeIndex]
            list.indexOfFirst { it.userId.equals(active.userId, ignoreCase = true) }.coerceAtLeast(0)
        }
        persistAccounts(list, newActiveIndex)
        val target = list[newActiveIndex]
        if (removingActive) {
            applySnapshot(target.effectiveSpace, target.userId, target.name)
            prefs.edit()
                .putString("id_word", target.userId)
                .putString("user_name", target.name)
                .apply()
            _profile.value = _profile.value.copy(idWord = target.userId, name = target.name)
        }
        _account.value = current.copy(
            guest = false,
            token = target.token,
            userId = target.userId,
            role = target.role,
            verified = target.verified,
            frozen = target.frozen,
            avatarUrl = target.avatarUrl,
            headerUrl = target.headerUrl,
            accounts = list,
            activeIndex = newActiveIndex,
            maxAccounts = maxAccountsFor(list),
            activeSpaceKey = if (removingActive) target.effectiveSpace else current.activeSpaceKey,
        )
        if (removingActive) _deletion.value = readDeletionState()
    }

    fun canAddAccount(): Boolean {
        val current = _account.value
        return current.accounts.size < maxAccountsFor(current.accounts)
    }

    fun updateServerProfile(
        name: String? = null,
        role: String? = null,
        verified: Boolean? = null,
        frozen: Boolean? = null,
        avatarUrl: String? = null,
        headerUrl: String? = null,
    ) {
        val current = _account.value
        val index = current.activeIndex
        val list = current.accounts.toMutableList()
        val old = list.getOrNull(index)
        if (old != null) {
            list[index] = old.copy(
                name = name ?: old.name,
                role = role ?: old.role,
                verified = verified ?: old.verified,
                frozen = frozen ?: old.frozen,
                avatarUrl = avatarUrl ?: old.avatarUrl,
                headerUrl = headerUrl ?: old.headerUrl,
            )
            persistAccounts(list, index)
        }
        val edit = prefs.edit()
        name?.let { edit.putString("user_name", it.trim()) }
        role?.let { edit.putString("server_role", it) }
        verified?.let { edit.putBoolean("server_verified", it) }
        frozen?.let { edit.putBoolean("server_frozen", it) }
        avatarUrl?.let { edit.putString("server_avatar_url", it) }
        headerUrl?.let { edit.putString("server_header_url", it) }
        edit.apply()
        _account.value = current.copy(
            role = role ?: current.role,
            verified = verified ?: current.verified,
            frozen = frozen ?: current.frozen,
            avatarUrl = avatarUrl ?: current.avatarUrl,
            headerUrl = headerUrl ?: current.headerUrl,
            accounts = list,
            maxAccounts = maxAccountsFor(list),
        )
        if (name != null) _profile.value = _profile.value.copy(name = name.trim())
    }

    fun clearServerSession() {
        val current = _account.value
        if (current.accounts.size > 1) {
            removeAccount(current.activeIndex)
            return
        }
        saveSnapshot(current.activeSpaceKey)
        prefs.edit()
            .remove("accounts_json")
            .remove("server_token")
            .putBoolean("guest_mode", true)
            .putBoolean("onboarding_done", true)
            .putString("guest_space", current.activeSpaceKey)
            .putString("active_space", current.activeSpaceKey)
            .apply()
        _account.value = current.copy(
            guest = true,
            token = null,
            userId = null,
            role = "user",
            verified = false,
            frozen = false,
            avatarUrl = null,
            headerUrl = null,
            accounts = emptyList(),
            activeIndex = 0,
            maxAccounts = 2,
            activeSpaceKey = current.activeSpaceKey,
        )
        reloadLocalFlows()
    }

    fun setServerBase(base: String) {
        val clean = base.trim().trimEnd('/')
        prefs.edit().putString("server_base", clean).apply()
        _account.value = _account.value.copy(serverBase = clean)
    }

    fun setIdWord(id: String) {
        prefs.edit().putString("id_word", id).apply()
        _profile.value = _profile.value.copy(idWord = id)
    }

    fun setName(name: String) {
        prefs.edit().putString("user_name", name.trim()).apply()
        _profile.value = _profile.value.copy(name = name.trim())
        updateServerProfile(name = name)
    }

    fun setAvatarPhoto(photoId: Long?) {
        val edit = prefs.edit()
        if (photoId == null) edit.remove("avatar_photo_id") else edit.putLong("avatar_photo_id", photoId)
        edit.apply()
        _profile.value = _profile.value.copy(
            avatarPhotoId = photoId,
            avatarPath = if (photoId != null) null else _profile.value.avatarPath,
        )
        saveSnapshot(_account.value.activeSpaceKey)
    }

    fun setAvatarPath(path: String?) {
        val edit = prefs.edit()
        if (path == null) edit.remove("avatar_path") else edit.putString("avatar_path", path)
        edit.apply()
        _profile.value = _profile.value.copy(
            avatarPath = path,
            avatarPhotoId = if (path != null) null else _profile.value.avatarPhotoId,
        )
        saveSnapshot(_account.value.activeSpaceKey)
    }

    fun clearAvatar() {
        prefs.edit().remove("avatar_photo_id").remove("avatar_path").apply()
        _profile.value = _profile.value.copy(avatarPhotoId = null, avatarPath = null)
        saveSnapshot(_account.value.activeSpaceKey)
    }

    fun setHeaderPhoto(photoId: Long?) {
        val edit = prefs.edit()
        if (photoId == null) edit.remove("header_photo_id") else edit.putLong("header_photo_id", photoId)
        edit.apply()
        _profile.value = _profile.value.copy(headerPhotoId = photoId)
        saveSnapshot(_account.value.activeSpaceKey)
    }

    fun randomizeDefaultHeader() {
        var next = SecureRandom().nextInt(3)
        if (next == _profile.value.defaultHeader) next = (next + 1) % 3
        prefs.edit()
            .putInt("default_header", next)
            .remove("header_photo_id")
            .apply()
        _profile.value = _profile.value.copy(headerPhotoId = null, defaultHeader = next)
        saveSnapshot(_account.value.activeSpaceKey)
    }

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

    private fun weeklyDeleteLimit(): Int = if (prefs.getString("server_role", "user") == "star") 10 else 5

    @Synchronized
    fun tryConsumeDeletion(): Boolean {
        val limit = weeklyDeleteLimit()
        val key = currentWeekKey()
        val storedKey = prefs.getString("delete_week_key", null)
        val used = if (storedKey == key) prefs.getInt("delete_week_count", 0) else 0
        if (used >= limit) {
            if (storedKey != key) {
                prefs.edit()
                    .putString("delete_week_key", key)
                    .putInt("delete_week_count", 0)
                    .apply()
            }
            _deletion.value = DeletionState(used.coerceAtMost(limit), limit, 0, key)
            return false
        }
        val next = used + 1
        prefs.edit()
            .putString("delete_week_key", key)
            .putInt("delete_week_count", next)
            .apply()
        _deletion.value = DeletionState(next, limit, (limit - next).coerceAtLeast(0), key)
        return true
    }

    private fun readDeletionState(): DeletionState {
        val limit = weeklyDeleteLimit()
        val key = currentWeekKey()
        val storedKey = prefs.getString("delete_week_key", null)
        val used = if (storedKey == key) prefs.getInt("delete_week_count", 0) else 0
        if (storedKey != key) {
            prefs.edit()
                .putString("delete_week_key", key)
                .putInt("delete_week_count", 0)
                .apply()
        }
        return DeletionState(used.coerceIn(0, limit), limit, (limit - used).coerceAtLeast(0), key)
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
