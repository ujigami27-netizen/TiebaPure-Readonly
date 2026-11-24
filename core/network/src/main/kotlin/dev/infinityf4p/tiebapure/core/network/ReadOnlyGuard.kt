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
 * Network-layer guardrail that unconditionally blocks every Tieba write endpoint
 * before any bytes leave the device.
 */
class ReadOnlyNetworkInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        if (isBlockedWritePath(path)) {
            throw TiebaNetworkException.InvalidRequest("只读模式已拦截写入请求：$path")
        }
        return chain.proceed(request)
    }

    companion object {
        private val blockedPaths: Set<String> = buildSet {
            TiebaEndpoint.All
                .filter { it.access == EndpointAccess.AuthenticatedWrite }
                .forEach { add(it.url.encodedPath) }
            add("/mo/q/apubpost")
            add("/mo/q/cooluploadpic")
        }

        fun isBlockedWritePath(encodedPath: String): Boolean = encodedPath in blockedPaths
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
