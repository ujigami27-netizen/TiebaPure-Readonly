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
import okhttp3.Interceptor
import okhttp3.Response

/**
 * 网络层只读护栏：在任何字节发出设备前，无条件拦截所有贴吧写入路径以及携带
 * [WriteDispatchTracker] 写入传输标记的请求（涵盖重定向后的目标路径与路径变形）。
 */
class ReadOnlyNetworkInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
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
 * Service-layer read-only implementation of [TiebaWriteService].
 * Session lifecycle callbacks remain safe no-ops; all write operations fail fast.
 */
class ReadOnlyTiebaWriteService : TiebaWriteService {
    private fun blocked(): Nothing =
        throw ContentSubmissionException.Unsupported("当前为纯只读版本，已禁用写入操作。")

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
