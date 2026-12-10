package com.toolcute.swemory.ui

import android.app.Application
import android.graphics.Bitmap
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.toolcute.swemory.SwemoryApp
import com.toolcute.swemory.data.AppSettings
import com.toolcute.swemory.data.Hashtags
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.data.ProgressStore
import com.toolcute.swemory.data.Trinkets
import com.toolcute.swemory.data.TrinketState
import com.toolcute.swemory.data.ProgressState
import com.toolcute.swemory.data.TaskState
import com.toolcute.swemory.data.UserProfile
import com.toolcute.swemory.data.social.AdminOverview
import com.toolcute.swemory.data.social.AdminReport
import com.toolcute.swemory.data.social.AdminUser
import com.toolcute.swemory.data.social.AuthResult
import com.toolcute.swemory.data.social.FeedPage
import com.toolcute.swemory.data.social.MusicCatalog
import com.toolcute.swemory.data.social.ProfileMusic
import com.toolcute.swemory.data.social.PublicProfile
import com.toolcute.swemory.data.social.ReactionCounts
import com.toolcute.swemory.data.social.SocialComment
import com.toolcute.swemory.data.social.SocialException
import com.toolcute.swemory.data.social.SocialPost
import com.toolcute.swemory.data.social.SocialRepository
import com.toolcute.swemory.data.social.SocialUser
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.image.AvatarStore
import com.toolcute.swemory.image.VibeProcessor
import com.toolcute.swemory.util.LocationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import java.util.Random
import kotlin.math.roundToInt

data class PublishRequest(val memoryId: Long? = null)

private const val FEED_PAGE_LIMIT = 30

data class TopStat(val label: String, val percent: Int, val count: Int)

data class VibeStat(val vibeId: Int, val count: Int, val percent: Int)

