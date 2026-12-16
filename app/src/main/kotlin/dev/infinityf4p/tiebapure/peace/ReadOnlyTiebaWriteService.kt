package dev.infinityf4p.tiebapure.peace

import dev.infinityf4p.tiebapure.core.model.Account
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionKind
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionReceipt
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionRequest
import dev.infinityf4p.tiebapure.core.model.Forum
import dev.infinityf4p.tiebapure.core.model.ForumMembership
import dev.infinityf4p.tiebapure.core.model.ForumSignResult
import dev.infinityf4p.tiebapure.core.model.OwnThreadDeletionTarget
import dev.infinityf4p.tiebapure.core.model.TiebaLikeObjectType
import dev.infinityf4p.tiebapure.core.model.UserProfileEditRequest
import dev.infinityf4p.tiebapure.core.model.UserSummary
import dev.infinityf4p.tiebapure.core.network.TiebaWriteService

class PeaceReadOnlyBlockedException(
    val action: String,
) : IllegalStateException("贴吧Peace 平和模式已拦截写操作：$action")

/**
 * Lossless network-layer guard wrapping [TiebaWriteService].
 * Every server mutation passes through [PeacePolicyController.checkOrBlock], ensuring:
 * - Zero writes leave the device while Peace Mode blocks that category.
 * - Blocked attempts are recorded in the in-memory audit log (never persisted to disk).
 * - Expired temporary unlocks immediately auto-revert before any network call executes.
 */
class ReadOnlyTiebaWriteService(
    private val delegate: TiebaWriteService,
    private val policy: PeacePolicyController = PeacePolicyController(),
) : TiebaWriteService {
    override suspend fun activateSession(account: Account) = delegate.activateSession(account)

    override suspend fun invalidateAndDrain(account: Account) = delegate.invalidateAndDrain(account)

    override suspend fun setUserFollowed(account: Account, user: UserSummary, followed: Boolean) {
        policy.checkOrBlock(
            action = PeaceWriteAction.FollowUser,
            detail = if (followed) "关注用户" else "取消关注用户",
        )
        delegate.setUserFollowed(account, user, followed)
    }

    override suspend fun setForumFollowed(account: Account, forum: Forum, followed: Boolean): ForumMembership {
        policy.checkOrBlock(
            action = PeaceWriteAction.FollowForum,
            detail = if (followed) "关注贴吧（${forum.name}）" else "取消关注贴吧（${forum.name}）",
        )
        return delegate.setForumFollowed(account, forum, followed)
    }

    override suspend fun setPostLiked(
        account: Account,
        threadId: Long,
        postId: ULong,
        objectType: TiebaLikeObjectType,
        liked: Boolean,
    ) {
        policy.checkOrBlock(
            action = PeaceWriteAction.LikePost,
            detail = if (liked) "点赞" else "取消点赞",
        )
        delegate.setPostLiked(account, threadId, postId, objectType, liked)
    }

    override suspend fun setThreadFavorite(
        account: Account,
        threadId: Long,
        postId: ULong,
        favorited: Boolean,
    ) {
        policy.checkOrBlock(
            action = PeaceWriteAction.FavoriteThread,
            detail = if (favorited) "云端收藏帖子" else "取消云端收藏",
        )
        delegate.setThreadFavorite(account, threadId, postId, favorited)
    }

    override suspend fun signForum(account: Account, forum: Forum): ForumSignResult {
        policy.checkOrBlock(
            action = PeaceWriteAction.SignForum,
            detail = "贴吧签到（${forum.name}）",
        )
        return delegate.signForum(account, forum)
    }

    override suspend fun updateOwnProfile(account: Account, request: UserProfileEditRequest) {
        policy.checkOrBlock(
            action = PeaceWriteAction.EditProfile,
            detail = "修改个人资料",
        )
        delegate.updateOwnProfile(account, request)
    }

    override suspend fun deleteOwnThread(account: Account, target: OwnThreadDeletionTarget) {
        policy.checkOrBlock(
            action = PeaceWriteAction.DeleteThread,
            detail = "删除帖子",
        )
        delegate.deleteOwnThread(account, target)
    }

    override suspend fun submitContent(
        account: Account,
        request: ContentSubmissionRequest,
    ): ContentSubmissionReceipt {
        val action = when (request.target.kind) {
            ContentSubmissionKind.NewThread -> PeaceWriteAction.PostThread
            else -> PeaceWriteAction.ReplyContent
        }
        policy.checkOrBlock(
            action = action,
            detail = if (action == PeaceWriteAction.PostThread) "发布新帖" else "回复帖子或楼中楼",
        )
        return delegate.submitContent(account, request)
    }
}
