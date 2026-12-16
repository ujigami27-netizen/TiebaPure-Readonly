package dev.infinityf4p.tiebapure.peace

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PeaceActionCategory(val label: String) {
    SocialOutput("社交输出"),
    PersonalCuration("个人整理"),
}

enum class PeaceWriteAction(
    val label: String,
    val category: PeaceActionCategory,
) {
    PostThread("发帖", PeaceActionCategory.SocialOutput),
    ReplyContent("回复/楼中楼", PeaceActionCategory.SocialOutput),
    EditProfile("修改个人资料", PeaceActionCategory.SocialOutput),
    DeleteThread("删除帖子", PeaceActionCategory.SocialOutput),
    FollowUser("关注/取关用户", PeaceActionCategory.PersonalCuration),
    FollowForum("关注/取关贴吧", PeaceActionCategory.PersonalCuration),
    LikePost("点赞/取消点赞", PeaceActionCategory.PersonalCuration),
    FavoriteThread("云端收藏/取消收藏", PeaceActionCategory.PersonalCuration),
    SignForum("贴吧签到", PeaceActionCategory.PersonalCuration),
}

enum class PeaceAutoRevertDuration(
    val label: String,
    val durationMillis: Long?,
) {
    FifteenMinutes("15 分钟后自动回锁", 15 * 60_000L),
    ThirtyMinutes("30 分钟后自动回锁", 30 * 60_000L),
    UntilAppRestart("仅本次运行（重启后回锁）", null),
}

data class PeaceBlockedEvent(
    val timestampMillis: Long,
    val action: PeaceWriteAction,
    val detail: String,
)

/**
 * Runtime policy state for 贴吧Peace.
 *
 * Design principles (informed by PiliPeace's lossless runtime gating):
 * 1. [peaceModeEnabled] is memory-only and ALWAYS starts `true` on every cold start.
 * 2. Social output ([PeaceActionCategory.SocialOutput]) is strictly blocked while Peace Mode is on.
 * 3. Low-friction personal curation toggles default to `false` (strict zero-write out of the box),
 *    but can be selectively enabled in the hidden Peace Mode control panel without unlocking posting/replying.
 * 4. External sharing (outbound share intents) is permanently disabled regardless of mode.
 */
data class PeacePolicyState(
    val peaceModeEnabled: Boolean = true,
    val temporaryUnlockExpiresAtMillis: Long? = null,
    val selectedAutoRevert: PeaceAutoRevertDuration = PeaceAutoRevertDuration.FifteenMinutes,
    val allowFollows: Boolean = false,
    val allowLikesAndFavorites: Boolean = false,
    val allowForumSign: Boolean = false,
    val blockedEvents: List<PeaceBlockedEvent> = emptyList(),
) {
    val canPost: Boolean get() = !peaceModeEnabled
    val canReply: Boolean get() = !peaceModeEnabled
    val canEditProfile: Boolean get() = !peaceModeEnabled
    val canDeleteThread: Boolean get() = !peaceModeEnabled
    val canFollow: Boolean get() = !peaceModeEnabled || allowFollows
    val canLike: Boolean get() = !peaceModeEnabled || allowLikesAndFavorites
    val canFavorite: Boolean get() = !peaceModeEnabled || allowLikesAndFavorites
    val canSignForum: Boolean get() = !peaceModeEnabled || allowForumSign
    val canShareExternally: Boolean get() = false

    fun isActionAllowed(action: PeaceWriteAction): Boolean = when (action) {
        PeaceWriteAction.PostThread -> canPost
        PeaceWriteAction.ReplyContent -> canReply
        PeaceWriteAction.EditProfile -> canEditProfile
        PeaceWriteAction.DeleteThread -> canDeleteThread
        PeaceWriteAction.FollowUser, PeaceWriteAction.FollowForum -> canFollow
        PeaceWriteAction.LikePost -> canLike
        PeaceWriteAction.FavoriteThread -> canFavorite
        PeaceWriteAction.SignForum -> canSignForum
    }

    fun remainingUnlockMillis(nowMillis: Long): Long? {
        if (peaceModeEnabled) return null
        val expiresAt = temporaryUnlockExpiresAtMillis ?: return null
        return (expiresAt - nowMillis).coerceAtLeast(0L)
    }
}

interface PeacePolicyPreferences {
    fun loadAllowFollows(): Boolean
    fun loadAllowLikesAndFavorites(): Boolean
    fun loadAllowForumSign(): Boolean
    fun loadAutoRevert(): PeaceAutoRevertDuration
    fun saveAllowFollows(value: Boolean)
    fun saveAllowLikesAndFavorites(value: Boolean)
    fun saveAllowForumSign(value: Boolean)
    fun saveAutoRevert(value: PeaceAutoRevertDuration)
}

class InMemoryPeacePolicyPreferences : PeacePolicyPreferences {
    private var allowFollows = false
    private var allowLikesAndFavorites = false
    private var allowForumSign = false
    private var autoRevert = PeaceAutoRevertDuration.FifteenMinutes

    override fun loadAllowFollows(): Boolean = allowFollows
    override fun loadAllowLikesAndFavorites(): Boolean = allowLikesAndFavorites
    override fun loadAllowForumSign(): Boolean = allowForumSign
    override fun loadAutoRevert(): PeaceAutoRevertDuration = autoRevert
    override fun saveAllowFollows(value: Boolean) { allowFollows = value }
    override fun saveAllowLikesAndFavorites(value: Boolean) { allowLikesAndFavorites = value }
    override fun saveAllowForumSign(value: Boolean) { allowForumSign = value }
    override fun saveAutoRevert(value: PeaceAutoRevertDuration) { autoRevert = value }
}