data class MemoryStats(
    val total: Int = 0,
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
    val progress: StateFlow<ProgressState> = prefs.progress
    val trinkets: StateFlow<TrinketState> = prefs.trinkets
    val tasks: StateFlow<TaskState> = prefs.tasks
    val tags: StateFlow<Map<String, Set<String>>> = prefs.tags
    val deletion: StateFlow<com.toolcute.swemory.data.DeletionState> = prefs.deletion
    val account = prefs.account
    val social: SocialRepository = container.social

    private val _feed = MutableStateFlow<List<SocialPost>>(emptyList())
    val feed: StateFlow<List<SocialPost>> = _feed.asStateFlow()
    private var feedCursor: Long = 0L
    private var feedHasEnded: Boolean = false
    private val _feedEndedState = MutableStateFlow(false)
    val feedEnded: StateFlow<Boolean> = _feedEndedState.asStateFlow()
    private val _mySocialUser = MutableStateFlow<SocialUser?>(null)
    val mySocialUser: StateFlow<SocialUser?> = _mySocialUser.asStateFlow()
    private val _myLikesTotal = MutableStateFlow(0)
    val myLikesTotal: StateFlow<Int> = _myLikesTotal.asStateFlow()
    private val _feedLoading = MutableStateFlow(false)
    val feedLoading: StateFlow<Boolean> = _feedLoading.asStateFlow()
    private val _feedRefreshing = MutableStateFlow(false)
    val feedRefreshing: StateFlow<Boolean> = _feedRefreshing.asStateFlow()
    private val _feedError = MutableStateFlow<String?>(null)
    val feedError: StateFlow<String?> = _feedError.asStateFlow()
    private val _feedNode = MutableStateFlow<String?>(null)
    val feedNode: StateFlow<String?> = _feedNode.asStateFlow()
    private val _remainingToday = MutableStateFlow(0)
    val remainingToday: StateFlow<Int> = _remainingToday.asStateFlow()
    private val _myPublicPosts = MutableStateFlow<List<SocialPost>>(emptyList())
    val myPublicPosts: StateFlow<List<SocialPost>> = _myPublicPosts.asStateFlow()
    private val _socialBusy = MutableStateFlow(false)
    val socialBusy: StateFlow<Boolean> = _socialBusy.asStateFlow()
    private val _publishRequest = MutableStateFlow<PublishRequest?>(null)
    val publishRequest: StateFlow<PublishRequest?> = _publishRequest.asStateFlow()

    private val _pendingTagSearch = MutableStateFlow<String?>(null)
    val pendingTagSearch: StateFlow<String?> = _pendingTagSearch.asStateFlow()

    private val _headerCapture = MutableStateFlow(false)
    val headerCapture: StateFlow<Boolean> = _headerCapture.asStateFlow()

    private var trinketsSyncReady = false
    private var trinketsSyncUser: String? = null
    private var lastUploadedTrinkets: String = ""

    init {
        viewModelScope.launch {
            memories.collect { list ->
                if (list.isNotEmpty()) {
                    prefs.syncRetroactiveTasks(
                        hasMemories = true,
                        vibes = emptySet(),
                        hasLocation = false,
                        hasQuestion = false,
                    )
                }
            }
        }
        viewModelScope.launch {
            prefs.trinkets.collectLatest { state ->
                if (!trinketsSyncReady) return@collectLatest
                val json = ProgressStore.trinketsToJson(state)
                if (json == lastUploadedTrinkets) return@collectLatest
                delay(700)
                runCatching { social.updateTrinkets(json) }
                    .onSuccess { lastUploadedTrinkets = json }
            }
        }
    }

    val updateSnoozeUntil: Long get() = prefs.updateSnoozeUntil

    fun snoozeUpdate() = prefs.snoozeUpdate()

    fun clearUpdateSnooze() = prefs.clearUpdateSnooze()

    fun setTheme(id: Int) = prefs.setTheme(id)

    fun setFavouriteVibe(id: Int) = prefs.setFavouriteVibe(id)

    fun setBetaOverlay(enabled: Boolean) = prefs.setBetaOverlay(enabled)

    fun setWatermark(enabled: Boolean) = prefs.setWatermark(enabled)

    fun setFontChoice(choice: Int) = prefs.setFontChoice(choice)

    fun setLanguage(code: String) = prefs.setLanguage(code)

    fun canAddAccount(): Boolean = prefs.canAddAccount()

    data class PullResult(
        val trinketId: Int? = null,
        val noCoins: Boolean = false,
        val noItems: Boolean = false,
    )

    fun pullTrinket(bannerId: String): PullResult {
        if (!prefs.spendCoinsCents(10_000L)) return PullResult(noCoins = true)
        val owned = prefs.trinkets.value.owned
        val id = Trinkets.pull(bannerId, owned, kotlin.random.Random.Default)
        if (id == null) {
            prefs.addCoinsCents(10_000L)
            return PullResult(noItems = true)
        }
        prefs.grantTrinket(id)
        return PullResult(trinketId = id)
    }

    fun claimTask(id: String): com.toolcute.swemory.data.Prefs.ClaimResult =
        prefs.claimTask(id)

    fun placeOnBoard(id: Int, x: Float, y: Float) {
        if (prefs.placeOnBoard(id, x, y)) syncBoard()
    }

    fun moveBoardItem(id: Int, x: Float, y: Float) {
        prefs.moveBoardItem(id, x, y)
    }

    fun finishBoardDrag(id: Int, x: Float, y: Float) {
        prefs.moveBoardItem(id, x, y)
        syncBoard()
    }

    fun removeBoardItem(id: Int) {
        prefs.removeBoardItem(id)
        syncBoard()
    }

    fun renameTrinket(id: Int, name: String) {
        prefs.renameTrinket(id, name)
        syncBoard()
    }

    fun onFriendCommentSeen() {
        prefs.onFriendCommentSeen()
    }

    fun memoryTagKey(id: Long): String = "m:$id"

    fun postTagKey(id: String): String = "p:$id"

    fun tagsFor(key: String): List<String> = prefs.tagsFor(key)

    fun addTag(key: String, raw: String): Boolean = prefs.addTag(key, raw)

    fun removeTag(key: String, raw: String) = prefs.removeTag(key, raw)

    fun requestTagSearch(tag: String) {
        _pendingTagSearch.value = tag
    }

    fun consumeTagSearch(): String? {
        val value = _pendingTagSearch.value
        _pendingTagSearch.value = null
        return value
    }

    fun refreshRetroactiveTasks() {
        val mine = _myPublicPosts.value
        prefs.syncRetroactiveTasks(
            hasMemories = memories.value.isNotEmpty(),
            vibes = mine.map { it.vibeId }.toSet(),
            hasLocation = mine.any { it.location.mode != "hidden" },
            hasQuestion = mine.any { it.description.contains('?') },
        )
    }

    private fun syncBoard() {
        if (!prefs.account.value.isRegistered) return
        viewModelScope.launch {
            runCatching { social.updateBoard(prefs.trinkets.value.board) }
        }
    }

    fun switchAccount(index: Int) {
        if (prefs.switchAccount(index)) {
            _feed.value = emptyList()
            _myPublicPosts.value = emptyList()
            _mySocialUser.value = null
            _myLikesTotal.value = 0
            feedCursor = 0L
            feedHasEnded = false
            _feedEndedState.value = false
            trinketsSyncReady = false
            trinketsSyncUser = null
            lastUploadedTrinkets = ""
            refreshMe()
            refreshFeed()
            refreshMyPublicPosts()
        }
    }

    fun removeAccount(index: Int) {
        prefs.removeAccount(index)
        _feed.value = emptyList()
        _myPublicPosts.value = emptyList()
        _mySocialUser.value = null
        _myLikesTotal.value = 0
        feedCursor = 0L
        feedHasEnded = false
        _feedEndedState.value = false
        trinketsSyncReady = false
        trinketsSyncUser = null
        lastUploadedTrinkets = ""
        refreshFeed()
        refreshMyPublicPosts()
    }

    fun setName(name: String) {
        prefs.setName(name)
        if (prefs.account.value.isRegistered) {
            viewModelScope.launch {
                runCatching { social.updateName(name) }
                    .onSuccess { prefs.updateServerProfile(name = it.name) }
            }
        }
    }

    fun usePhotoAsAvatar(id: Long) {
        prefs.setAvatarPhoto(id)
        syncAvatarToServer()
    }

    fun clearAvatar() = prefs.clearAvatar()

    fun setHeaderPhoto(id: Long?) {
        prefs.setHeaderPhoto(id)
        syncHeaderToServer()
    }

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
        val entity = MemoryEntity(
            filePath = file.absolutePath,
            watermarkedPath = markedFile.absolutePath,
            createdAt = stamp,
            lat = location?.latitude,
            lon = location?.longitude,
            vibeId = vibeId,
            hintVibeId = hintVibeId,
            sizeBytes = size,
        )
        val id = repository.add(entity)
        prefs.onMemoryCaptured(totalBefore == 0)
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

    suspend fun delete(memory: MemoryEntity): com.toolcute.swemory.data.DeleteResult =
        repository.delete(memory)

    // ---------------------------------------------------------------------
    // Social / Memory List
    // ---------------------------------------------------------------------

    fun requestPublish(memoryId: Long? = null) {
        _publishRequest.value = PublishRequest(memoryId)
    }

    fun clearPublishRequest() {
        _publishRequest.value = null
    }

    fun completeGuestOnboarding() {
        prefs.completeGuestOnboarding()
        refreshFeed()
    }

    suspend fun socialRegister(name: String, password: String, requestedId: String?): AuthResult =
        withContext(Dispatchers.IO) {
            if (!prefs.canAddAccount()) throw SocialException("account_limit", 409)
            val result = social.register(name, password, requestedId)
            val saved = prefs.saveServerAccount(
                token = result.token,
                userId = result.user.id,
                name = result.user.name,
                role = result.user.role,
                verified = result.user.verified,
                frozen = result.user.frozen,
                avatarUrl = result.user.avatarUrl,
                headerUrl = result.user.headerUrl,
                inheritGuestSpace = !prefs.account.value.isRegistered,
            )
            if (!saved) throw SocialException("account_limit", 409)
            result
        }

    suspend fun socialLogin(id: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val result = social.login(id, password)
        val existing = prefs.account.value.accounts.any { it.userId.equals(result.user.id, true) }
        if (!existing && !prefs.canAddAccount()) throw SocialException("account_limit", 409)
        val saved = prefs.saveServerAccount(
            token = result.token,
            userId = result.user.id,
            name = result.user.name,
            role = result.user.role,
            verified = result.user.verified,
            frozen = result.user.frozen,
            avatarUrl = result.user.avatarUrl,
            headerUrl = result.user.headerUrl,
        )
        if (!saved) throw SocialException("account_limit", 409)
        result
    }

    suspend fun socialCandidates(): Pair<List<String>, Boolean> = social.candidates()

    fun refreshFeed(showSpinner: Boolean = true) {
        val space = prefs.account.value.activeSpaceKey
        viewModelScope.launch {
            if (showSpinner && _feed.value.isEmpty()) _feedLoading.value = true else _feedRefreshing.value = true
            try {
                val page = social.feed(limit = FEED_PAGE_LIMIT)
                if (prefs.account.value.activeSpaceKey == space) applyFeedPage(page, append = false)
                _feedError.value = null
            } catch (e: SocialException) {
                _feedError.value = friendlyError(e)
            } catch (e: Exception) {
                _feedError.value = "Лента пока не отвечает"
            } finally {
                _feedLoading.value = false
                _feedRefreshing.value = false
            }
        }
    }

    fun loadMoreFeed() {
        if (feedHasEnded || _feedLoading.value || _feedRefreshing.value) return
        if (prefs.account.value.activeSpaceKey.isBlank()) return
        val before = feedCursor
        if (before <= 0L) return
        val space = prefs.account.value.activeSpaceKey
        viewModelScope.launch {
            _feedRefreshing.value = true
            try {
                val page = social.feed(limit = FEED_PAGE_LIMIT, before = before)
                if (prefs.account.value.activeSpaceKey == space) applyFeedPage(page, append = true)
            } catch (_: Exception) {
            } finally {
                _feedRefreshing.value = false
            }
        }
    }

    private fun applyFeedPage(page: FeedPage, append: Boolean) {
        _feedNode.value = page.node
        _remainingToday.value = page.remainingToday
        val known = if (append) _feed.value.map { it.id }.toSet() else emptySet()
        val merged = if (append) {
            _feed.value + page.posts.filter { it.id !in known }
        } else {
            page.posts
        }
        val added = merged.size - (if (append) _feed.value.size else 0)
        feedCursor = merged.minOfOrNull { it.createdAt } ?: 0L
        feedHasEnded = page.posts.size < FEED_PAGE_LIMIT || (append && added <= 0)
        _feedEndedState.value = feedHasEnded
        _feed.value = smartFeedOrder(merged)
        page.me?.let { me ->
            _mySocialUser.value = me
            prefs.updateServerProfile(
                name = me.name,
                role = me.role,
                verified = me.verified,
                frozen = me.frozen,
                avatarUrl = me.avatarUrl,
                headerUrl = me.headerUrl,
            )
        }
        if (page.posts.isNotEmpty()) {
            viewModelScope.launch { migrateLocalPostTags() }
        }
    }

    /**
     * Keeps fresh posts first but avoids runs of the same author. A small
     * engagement bonus works only inside the newest window, so old viral posts
     * cannot push new memories out of the feed.
     */
    private fun smartFeedOrder(posts: List<SocialPost>): List<SocialPost> {
        if (posts.size < 3) return posts
        val remaining = posts.toMutableList()
        val out = ArrayList<SocialPost>(posts.size)
        var lastAuthor: String? = null
        while (remaining.isNotEmpty()) {
            val window = remaining.sortedByDescending { it.createdAt }.take(8)
            val freshAuthors = window.filter { !it.author.id.equals(lastAuthor, ignoreCase = true) }
            val candidates = if (freshAuthors.isNotEmpty()) freshAuthors else window
            val pick = candidates.maxWithOrNull(
                compareBy<SocialPost> {
                    it.createdAt + minOf(it.reactions.heart, 25) * 60_000L
                },
            ) ?: candidates.first()
            out += pick
            remaining.remove(pick)
            lastAuthor = pick.author.id
        }
        return out
    }

    private suspend fun syncPrivateTrinkets(serverJson: String, publicBoard: List<com.toolcute.swemory.data.BoardItem>) {
        val userId = prefs.account.value.userId ?: return
        if (trinketsSyncReady && trinketsSyncUser == userId) return
        val merged = prefs.mergeTrinketsFromServer(serverJson, publicBoard)
        trinketsSyncUser = userId
        trinketsSyncReady = true
        runCatching { social.updateTrinkets(merged) }
            .onSuccess { lastUploadedTrinkets = merged }
    }

    fun refreshMe() {
        if (!prefs.account.value.isRegistered) return
        val space = prefs.account.value.activeSpaceKey
        viewModelScope.launch {
            try {
                val me = social.me()
                if (prefs.account.value.activeSpaceKey != space) return@launch
                _remainingToday.value = me.remainingToday
                _feedNode.value = me.node
                _mySocialUser.value = me.user
                _myLikesTotal.value = me.likesTotal
                prefs.updateServerProfile(
                    name = me.user.name,
                    role = me.user.role,
                    verified = me.user.verified,
                    frozen = me.user.frozen,
                    avatarUrl = me.user.avatarUrl,
                    headerUrl = me.user.headerUrl,
                )
                syncPrivateTrinkets(me.trinkets, me.user.board)
            } catch (e: SocialException) {
                if (e.status == 401) prefs.clearServerSession()
            } catch (_: Exception) {
            }
        }
    }

    fun refreshMyPublicPosts() {
        val id = prefs.account.value.userId ?: return
        if (!prefs.account.value.isRegistered) return
        val space = prefs.account.value.activeSpaceKey
        viewModelScope.launch {
            try {
                val profile = social.publicProfile(id)
                if (prefs.account.value.activeSpaceKey == space) {
                    _myPublicPosts.value = profile.posts
                    refreshRetroactiveTasks()
                }
            } catch (_: Exception) {
            }
        }
    }

    suspend fun publishMemory(
        memory: MemoryEntity,
        description: String,
        locationMode: String = "hidden",
        publicLat: Double? = null,
        publicLon: Double? = null,
        place: String? = null,
    ): SocialPost = withContext(Dispatchers.IO) {
        val bytes = compressLocalImage(memory.filePath, 900, 82)
            ?: throw SocialException("invalid_image", 0)
        val realLat = memory.lat
        val realLon = memory.lon
        val mode = if (locationMode == "hidden" || realLat == null || realLon == null) "hidden" else locationMode
        val (post, remaining) = social.publish(
            image = bytes,
            description = description,
            vibeId = memory.vibeId,
            locationMode = mode,
            realLat = realLat,
            realLon = realLon,
            lat = if (mode == "approx") publicLat else realLat,
            lon = if (mode == "approx") publicLon else realLon,
            place = place ?: listOfNotNull(memory.city, memory.country).joinToString(", ").ifBlank { null },
        )
        _remainingToday.value = remaining
        _feed.value = listOf(post) + _feed.value.filter { it.id != post.id }
        _myPublicPosts.value = listOf(post) + _myPublicPosts.value.filter { it.id != post.id }
        prefs.onPostPublished(memory.vibeId, mode != "hidden", description)
        post
    }

    suspend fun updatePostLocation(
        postId: String,
        mode: String,
        lat: Double? = null,
        lon: Double? = null,
        place: String? = null,
    ): SocialPost = withContext(Dispatchers.IO) {
        val post = social.updateLocation(postId, mode, lat, lon, place)
        _feed.value = _feed.value.map { if (it.id == postId) post else it }
        _myPublicPosts.value = _myPublicPosts.value.map { if (it.id == postId) post else it }
        post
    }

    suspend fun updatePostTags(postId: String, tags: List<String>): SocialPost =
        withContext(Dispatchers.IO) {
            val clean = tags.mapNotNull { Hashtags.clean(it) }.distinct().take(6)
            val post = social.updatePostTags(postId, clean)
            _feed.value = _feed.value.map { if (it.id == postId) post else it }
            _myPublicPosts.value = _myPublicPosts.value.map { if (it.id == postId) post else it }
            post
        }

    /**
     * Older builds stored hashtags only on this device. Push every local post
     * tag to the server once (not just the first feed page), then drop the local
     * copy. Tags that belong to another account on the same device are skipped.
     */
    private suspend fun migrateLocalPostTags() {
        if (localTagMigrationRunning) return
        val userId = prefs.account.value.userId ?: return
        if (!prefs.account.value.isRegistered) return
        val keys = prefs.tags.value.keys.filter { it.startsWith("p:") }
        if (keys.isEmpty()) return
        localTagMigrationRunning = true
        try {
            for (key in keys) {
                val postId = key.removePrefix("p:")
                if (postId.isBlank()) continue
                val local = prefs.tagsFor(key)
                if (local.isEmpty()) continue
                val known = _feed.value.firstOrNull { it.id == postId }
                val post = known
                    ?: runCatching { social.postDetail(postId).post }.getOrNull()
                    ?: continue
                if (!post.author.id.equals(userId, ignoreCase = true)) continue
                val merged = (post.tags + local).mapNotNull { Hashtags.clean(it) }
                    .distinct().take(6)
                try {
                    val updated = if (merged == post.tags) post else social.updatePostTags(postId, merged)
                    local.forEach { prefs.removeTag(key, it) }
                    _feed.value = _feed.value.map { if (it.id == updated.id) updated else it }
                    _myPublicPosts.value = _myPublicPosts.value.map {
                        if (it.id == updated.id) updated else it
                    }
                } catch (_: Exception) {
                    // keep the local copy for the next attempt
                }
            }
        } finally {
            localTagMigrationRunning = false
        }
    }

    private var localTagMigrationRunning = false

    suspend fun socialPostDetail(id: String) = withContext(Dispatchers.IO) { social.postDetail(id) }

    suspend fun socialPublicProfile(id: String): PublicProfile =
        withContext(Dispatchers.IO) {
            val profile = social.publicProfile(id)
            if (profile.user.board.isEmpty()) {
                val localBoard = prefs.boardForUserId(profile.user.id)
                if (localBoard.isNotEmpty()) profile.copy(user = profile.user.copy(board = localBoard)) else profile
            } else {
                profile
            }
        }

    suspend fun socialComment(postId: String, text: String): SocialComment {
        _feed.value = _feed.value.map {
            if (it.id == postId) it.copy(comments = it.comments + 1) else it
        }
        return try {
            val comment = withContext(Dispatchers.IO) { social.comment(postId, text) }
            prefs.onCommentWritten(text)
            comment
        } catch (e: Exception) {
            _feed.value = _feed.value.map {
                if (it.id == postId) it.copy(comments = (it.comments - 1).coerceAtLeast(0)) else it
            }
            throw e
        }
    }

    suspend fun socialDeleteComment(commentId: String) = withContext(Dispatchers.IO) {
        social.deleteComment(commentId)
    }

    suspend fun socialDeletePost(postId: String) = withContext(Dispatchers.IO) {
        social.deletePost(postId)
        _feed.value = _feed.value.filterNot { it.id == postId }
        _myPublicPosts.value = _myPublicPosts.value.filterNot { it.id == postId }
    }

    suspend fun socialReact(postId: String, kind: String): Pair<ReactionCounts, String?> {
        val before = _feed.value.firstOrNull { it.id == postId }
        val beforeMine = _myPublicPosts.value.firstOrNull { it.id == postId }
        fun optimistic(post: SocialPost): SocialPost {
            val current = post.myReaction
            val next = if (current == kind) null else kind
            var heart = post.reactions.heart
            var broken = post.reactions.broken
            if (current == "heart") heart = (heart - 1).coerceAtLeast(0)
            if (current == "broken") broken = (broken - 1).coerceAtLeast(0)
            if (next == "heart") heart += 1
            if (next == "broken") broken += 1
            return post.copy(
                reactions = post.reactions.copy(heart = heart, broken = broken),
                myReaction = next,
            )
        }
        if (before != null) {
            _feed.value = _feed.value.map { if (it.id == postId) optimistic(it) else it }
        }
        if (beforeMine != null) {
            _myPublicPosts.value = _myPublicPosts.value.map { if (it.id == postId) optimistic(it) else it }
        }
        return try {
            val result = withContext(Dispatchers.IO) { social.react(postId, kind) }
            _feed.value = _feed.value.map {
                if (it.id == postId) it.copy(reactions = result.first, myReaction = result.second) else it
            }
            _myPublicPosts.value = _myPublicPosts.value.map {
                if (it.id == postId) it.copy(reactions = result.first, myReaction = result.second) else it
            }
            if (result.second != null) prefs.onReactionGiven()
            result
        } catch (e: Exception) {
            if (before != null) {
                _feed.value = _feed.value.map { if (it.id == postId) before else it }
            }
            if (beforeMine != null) {
                _myPublicPosts.value = _myPublicPosts.value.map { if (it.id == postId) beforeMine else it }
            }
            throw e
        }
    }

    suspend fun searchMusic(query: String): List<ProfileMusic> =
        withContext(Dispatchers.IO) { MusicCatalog.search(query) }

    suspend fun updateMyMusic(track: ProfileMusic?): SocialUser = withContext(Dispatchers.IO) {
        val user = social.updateMusic(track)
        _mySocialUser.value = user
        user
    }

    suspend fun socialReport(targetType: String, targetId: String, reason: String) =
        withContext(Dispatchers.IO) { social.report(targetType, targetId, reason) }

    fun probeServer(callback: (Pair<String, String>?) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { social.probe() }
            if (result != null) _feedNode.value = result.first
            callback(result)
        }
    }

    fun setServerBase(base: String) {
        prefs.setServerBase(base)
        _feed.value = emptyList()
        refreshFeed()
    }

    suspend fun adminOverview(): AdminOverview = withContext(Dispatchers.IO) { social.adminOverview() }

    suspend fun adminMe(): SocialUser = withContext(Dispatchers.IO) { social.me().user }

    suspend fun adminReports(): List<AdminReport> = withContext(Dispatchers.IO) { social.adminReports() }

    suspend fun adminUsers(query: String): List<AdminUser> =
        withContext(Dispatchers.IO) { social.adminUsers(query) }

    suspend fun adminPosts(): List<SocialPost> = withContext(Dispatchers.IO) { social.adminPosts() }

    suspend fun adminSetRole(id: String, role: String) = withContext(Dispatchers.IO) {
        social.setRole(id, role)
    }

    suspend fun adminFreeze(id: String, frozen: Boolean) = withContext(Dispatchers.IO) {
        social.freeze(id, frozen)
    }

    suspend fun adminSetPermissions(id: String, perms: List<String>) = withContext(Dispatchers.IO) {
        social.setPermissions(id, perms)
    }

    suspend fun adminResolveReport(id: String) = withContext(Dispatchers.IO) {
        social.resolveReport(id)
    }

    private fun friendlyError(e: SocialException): String = when (e.code) {
        "network" -> "Нет связи с сервером. Проверь сеть."
        "daily_limit" -> "На сегодня лимит публикаций исчерпан."
        "frozen" -> "Аккаунт заморожен. Публикация недоступна."
        "primary_required" -> "Регистрация сейчас недоступна: основной сервер offline."
        "description_too_long" -> "Описание длиннее 92 символов."
        "invalid_comment" -> "Комментарий должен быть от 1 до 42 символов."
        "id_taken" -> "Этот @ID уже занят."
        "id_reserved" -> "Этот @ID зарезервирован."
        "weak_password" -> "Пароль слишком короткий."
        "account_limit" -> "Достигнут лимит аккаунтов на этом устройстве."
        "no_location" -> "У этого поста нет сохранённой геолокации."
        "location_too_far" -> "Точка должна быть в пределах 250 метров."
        else -> "Не получилось. Код: ${e.code}"
    }

    private fun compressLocalImage(path: String, maxSide: Int, quality: Int): ByteArray? {
        val source = android.graphics.BitmapFactory.decodeFile(path) ?: return null
        return try {
            val scale = minOf(1f, maxSide.toFloat() / maxOf(source.width, source.height))
            val target = if (scale < 1f) {
                android.graphics.Bitmap.createScaledBitmap(
                    source,
                    (source.width * scale).toInt().coerceAtLeast(1),
                    (source.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                source
            }
            val out = ByteArrayOutputStream()
            target.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, out)
            if (target !== source) target.recycle()
            out.toByteArray()
        } finally {
            source.recycle()
        }
    }

    private fun currentAvatarBytes(): ByteArray? {
        val profile = prefs.profile.value
        val path = profile.avatarPhotoId?.let { id ->
            memories.value.firstOrNull { it.id == id }?.filePath
        } ?: profile.avatarPath
        return path?.let { compressLocalImage(it, 512, 88) }
    }

    private fun currentHeaderBytes(): ByteArray? {
        val profile = prefs.profile.value
        val path = profile.headerPhotoId?.let { id ->
            memories.value.firstOrNull { it.id == id }?.filePath
        }
        return path?.let { compressLocalImage(it, 1024, 86) }
    }

    private fun syncAvatarToServer() {
        if (!prefs.account.value.isRegistered) return
        val space = prefs.account.value.activeSpaceKey
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.Default) { currentAvatarBytes() } ?: return@launch
            runCatching { social.uploadAvatar(bytes) }
                .onSuccess {
                    if (prefs.account.value.activeSpaceKey == space) {
                        prefs.updateServerProfile(avatarUrl = it.avatarUrl)
                    }
                }
        }
    }

    private fun syncHeaderToServer() {
        if (!prefs.account.value.isRegistered) return
        val space = prefs.account.value.activeSpaceKey
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.Default) { currentHeaderBytes() } ?: return@launch
            runCatching { social.uploadHeader(bytes) }
                .onSuccess {
                    if (prefs.account.value.activeSpaceKey == space) {
                        prefs.updateServerProfile(headerUrl = it.headerUrl)
                    }
                }
        }
    }

    fun retrySyncProfileImages() {
        syncAvatarToServer()
        syncHeaderToServer()
    }

    fun computeStats(memories: List<MemoryEntity>): MemoryStats {
        if (memories.isEmpty()) {
            return MemoryStats()
        }
        val total = memories.size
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


    private fun percent(value: Int, total: Int): Int =
        if (total <= 0) 0 else (value.toDouble() / total * 100.0).roundToInt()

}
