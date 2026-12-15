package dev.infinityf4p.tiebapure.core.network

import dev.infinityf4p.tiebapure.core.model.Account
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionKind
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionRequest
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionTarget
import dev.infinityf4p.tiebapure.core.model.Forum
import dev.infinityf4p.tiebapure.core.model.OwnThreadDeletionTarget
import dev.infinityf4p.tiebapure.core.model.TiebaLikeObjectType
import dev.infinityf4p.tiebapure.core.model.UserProfileEditRequest
import dev.infinityf4p.tiebapure.core.model.UserProfileSex
import dev.infinityf4p.tiebapure.core.model.UserSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Request

class ReadOnlyGuardTest {
    @Test
    fun blocksAllAuthenticatedWriteEndpointsAndDynamicWebWritePaths() {
        val writeEndpoints = TiebaEndpoint.All.filter { it.access == EndpointAccess.AuthenticatedWrite }
        assertTrue(writeEndpoints.isNotEmpty())
        writeEndpoints.forEach { endpoint ->
            assertTrue(
                ReadOnlyNetworkInterceptor.isBlockedWritePath(endpoint.url.encodedPath),
                "Expected write path to be blocked: ${endpoint.url.encodedPath}",
            )
        }
        assertTrue(ReadOnlyNetworkInterceptor.isBlockedWritePath("/mo/q/apubpost"))
        assertTrue(ReadOnlyNetworkInterceptor.isBlockedWritePath("/mo/q/cooluploadpic"))
    }

    @Test
    fun blocksNormalizedPathVariantsSuchAsTrailingSlashDuplicateSlashAndCase() {
        assertTrue(ReadOnlyNetworkInterceptor.isBlockedWritePath("/c/c/agree/opAgree/"))
        assertTrue(ReadOnlyNetworkInterceptor.isBlockedWritePath("//c/c/agree/opAgree"))
        assertTrue(ReadOnlyNetworkInterceptor.isBlockedWritePath("/C/C/AGREE/OPAGREE"))
        assertTrue(ReadOnlyNetworkInterceptor.isBlockedWritePath("/MO/Q/APUBPOST/"))
        assertTrue(ReadOnlyNetworkInterceptor.isBlockedWritePath("///mo/q/cooluploadpic///"))
    }