class SharedPrefsPeacePolicyPreferences(context: Context) : PeacePolicyPreferences {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadAllowFollows(): Boolean = prefs.getBoolean(KEY_ALLOW_FOLLOWS, false)
    override fun loadAllowLikesAndFavorites(): Boolean = prefs.getBoolean(KEY_ALLOW_LIKES_FAVORITES, false)
    override fun loadAllowForumSign(): Boolean = prefs.getBoolean(KEY_ALLOW_FORUM_SIGN, false)
    override fun loadAutoRevert(): PeaceAutoRevertDuration {
        val raw = prefs.getString(KEY_AUTO_REVERT, null)
        return PeaceAutoRevertDuration.entries.firstOrNull { it.name == raw }
            ?: PeaceAutoRevertDuration.FifteenMinutes
    }

    override fun saveAllowFollows(value: Boolean) {
        prefs.edit().putBoolean(KEY_ALLOW_FOLLOWS, value).apply()
    }

    override fun saveAllowLikesAndFavorites(value: Boolean) {
        prefs.edit().putBoolean(KEY_ALLOW_LIKES_FAVORITES, value).apply()
    }

    override fun saveAllowForumSign(value: Boolean) {
        prefs.edit().putBoolean(KEY_ALLOW_FORUM_SIGN, value).apply()
    }

    override fun saveAutoRevert(value: PeaceAutoRevertDuration) {
        prefs.edit().putString(KEY_AUTO_REVERT, value.name).apply()
    }

    private companion object {
        const val PREFS_NAME = "tiebapeace_policy_v1"
        const val KEY_ALLOW_FOLLOWS = "allow_follows"
        const val KEY_ALLOW_LIKES_FAVORITES = "allow_likes_favorites"
        const val KEY_ALLOW_FORUM_SIGN = "allow_forum_sign"
        const val KEY_AUTO_REVERT = "auto_revert"
    }
}

class PeacePolicyController(
    private val preferences: PeacePolicyPreferences = InMemoryPeacePolicyPreferences(),
    private val scope: CoroutineScope? = null,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow(
        PeacePolicyState(
            peaceModeEnabled = true,
            temporaryUnlockExpiresAtMillis = null,
            selectedAutoRevert = preferences.loadAutoRevert(),
            allowFollows = preferences.loadAllowFollows(),
            allowLikesAndFavorites = preferences.loadAllowLikesAndFavorites(),
            allowForumSign = preferences.loadAllowForumSign(),
            blockedEvents = emptyList(),
        ),
    )
    val state: StateFlow<PeacePolicyState> = _state.asStateFlow()

    @Volatile
    private var autoRevertJob: Job? = null

    fun enforceAutoRevertIfExpired(): PeacePolicyState {
        val current = _state.value
        val expiresAt = current.temporaryUnlockExpiresAtMillis
        if (!current.peaceModeEnabled && expiresAt != null && nowMillis() >= expiresAt) {
            relockNow()
            return _state.value
        }
        return current
    }

    fun isAllowed(action: PeaceWriteAction): Boolean {
        val current = enforceAutoRevertIfExpired()
        return current.isActionAllowed(action)
    }

    fun checkOrBlock(action: PeaceWriteAction, detail: String = action.label) {
        if (!isAllowed(action)) {
            recordBlocked(action, detail)
            throw PeaceReadOnlyBlockedException(detail)
        }
    }

    fun recordBlocked(action: PeaceWriteAction, detail: String = action.label) {
        val event = PeaceBlockedEvent(
            timestampMillis = nowMillis(),
            action = action,
            detail = detail,
        )
        _state.update { current ->
            current.copy(
                blockedEvents = (listOf(event) + current.blockedEvents).take(MAX_BLOCKED_EVENTS),
            )
        }
    }

    fun clearBlockedEvents() {
        _state.update { it.copy(blockedEvents = emptyList()) }
    }

    fun setSelectedAutoRevert(duration: PeaceAutoRevertDuration) {
        preferences.saveAutoRevert(duration)
        _state.update { it.copy(selectedAutoRevert = duration) }
    }

    fun setAllowFollows(enabled: Boolean) {
        preferences.saveAllowFollows(enabled)
        _state.update { it.copy(allowFollows = enabled) }
    }

    fun setAllowLikesAndFavorites(enabled: Boolean) {
        preferences.saveAllowLikesAndFavorites(enabled)
        _state.update { it.copy(allowLikesAndFavorites = enabled) }
    }

    fun setAllowForumSign(enabled: Boolean) {
        preferences.saveAllowForumSign(enabled)
        _state.update { it.copy(allowForumSign = enabled) }
    }

    fun temporarilyUnlock(duration: PeaceAutoRevertDuration = _state.value.selectedAutoRevert) {
        autoRevertJob?.cancel()
        preferences.saveAutoRevert(duration)
        val durationMs = duration.durationMillis
        val expiresAt = durationMs?.let { nowMillis() + it }
        _state.update {
            it.copy(
                peaceModeEnabled = false,
                selectedAutoRevert = duration,
                temporaryUnlockExpiresAtMillis = expiresAt,
            )
        }
        if (durationMs != null && scope != null) {
            autoRevertJob = scope.launch {
                delay(durationMs)
                enforceAutoRevertIfExpired()
            }
        }
    }

    fun relockNow() {
        autoRevertJob?.cancel()
        autoRevertJob = null
        _state.update {
            it.copy(
                peaceModeEnabled = true,
                temporaryUnlockExpiresAtMillis = null,
            )
        }
    }

    companion object {
        const val COOLDOWN_SECONDS = 10
        const val HIDDEN_ENTRY_TAPS = 5
        const val MAX_BLOCKED_EVENTS = 50
    }
}
