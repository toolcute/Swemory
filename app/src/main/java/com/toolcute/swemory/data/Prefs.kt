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

    private val _progress = MutableStateFlow(readProgress())
    val progress: StateFlow<ProgressState> = _progress.asStateFlow()

    private val _trinkets = MutableStateFlow(readTrinkets())
    val trinkets: StateFlow<TrinketState> = _trinkets.asStateFlow()

    private val _tasks = MutableStateFlow(readTasks())
    val tasks: StateFlow<TaskState> = _tasks.asStateFlow()

    private val _tags = MutableStateFlow(readTags())
    val tags: StateFlow<Map<String, Set<String>>> = _tags.asStateFlow()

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
        syncUniqueTrinkets()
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
        _progress.value = readProgress()
        _trinkets.value = readTrinkets()
        _tasks.value = readTasks()
        _tags.value = readTags()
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
            .put("experience", prefs.getLong("experience", 0L))
            .put("coins_cents", prefs.getLong("coins_cents", 0L))
            .put("trinkets", prefs.getString("trinkets_json", "") ?: "")
            .put("tasks", prefs.getString("tasks_json", "") ?: "")
            .put("tags", prefs.getString("tags_json", "") ?: "")
            .put("delete_week_key", prefs.getString("delete_week_key", "") ?: "")
            .put("delete_week_count", prefs.getInt("delete_week_count", 0))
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
            .putLong("experience", o.optLong("experience", 0L))
            .putLong("coins_cents", o.optLong("coins_cents", 0L))
            .putString("trinkets_json", o.optString("trinkets", ""))
            .putString("tasks_json", o.optString("tasks", ""))
            .putString("tags_json", o.optString("tags", ""))
            .putString("delete_week_key", o.optString("delete_week_key").ifBlank { currentWeekKey() })
            .putInt("delete_week_count", o.optInt("delete_week_count", 0))
            .putString("active_space", space)
        val avatarId = o.optLong("avatar_photo_id", -1L)
        if (avatarId > 0) edit.putLong("avatar_photo_id", avatarId) else edit.remove("avatar_photo_id")
        val avatarPath = o.optString("avatar_path")
        if (avatarPath.isNotBlank()) edit.putString("avatar_path", avatarPath) else edit.remove("avatar_path")
        val headerId = o.optLong("header_photo_id", -1L)
        if (headerId > 0) edit.putLong("header_photo_id", headerId) else edit.remove("header_photo_id")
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
            .putLong("experience", 0L)
            .putLong("coins_cents", 0L)
            .remove("trinkets_json")
            .remove("tasks_json")
            .remove("tags_json")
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

    private fun readProgress() = ProgressState(
        experience = prefs.getLong("experience", 0L).coerceAtLeast(0L),
        coinsCents = prefs.getLong("coins_cents", 0L).coerceAtLeast(0L),
    )

    private fun readTrinkets(): TrinketState =
        ProgressStore.trinketsFromJson(prefs.getString("trinkets_json", null))

    private fun readTasks(): TaskState =
        ProgressStore.tasksFromJson(prefs.getString("tasks_json", null))

    private fun readTags(): Map<String, Set<String>> =
        ProgressStore.tagsFromJson(prefs.getString("tags_json", null))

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
        syncUniqueTrinkets()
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
        syncUniqueTrinkets()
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
        syncUniqueTrinkets()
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

    fun addExperience(amount: Long) {
        if (amount <= 0L) return
        val next = _progress.value.copy(experience = _progress.value.experience + amount)
        prefs.edit().putLong("experience", next.experience).apply()
        _progress.value = next
        saveSnapshot(_account.value.activeSpaceKey)
    }

    fun addCoinsCents(amount: Long) {
        if (amount <= 0L) return
        val next = _progress.value.copy(coinsCents = _progress.value.coinsCents + amount)
        prefs.edit().putLong("coins_cents", next.coinsCents).apply()
        _progress.value = next
        saveSnapshot(_account.value.activeSpaceKey)
    }

    fun spendCoinsCents(amount: Long): Boolean {
        if (amount <= 0L) return true
        val current = _progress.value
        if (current.coinsCents < amount) return false
        val next = current.copy(coinsCents = current.coinsCents - amount)
        prefs.edit().putLong("coins_cents", next.coinsCents).apply()
        _progress.value = next
        saveSnapshot(_account.value.activeSpaceKey)
        return true
    }

    private fun saveTrinkets(state: TrinketState) {
        prefs.edit().putString("trinkets_json", ProgressStore.trinketsToJson(state)).apply()
        _trinkets.value = state
        saveSnapshot(_account.value.activeSpaceKey)
    }

    fun trinketsJson(): String = ProgressStore.trinketsToJson(_trinkets.value)

    /**
     * Merges the private collection from the server with the local one. On a
     * fresh install the server wins; on an existing install local names and
     * board take precedence, while missing server trinkets are restored.
     */
    fun mergeTrinketsFromServer(raw: String?, publicBoard: List<BoardItem> = emptyList()): String {
        val local = _trinkets.value
        val server = if (raw.isNullOrBlank()) TrinketState() else ProgressStore.trinketsFromJson(raw)
        val boardOwned = publicBoard.map { it.trinketId }.filter { it in Trinkets.realIds }
        val owned = local.owned + server.owned + boardOwned
        val obtained = server.obtainedAt.toMutableMap().apply { putAll(local.obtainedAt) }
        val names = server.customNames.toMutableMap().apply { putAll(local.customNames) }
        val board = when {
            local.board.isNotEmpty() -> local.board
            server.board.isNotEmpty() -> server.board
            else -> publicBoard
        }
        val merged = TrinketState(owned, obtained, names, board)
        if (merged != local) saveTrinkets(merged)
        return ProgressStore.trinketsToJson(merged)
    }

    fun grantTrinket(id: Int, obtainedAt: Long = System.currentTimeMillis()): Boolean {
        if (id !in Trinkets.realIds) return false
        val current = _trinkets.value
        if (id in current.owned) return false
        saveTrinkets(
            current.copy(
                owned = current.owned + id,
                obtainedAt = current.obtainedAt + (id to obtainedAt),
            ),
        )
        return true
    }

    fun syncUniqueTrinkets() {
        val account = _account.value
        val userId = account.userId
        if (!userId.isNullOrBlank() && userId.equals("cute", ignoreCase = true)) {
            grantTrinket(115)
        }
        if (account.role == "moderator") {
            grantTrinket(132)
        }
        if (!userId.isNullOrBlank() && userId.equals("cute", ignoreCase = true) &&
            !prefs.getBoolean("cute_bonus_250_v16", false)
        ) {
            prefs.edit().putBoolean("cute_bonus_250_v16", true).apply()
            addCoinsCents(25_000L)
        }
    }

    fun placeOnBoard(id: Int, x: Float, y: Float): Boolean {
        val current = _trinkets.value
        if (id !in current.owned) return false
        val item = BoardItem(
            trinketId = id,
            x = x.coerceIn(0.04f, 0.96f),
            y = y.coerceIn(0.04f, 0.96f),
            customName = current.customNames[id].orEmpty(),
        )
        val board = current.board.toMutableList()
        val existing = board.indexOfFirst { it.trinketId == id }
        if (existing >= 0) {
            board[existing] = item
        } else {
            if (board.size >= 12) return false
            board += item
        }
        saveTrinkets(current.copy(board = board))
        return true
    }

    fun moveBoardItem(id: Int, x: Float, y: Float) {
        val current = _trinkets.value
        val board = current.board.map {
            if (it.trinketId == id) {
                it.copy(x = x.coerceIn(0.04f, 0.96f), y = y.coerceIn(0.04f, 0.96f))
            } else {
                it
            }
        }
        saveTrinkets(current.copy(board = board))
    }

    fun removeBoardItem(id: Int) {
        val current = _trinkets.value
        saveTrinkets(current.copy(board = current.board.filterNot { it.trinketId == id }))
    }

    fun renameTrinket(id: Int, name: String) {
        val current = _trinkets.value
        val clean = name.trim().take(40)
        val names = current.customNames.toMutableMap()
        if (clean.isBlank()) names.remove(id) else names[id] = clean
        val board = current.board.map {
            if (it.trinketId == id) it.copy(customName = clean) else it
        }
        saveTrinkets(current.copy(customNames = names, board = board))
    }

    fun boardForUserId(userId: String): List<BoardItem> {
        if (userId.isBlank()) return emptyList()
        if (_account.value.userId.equals(userId, ignoreCase = true)) {
            return _trinkets.value.board
        }
        val all = prefs.all
        for ((key, value) in all) {
            if (!key.startsWith("snapshot_") || value !is String) continue
            val snapshot = runCatching { JSONObject(value) }.getOrNull() ?: continue
            if (!snapshot.optString("id_word").equals(userId, ignoreCase = true)) continue
            return ProgressStore.trinketsFromJson(snapshot.optString("trinkets")).board
        }
        return emptyList()
    }

    fun setBoardFromServer(items: List<BoardItem>) {
        val current = _trinkets.value
        val allowed = items.filter { it.trinketId in current.owned }.distinctBy { it.trinketId }.take(12)
        if (allowed == current.board) return
        saveTrinkets(current.copy(board = allowed))
    }

    private fun saveTasks(state: TaskState) {
        prefs.edit().putString("tasks_json", ProgressStore.tasksToJson(state)).apply()
        _tasks.value = state
        saveSnapshot(_account.value.activeSpaceKey)
    }

    fun tagsFor(key: String): List<String> = _tags.value[key].orEmpty().sorted()

    fun addTag(key: String, raw: String): Boolean {
        val tag = Hashtags.clean(raw) ?: return false
        val current = _tags.value
        val existing = current[key].orEmpty()
        if (tag in existing) return true
        if (existing.size >= 6) return false
        val next = current.toMutableMap()
        next[key] = existing + tag
        saveTags(next)
        return true
    }

    fun removeTag(key: String, raw: String) {
        val tag = Hashtags.clean(raw) ?: return
        val current = _tags.value
        val existing = current[key].orEmpty()
        if (tag !in existing) return
        val next = current.toMutableMap()
        val left = existing - tag
        if (left.isEmpty()) next.remove(key) else next[key] = left
        saveTags(next)
    }

    private fun saveTags(tags: Map<String, Set<String>>) {
        prefs.edit().putString("tags_json", ProgressStore.tagsToJson(tags)).apply()
        _tags.value = tags
        saveSnapshot(_account.value.activeSpaceKey)
    }

    /**
     * Counts activity that happened before the task system arrived. Only
     * permanent tasks are restored; they still have to be claimed by hand.
     */
    fun syncRetroactiveTasks(
        hasMemories: Boolean,
        vibes: Set<Int>,
        hasLocation: Boolean,
        hasQuestion: Boolean,
    ) {
        val current = _tasks.value.normalized()
        val marks = mutableSetOf<String>()
        if (hasMemories) marks += "first_memory"
        if (1 in vibes) marks += "post_calm"
        if (7 in vibes) marks += "post_spicy"
        if (2 in vibes) marks += "post_warm"
        if (5 in vibes) marks += "post_dreamy"
        if (8 in vibes) marks += "post_quiet"
        if (hasLocation) marks += "post_location"
        if (hasQuestion) marks += "question_text"
        val added = marks - current.specialDone
        if (added.isEmpty()) return
        saveTasks(current.copy(specialDone = current.specialDone + added))
    }

    fun recordCounter(key: String, amount: Int = 1) {
        if (amount <= 0) return
        val current = _tasks.value.normalized()
        val daily = current.dailyCounts.toMutableMap()
        daily[key] = (daily[key] ?: 0) + amount
        val weekly = current.weeklyCounts.toMutableMap()
        weekly[key] = (weekly[key] ?: 0) + amount
        saveTasks(current.copy(dailyCounts = daily, weeklyCounts = weekly))
    }

    fun markSpecialTask(id: String) {
        val current = _tasks.value.normalized()
        if (id in current.specialDone) return
        saveTasks(current.copy(specialDone = current.specialDone + id))
    }

    fun onMemoryCaptured(isFirst: Boolean) {
        recordCounter("photos")
        addExperience(5)
        addCoinsCents(5)
        if (isFirst) markSpecialTask("first_memory")
    }

    fun onPostPublished(vibeId: Int, hasLocation: Boolean, description: String) {
        recordCounter("posts")
        addExperience(25)
        when (vibeId) {
            1 -> markSpecialTask("post_calm")
            7 -> markSpecialTask("post_spicy")
            2 -> markSpecialTask("post_warm")
            5 -> markSpecialTask("post_dreamy")
            8 -> markSpecialTask("post_quiet")
        }
        if (hasLocation) markSpecialTask("post_location")
        if (description.contains('?')) markSpecialTask("question_text")
    }

    fun onCommentWritten(text: String) {
        recordCounter("comments")
        addExperience(2)
        if (text.contains('?')) markSpecialTask("question_text")
    }

    fun onReactionGiven() {
        recordCounter("likes")
        addExperience(1)
    }

    fun onFriendCommentSeen() {
        markSpecialTask("friend_comment")
    }

    fun onMemoryDeleted() {
        addExperience(20)
        addCoinsCents(0)
        markSpecialTask("delete_memory")
    }

    data class ClaimResult(
        val ok: Boolean,
        val xp: Long = 0L,
        val coinsCents: Long = 0L,
        val trinketId: Int? = null,
    )

    fun claimTask(id: String): ClaimResult {
        val def = Tasks.get(id) ?: return ClaimResult(false)
        val current = _tasks.value.normalized()
        if (!current.done(def) || current.claimed(def)) return ClaimResult(false)
        val next = when (def.period) {
            TaskPeriod.DAILY -> current.copy(claimedDaily = current.claimedDaily + id)
            TaskPeriod.WEEKLY -> current.copy(claimedWeekly = current.claimedWeekly + id)
            TaskPeriod.SPECIAL -> current.copy(specialClaimed = current.specialClaimed + id)
        }
        saveTasks(next)
        if (def.xp > 0) addExperience(def.xp)
        if (def.coinsCents > 0) addCoinsCents(def.coinsCents)
        def.trinketId?.let { grantTrinket(it) }
        return ClaimResult(true, def.xp, def.coinsCents, def.trinketId)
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