    @Test
    fun allowsReadAndAuthenticationEndpoints() {
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.ThreadPage.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.Subposts.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.ForumPage.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.Personalized.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.SearchThread.url.encodedPath))
        // 已关注吧列表 (/c/f/forum/like) 为只读查询，不能被关注写路径 (/c/c/forum/like) 误杀
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.FollowedForums.url.encodedPath))
        assertTrue(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.FollowForum.url.encodedPath))
    }

    @Test
    fun blocksPercentEncodedAndRelativeSegmentWritePaths() {
        runBlocking {
            val server = MockWebServer()
            server.start()
            try {
                val client = TiebaHttpClientFactory.create(readOnly = true)
                val transport = TiebaTransport(client)
                val bypassPaths = listOf(
                    "/c/c/agree/%6fpAgree",
                    "/mo/q/%61pubpost",
                    "/c/f/../c/agree/opAgree",
                )
                bypassPaths.forEach { path ->
                    val request = Request.Builder()
                        .url(server.url(path))
                        .build()
                    assertFailsWith<TiebaNetworkException.InvalidRequest>(
                        "Expected encoded/relative write path to be blocked: $path",
                    ) {
                        transport.bytes(request)
                    }
                }
                assertEquals(0, server.requestCount)
            } finally {
                server.close()
            }
        }
    }

    @Test
    fun blocksAnyWriteTransportRequestEvenForUnknownFutureWritePaths() {
        runBlocking {
            val server = MockWebServer()
            server.start()
            try {
                val client = TiebaHttpClientFactory.create(readOnly = true)
                val transport = TiebaTransport(client)
                val unknownWriteRequest = Request.Builder()
                    .url(server.url("/c/c/future/newMutation"))
                    .build()

                assertFailsWith<TiebaNetworkException.InvalidRequest> {
                    transport.writeBytes(unknownWriteRequest)
                }
                assertEquals(0, server.requestCount)
            } finally {
                server.close()
            }
        }
    }

    @Test
    fun blocksRedirectToWriteEndpointAfterStrictRedirectInterceptor() {
        runBlocking {
            val server = MockWebServer()
            server.start()
            try {
                server.enqueue(
                    MockResponse.Builder()
                        .code(302)
                        .addHeader("Location", "https://tiebac.baidu.com/c/c/agree/opAgree")
                        .build(),
                )
                val client = TiebaHttpClientFactory.create(readOnly = true)
                val transport = TiebaTransport(client)
                val readRequest = Request.Builder()
                    .url(server.url("/c/f/pb/page"))
                    .build()

                assertFailsWith<TiebaNetworkException.InvalidRequest> {
                    transport.bytes(readRequest)
                }
                assertEquals(1, server.requestCount)
            } finally {
                server.close()
            }
        }
    }

    @Test
    fun readOnlyWriteServiceRejectsEveryMutation() {
        runBlocking {
            val service = ReadOnlyTiebaWriteService()
            val account = Account(
                uid = "1",
                name = "reader",
                displayName = "Reader",
                portrait = "tb.1.test",
                bduss = "bduss",
                stoken = "stoken",
                tbs = "test-tbs",
            )
            val user = UserSummary(2L, "other", "Other", "tb.1.other")
            val forum = Forum(1L, "test", "test吧")
            service.activateSession(account)
            service.invalidateAndDrain(account)

            assertFailsWith<ContentSubmissionException.Unsupported> {
                service.setUserFollowed(account, user, true)
            }
            assertFailsWith<ContentSubmissionException.Unsupported> {
                service.setForumFollowed(account, forum, true)
            }
            assertFailsWith<ContentSubmissionException.Unsupported> {
                service.setPostLiked(account, 100L, 1uL, TiebaLikeObjectType.Thread, true)
            }
            assertFailsWith<ContentSubmissionException.Unsupported> {
                service.setThreadFavorite(account, 100L, 1uL, true)
            }
            assertFailsWith<ContentSubmissionException.Unsupported> {
                service.signForum(account, forum)
            }
            assertFailsWith<ContentSubmissionException.Unsupported> {
                service.updateOwnProfile(account, UserProfileEditRequest("nick", "intro", UserProfileSex.Unspecified))
            }
            assertFailsWith<ContentSubmissionException.Unsupported> {
                service.deleteOwnThread(account, OwnThreadDeletionTarget(1L, "test", 100L, 1uL))
            }
            assertFailsWith<ContentSubmissionException.Unsupported> {
                service.submitContent(
                    account,
                    ContentSubmissionRequest(
                        target = ContentSubmissionTarget(ContentSubmissionKind.NewThread, 1L, "test"),
                        title = "title",
                        body = "body",
                    ),
                )
            }
        }
    }

    @Test
    fun switchableNetworkInterceptorFollowsDynamicReadOnlyPredicate() {
        runBlocking {
            val server = MockWebServer()
            server.start()
            try {
                var readOnly = true
                val client = TiebaHttpClientFactory.create(isReadOnly = { readOnly })
                val transport = TiebaTransport(client)
                val writeRequest = Request.Builder()
                    .url(server.url("/c/c/agree/opAgree"))
                    .build()

                assertFailsWith<TiebaNetworkException.InvalidRequest> {
                    transport.writeBytes(writeRequest)
                }
                assertEquals(0, server.requestCount)

                readOnly = false
                server.enqueue(MockResponse.Builder().code(200).body("ok").build())
                assertEquals("ok", transport.writeBytes(writeRequest).decodeToString())
                assertEquals(1, server.requestCount)

                readOnly = true
                assertFailsWith<TiebaNetworkException.InvalidRequest> {
                    transport.writeBytes(writeRequest)
                }
                assertEquals(1, server.requestCount)
            } finally {
                server.close()
            }
        }
    }

    @Test
    fun switchableWriteServiceDelegatesWhenUnlockedAndProtectsRealLogout() {
        runBlocking {
            var readOnly = true
            val delegate = RecordingTiebaWriteService()
            val service = SwitchableTiebaWriteService(
                isReadOnly = { readOnly },
                delegate = delegate,
            )
            val account = Account(
                uid = "1",
                name = "reader",
                displayName = "Reader",
                portrait = "tb.1.test",
                bduss = "bduss",
                stoken = "stoken",
                tbs = "test-tbs",
            )
            val forum = Forum(1L, "test", "test吧")

            service.activateSession(account)
            assertEquals(1, delegate.activateCalls)

            // 默认只读拒绝写入
            assertFailsWith<ContentSubmissionException.Unsupported> {
                service.setForumFollowed(account, forum, true)
            }
            assertEquals(0, delegate.followForumCalls)

            // 临时解锁后委托给上游原版实现
            readOnly = false
            service.setForumFollowed(account, forum, true)
            assertEquals(1, delegate.followForumCalls)

            // 只读上锁排空后，下次临时解锁应自动恢复会话准入
            readOnly = true
            service.drainForReadOnlyLock(account)
            assertEquals(1, delegate.drainCalls)
            readOnly = false
            service.resumeForTemporaryUnlock(account)
            assertEquals(2, delegate.activateCalls)

            // 若发生真实登出（invalidateAndDrain），后续即使临时解锁也绝不误激活已登出会话
            service.drainForReadOnlyLock(account)
            service.invalidateAndDrain(account)
            service.resumeForTemporaryUnlock(account)
            assertEquals(2, delegate.activateCalls)
        }
    }
}

private class RecordingTiebaWriteService : TiebaWriteService {
    var activateCalls = 0
    var drainCalls = 0
    var followForumCalls = 0

    override suspend fun activateSession(account: Account) {
        activateCalls += 1
    }

    override suspend fun invalidateAndDrain(account: Account) {
        drainCalls += 1
    }

    override suspend fun setUserFollowed(account: Account, user: UserSummary, followed: Boolean) = Unit

    override suspend fun setForumFollowed(account: Account, forum: Forum, followed: Boolean): dev.infinityf4p.tiebapure.core.model.ForumMembership {
        followForumCalls += 1
        return dev.infinityf4p.tiebapure.core.model.ForumMembership(forum.id, followed)
    }

    override suspend fun setPostLiked(
        account: Account,
        threadId: Long,
        postId: ULong,
        objectType: TiebaLikeObjectType,
        liked: Boolean,
    ) = Unit

    override suspend fun setThreadFavorite(account: Account, threadId: Long, postId: ULong, favorited: Boolean) = Unit

    override suspend fun signForum(account: Account, forum: Forum) =
        dev.infinityf4p.tiebapure.core.model.ForumSignResult(forum.id, forum.name, false, 1, 1, 1)

    override suspend fun updateOwnProfile(account: Account, request: UserProfileEditRequest) = Unit

    override suspend fun deleteOwnThread(account: Account, target: OwnThreadDeletionTarget) = Unit

    override suspend fun submitContent(account: Account, request: ContentSubmissionRequest) =
        dev.infinityf4p.tiebapure.core.model.ContentSubmissionReceipt(1L, 1uL)
}
