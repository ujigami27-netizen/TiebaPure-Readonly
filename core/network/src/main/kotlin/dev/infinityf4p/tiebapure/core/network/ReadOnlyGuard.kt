package dev.infinityf4p.tiebapure.core.network

import dev.infinityf4p.tiebapure.core.model.Account
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionReceipt
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionRequest
import dev.infinityf4p.tiebapure.core.model.Forum
import dev.infinityf4p.tiebapure.core.model.ForumMembership
import dev.infinityf4p.tiebapure.core.model.ForumSignResult
import dev.infinityf4p.tiebapure.core.model.OwnThreadDeletionTarget
import dev.infinityf4p.tiebapure.core.model.TiebaLikeObjectType
import dev.infinityf4p.tiebapure.core.model.UserProfileEditRequest
import dev.infinityf4p.tiebapure.core.model.UserSummary
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Interceptor
import okhttp3.Response

/**
 * 网络层只读护栏：当 [isReadOnly] 返回 true 时，在任何字节发出设备前无条件拦截所有贴吧写入路径
 * 以及携带 [WriteDispatchTracker] 写入传输标记的请求（涵盖重定向后的目标路径与路径变形）。
 * 默认无参构造始终处于只读拦截状态。
 */
class ReadOnlyNetworkInterceptor(
    private val isReadOnly: () -> Boolean = { true },
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!isReadOnly()) return chain.proceed(request)
        val encodedPath = request.url.encodedPath
        val decodedPath = "/" + request.url.pathSegments.filter(String::isNotEmpty).joinToString("/")
        if (request.tag(WriteDispatchTracker::class.java) != null) {
            throw TiebaNetworkException.InvalidRequest("只读模式已拦截写入传输请求：$encodedPath")
        }
        if (isBlockedWritePath(encodedPath) || isBlockedWritePath(decodedPath)) {
            throw TiebaNetworkException.InvalidRequest("只读模式已拦截写入请求：$encodedPath")
        }
        return chain.proceed(request)
    }

    companion object {
        private val duplicateSlashes = Regex("/+")

        private val blockedPaths: Set<String> = buildSet {
            TiebaEndpoint.All
                .filter { it.access == EndpointAccess.AuthenticatedWrite }
                .forEach { add(normalizePath(it.url.encodedPath)) }
            add(normalizePath("/mo/q/apubpost"))
            add(normalizePath("/mo/q/cooluploadpic"))
        }

        internal fun normalizePath(encodedPath: String): String {
            val collapsed = encodedPath.trim().replace(duplicateSlashes, "/")
            val withoutTrailingSlash = if (collapsed.length > 1) collapsed.trimEnd('/') else collapsed
            return withoutTrailingSlash.lowercase()
        }

        fun isBlockedWritePath(encodedPath: String): Boolean = normalizePath(encodedPath) in blockedPaths
    }
}

/**
 * 服务层纯只读实现：会话回调为安全空操作，所有写入操作快速失败。
 */
class ReadOnlyTiebaWriteService : TiebaWriteService {
    private fun blocked(): Nothing =
        throw ContentSubmissionException.Unsupported("当前处于只读保护模式，已禁用写入操作。")

    override suspend fun activateSession(account: Account) = Unit

    override suspend fun invalidateAndDrain(account: Account) = Unit

    override suspend fun setUserFollowed(account: Account, user: UserSummary, followed: Boolean) = blocked()

    override suspend fun setForumFollowed(account: Account, forum: Forum, followed: Boolean): ForumMembership = blocked()

    override suspend fun setPostLiked(
        account: Account,
        threadId: Long,
        postId: ULong,
        objectType: TiebaLikeObjectType,
        liked: Boolean,
    ) = blocked()

    override suspend fun setThreadFavorite(account: Account, threadId: Long, postId: ULong, favorited: Boolean) = blocked()

    override suspend fun signForum(account: Account, forum: Forum): ForumSignResult = blocked()

    override suspend fun updateOwnProfile(account: Account, request: UserProfileEditRequest) = blocked()

    override suspend fun deleteOwnThread(account: Account, target: OwnThreadDeletionTarget) = blocked()

    override suspend fun submitContent(account: Account, request: ContentSubmissionRequest): ContentSubmissionReceipt =
        blocked()
}

/**
 * 可逆服务层只读代理：默认拦截所有写入；在设置深处临时解除只读期间直接委托给上游原版 [delegate]，
 * 保证 100% 复用原版写门禁与风控机制；恢复只读时自动排空写入会话，且不混淆真实账号登出状态。
 */
class SwitchableTiebaWriteService(
    private val isReadOnly: () -> Boolean,
    private val delegate: TiebaWriteService,
    private val readOnlyFallback: TiebaWriteService = ReadOnlyTiebaWriteService(),
) : TiebaWriteService {
    private val sessionLock = Mutex()
    private val drainedByReadOnlyLock = mutableSetOf<Account>()

    override suspend fun activateSession(account: Account) {
        sessionLock.withLock {
            drainedByReadOnlyLock.remove(account)
        }
        delegate.activateSession(account)
    }

    override suspend fun invalidateAndDrain(account: Account) {
        sessionLock.withLock {
            // 账号真实登出或失效时清除只读恢复标记，避免后续误激活已登出会话
            drainedByReadOnlyLock.remove(account)
        }
        delegate.invalidateAndDrain(account)
    }

    /** 恢复只读保护时排空当前账号的飞行中写请求，并记录为“仅因只读锁定排空”。 */
    suspend fun drainForReadOnlyLock(account: Account) {
        sessionLock.withLock {
            drainedByReadOnlyLock.add(account)
        }
        delegate.invalidateAndDrain(account)
    }

    /** 临时解除只读保护时，仅重新打开此前因只读锁定而关闭的会话门禁。 */
    suspend fun resumeForTemporaryUnlock(account: Account) {
        val shouldReactivate = sessionLock.withLock {
            drainedByReadOnlyLock.remove(account)
        }
        if (shouldReactivate) {
            delegate.activateSession(account)
        }
    }

    private suspend fun activeService(account: Account): TiebaWriteService {
        if (isReadOnly()) return readOnlyFallback
        resumeForTemporaryUnlock(account)
        return delegate
    }

    override suspend fun setUserFollowed(account: Account, user: UserSummary, followed: Boolean) =
        activeService(account).setUserFollowed(account, user, followed)

    override suspend fun setForumFollowed(account: Account, forum: Forum, followed: Boolean): ForumMembership =
        activeService(account).setForumFollowed(account, forum, followed)

    override suspend fun setPostLiked(
        account: Account,
        threadId: Long,
        postId: ULong,
        objectType: TiebaLikeObjectType,
        liked: Boolean,
    ) = activeService(account).setPostLiked(account, threadId, postId, objectType, liked)

    override suspend fun setThreadFavorite(account: Account, threadId: Long, postId: ULong, favorited: Boolean) =
        activeService(account).setThreadFavorite(account, threadId, postId, favorited)

    override suspend fun signForum(account: Account, forum: Forum): ForumSignResult =
        activeService(account).signForum(account, forum)

    override suspend fun updateOwnProfile(account: Account, request: UserProfileEditRequest) =
        activeService(account).updateOwnProfile(account, request)

    override suspend fun deleteOwnThread(account: Account, target: OwnThreadDeletionTarget) =
        activeService(account).deleteOwnThread(account, target)

    override suspend fun submitContent(account: Account, request: ContentSubmissionRequest): ContentSubmissionReceipt =
        activeService(account).submitContent(account, request)
}
