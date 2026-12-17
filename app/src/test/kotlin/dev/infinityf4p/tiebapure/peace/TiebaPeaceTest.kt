package dev.infinityf4p.tiebapure.peace

import dev.infinityf4p.tiebapure.ExternalNavigationAction
import dev.infinityf4p.tiebapure.ExternalNavigationDestination
import dev.infinityf4p.tiebapure.ExternalNavigationInput
import dev.infinityf4p.tiebapure.core.model.Account
import dev.infinityf4p.tiebapure.core.model.BlocklistEntry
import dev.infinityf4p.tiebapure.core.model.BlocklistEntryKind
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionKind
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionReceipt
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionRequest
import dev.infinityf4p.tiebapure.core.model.ContentSubmissionTarget
import dev.infinityf4p.tiebapure.core.model.Forum
import dev.infinityf4p.tiebapure.core.model.ForumMembership
import dev.infinityf4p.tiebapure.core.model.ForumSignResult
import dev.infinityf4p.tiebapure.core.model.OwnThreadDeletionTarget
import dev.infinityf4p.tiebapure.core.model.TiebaBlocklistSnapshot
import dev.infinityf4p.tiebapure.core.model.TiebaLikeObjectType
import dev.infinityf4p.tiebapure.core.model.UserProfileEditRequest
import dev.infinityf4p.tiebapure.core.model.UserProfileSex
import dev.infinityf4p.tiebapure.core.model.UserSummary
import dev.infinityf4p.tiebapure.core.network.TiebaWriteService
import dev.infinityf4p.tiebapure.parseExternalNavigation
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TiebaPeaceTest {
    private val testAccount = Account(
        uid = "10001",
        name = "reader",
        displayName = "Reader",
        portrait = "tb.1.test",
        bduss = "bduss",
        stoken = "stoken",
        tbs = "tbs",
    )

    private val testForum = Forum(id = 1, name = "android", displayName = "android吧")
    private val testUser = UserSummary(id = 2, name = "u2", displayName = "U2", portrait = "")

    @Test
    fun peaceConfigPointsUpdatesExclusivelyToIndependentFork() {
        assertEquals("贴吧Peace", PeaceConfig.APP_NAME)
        assertEquals("io.github.ujigami27.tiebapeace", PeaceConfig.APPLICATION_ID)
        assertTrue(PeaceConfig.RELEASES_URL.contains("ujigami27-netizen/TiebaPure-Readonly"))
        assertTrue(PeaceConfig.RELEASES_API_URL.contains("ujigami27-netizen/TiebaPure-Readonly"))
        assertFalse(PeaceConfig.RELEASES_URL.contains("infinityf4p"))
        assertFalse(PeaceConfig.RELEASES_API_URL.contains("infinityf4p"))
        assertTrue(PeaceConfig.STRICT_READ_ONLY)
    }

    @Test
    fun readOnlyWriteServiceBlocksAllMutationsByDefaultAndLogsInMemory() = runTest {
        var activated = false
        var drained = false
        val fakeDelegate = recordingWriteService(
            onActivate = { activated = true },
            onDrain = { drained = true },
        )
        val policy = PeacePolicyController(nowMillis = { 10_000L })
        val guard = ReadOnlyTiebaWriteService(fakeDelegate, policy)

        guard.activateSession(testAccount)
        guard.invalidateAndDrain(testAccount)
        assertTrue(activated)
        assertTrue(drained)

        assertBlocked { guard.setUserFollowed(testAccount, testUser, true) }
        assertBlocked { guard.setForumFollowed(testAccount, testForum, true) }
        assertBlocked { guard.setPostLiked(testAccount, 100L, 1uL, TiebaLikeObjectType.Thread, true) }
        assertBlocked { guard.setThreadFavorite(testAccount, 100L, 1uL, true) }
        assertBlocked { guard.signForum(testAccount, testForum) }
        assertBlocked { guard.updateOwnProfile(testAccount, UserProfileEditRequest("n", "intro", UserProfileSex.Male)) }
        assertBlocked {
            guard.deleteOwnThread(
                testAccount,
                OwnThreadDeletionTarget(forumId = 1, forumName = "android", threadId = 100L, firstPostId = 1uL),
            )
        }
        assertBlocked {
            guard.submitContent(
                testAccount,
                ContentSubmissionRequest(
                    target = ContentSubmissionTarget(ContentSubmissionKind.NewThread, 1, "android"),
                    title = "t",
                    body = "b",
                ),
            )
        }
        assertEquals(8, policy.state.value.blockedEvents.size)
        policy.clearBlockedEvents()
        assertTrue(policy.state.value.blockedEvents.isEmpty())
    }

    @Test
    fun granularCurationTogglesAllowSelectedPersonalActionsWhileKeepingSocialOutputLocked() = runTest {
        val called = mutableListOf<String>()
        val fakeDelegate = recordingWriteService(onWrite = { called += it })
        val policy = PeacePolicyController()
        policy.setAllowFollows(true)
        policy.setAllowFavorites(true)
        policy.setAllowLikes(true)
        policy.setAllowForumSign(true)

        val guard = ReadOnlyTiebaWriteService(fakeDelegate, policy)
        guard.setUserFollowed(testAccount, testUser, true)
        guard.setForumFollowed(testAccount, testForum, true)
        guard.setPostLiked(testAccount, 100L, 1uL, TiebaLikeObjectType.Thread, true)
        guard.setThreadFavorite(testAccount, 100L, 1uL, true)
        guard.signForum(testAccount, testForum)

        assertEquals(listOf("followUser", "followForum", "like", "favorite", "sign"), called)

        // Social output MUST remain strictly blocked in Peace Mode even with all curation toggles enabled
        assertBlocked { guard.updateOwnProfile(testAccount, UserProfileEditRequest("n", "intro", UserProfileSex.Male)) }
        assertBlocked {
            guard.deleteOwnThread(
                testAccount,
                OwnThreadDeletionTarget(forumId = 1, forumName = "android", threadId = 100L, firstPostId = 1uL),
            )
        }
        assertBlocked {
            guard.submitContent(
                testAccount,
                ContentSubmissionRequest(
                    target = ContentSubmissionTarget(ContentSubmissionKind.ThreadReply, 1, "android", threadId = 100L),
                    body = "reply",
                ),
            )
        }
        assertFalse(policy.state.value.canShareExternally)
    }

    @Test
    fun favoritesLikesAndStopLossDeleteAreIndependentlyDecoupled() = runTest {
        val called = mutableListOf<String>()
        val fakeDelegate = recordingWriteService(onWrite = { called += it })
        val policy = PeacePolicyController()
        val guard = ReadOnlyTiebaWriteService(fakeDelegate, policy)

        assertEquals(PeaceActionCategory.StopLoss, PeaceWriteAction.DeleteThread.category)

        // Enabling private favorites must NOT unlock public likes or stop-loss delete
        policy.setAllowFavorites(true)
        guard.setThreadFavorite(testAccount, 100L, 1uL, true)
        assertBlocked { guard.setPostLiked(testAccount, 100L, 1uL, TiebaLikeObjectType.Thread, true) }
        assertBlocked {
            guard.deleteOwnThread(
                testAccount,
                OwnThreadDeletionTarget(forumId = 1, forumName = "android", threadId = 100L, firstPostId = 1uL),
            )
        }

        // Enabling stop-loss delete must allow deleting own old thread while keeping posting/replying/profile locked
        policy.setAllowDeleteOwnThread(true)
        guard.deleteOwnThread(
            testAccount,
            OwnThreadDeletionTarget(forumId = 1, forumName = "android", threadId = 100L, firstPostId = 1uL),
        )
        assertBlocked { guard.updateOwnProfile(testAccount, UserProfileEditRequest("n", "intro", UserProfileSex.Male)) }
        assertBlocked {
            guard.submitContent(
                testAccount,
                ContentSubmissionRequest(
                    target = ContentSubmissionTarget(ContentSubmissionKind.NewThread, 1, "android"),
                    title = "t",
                    body = "b",
                ),
            )
        }
        assertEquals(listOf("favorite", "deleteThread"), called)
    }

    @Test
    fun temporaryUnlockAutoRevertsOnExpiryAndNeverPersistsAcrossColdStart() = runTest {
        var clock = 1_000_000L
        val prefs = InMemoryPeacePolicyPreferences()
        val policy = PeacePolicyController(preferences = prefs, nowMillis = { clock })
        val called = mutableListOf<String>()
        val guard = ReadOnlyTiebaWriteService(recordingWriteService(onWrite = { called += it }), policy)

        policy.temporarilyUnlock(PeaceAutoRevertDuration.FifteenMinutes)
        assertFalse(policy.state.value.peaceModeEnabled)
        assertFalse(policy.state.value.canShareExternally)

        // Allowed while within 15-minute window
        guard.submitContent(
            testAccount,
            ContentSubmissionRequest(
                target = ContentSubmissionTarget(ContentSubmissionKind.NewThread, 1, "android"),
                title = "t",
                body = "b",
            ),
        )
        assertEquals(listOf("submit"), called)

        // Cold start with same persisted preferences MUST start locked again
        val coldStartPolicy = PeacePolicyController(preferences = prefs, nowMillis = { clock })
        assertTrue(coldStartPolicy.state.value.peaceModeEnabled)

        // Advancing clock past 15 minutes immediately auto-reverts before network call executes
        clock += 15 * 60_000L + 1L
        assertBlocked {
            guard.submitContent(
                testAccount,
                ContentSubmissionRequest(
                    target = ContentSubmissionTarget(ContentSubmissionKind.NewThread, 1, "android"),
                    title = "t2",
                    body = "b2",
                ),
            )
        }
        assertTrue(policy.state.value.peaceModeEnabled)
    }

    @Test
    fun blockedEventLogCapsAtFiftyInMemory() {
        val policy = PeacePolicyController(nowMillis = { 100L })
        repeat(65) { index ->
            policy.recordBlocked(PeaceWriteAction.ReplyContent, "event-$index")
        }
        assertEquals(PeacePolicyController.MAX_BLOCKED_EVENTS, policy.state.value.blockedEvents.size)
        assertEquals("event-64", policy.state.value.blockedEvents.first().detail)
    }

    @Test
    fun lockedActionCountReflectsLivePolicyAcrossStrictPartialAndUnlockStates() {
        val policy = PeacePolicyController()
        val total = PeaceWriteAction.entries.size
        assertEquals(total, policy.state.value.totalActionCount)
        assertEquals(total, policy.state.value.lockedActionCount)

        // Enabling follows unlocks both FollowUser and FollowForum (2 actions)
        policy.setAllowFollows(true)
        assertEquals(total - 2, policy.state.value.lockedActionCount)

        // Enabling favorites, sign, stop-loss delete, and likes unlocks 4 more actions
        policy.setAllowFavorites(true)
        policy.setAllowForumSign(true)
        policy.setAllowDeleteOwnThread(true)
        policy.setAllowLikes(true)
        // Social output (CreateThread, ReplyContent, EditProfile = 3 actions) remains locked
        assertEquals(3, policy.state.value.lockedActionCount)

        // Temporary unlock drops locked count to 0; relock restores exact partial count
        policy.temporarilyUnlock(PeaceAutoRevertDuration.FifteenMinutes)
        assertEquals(0, policy.state.value.lockedActionCount)
        policy.relockNow()
        assertEquals(3, policy.state.value.lockedActionCount)
    }

    @Test
    fun updateCheckerComparesPeaceVersionsAccurately() {
        assertTrue(PeaceUpdateChecker.isNewerVersion("v1.1.1-peace.2", "1.1.1-peace.1"))
        assertTrue(PeaceUpdateChecker.isNewerVersion("v1.2.0-peace.1", "1.1.1-peace.9"))
        assertFalse(PeaceUpdateChecker.isNewerVersion("v1.1.1-peace.1", "1.1.1-peace.1"))
        assertFalse(PeaceUpdateChecker.isNewerVersion("v1.1.0-peace.5", "1.1.1-peace.1"))
    }

    @Test
    fun updateCheckerParsesGitHubReleaseJson() {
        val checker = PeaceUpdateChecker(OkHttpClient())
        val payload = """
            {
              "tag_name": "v1.1.1-peace.2",
              "name": "贴吧Peace 1.1.1-peace.2",
              "body": "修复细节",
              "html_url": "https://github.com/ujigami27-netizen/TiebaPure-Readonly/releases/tag/v1.1.1-peace.2",
              "assets": [
                {
                  "name": "TiebaPeace-release.apk",
                  "browser_download_url": "https://github.com/ujigami27-netizen/TiebaPure-Readonly/releases/download/v1.1.1-peace.2/TiebaPeace-release.apk"
                }
              ]
            }
        """.trimIndent()
        val result = checker.parseReleaseResponse(payload, "1.1.1-peace.1")
        assertTrue(result is PeaceUpdateResult.UpdateAvailable)
        val available = result as PeaceUpdateResult.UpdateAvailable
        assertEquals("v1.1.1-peace.2", available.release.tagName)
        assertTrue(available.release.apkDownloadUrl!!.endsWith("TiebaPeace-release.apk"))

        val same = checker.parseReleaseResponse(payload, "1.1.1-peace.2")
        assertTrue(same is PeaceUpdateResult.UpToDate)
    }

    @Test
    fun linkSanitizerStripsTrackingParametersAndPreservesContentParams() {
        val raw = "https://tieba.baidu.com/p/123456?pn=2&utm_source=wechat&share_from=app&pid=999&spm=a1.b2"
        assertEquals(
            "https://tieba.baidu.com/p/123456?pn=2&pid=999",
            PeaceLinkSanitizer.sanitize(raw),
        )
        val onlyTrackers = "https://example.com/article?utm_medium=social&fbclid=xyz"
        assertEquals("https://example.com/article", PeaceLinkSanitizer.sanitize(onlyTrackers))
    }

    @Test
    fun deepLinksSupportTiebaPeaceScheme() {
        assertEquals(
            ExternalNavigationDestination.Thread(987654L),
            parseExternalNavigation(ExternalNavigationInput(ExternalNavigationAction.View, "tiebapeace://thread/987654")),
        )
        assertEquals(
            ExternalNavigationDestination.Forum("android"),
            parseExternalNavigation(ExternalNavigationInput(ExternalNavigationAction.View, "tiebapeace://forum/android")),
        )
    }

    @Test
    fun regexBlocklistMatchesCaseInsensitivelyAndHandlesInvalidRegexSafely() {
        val snapshot = TiebaBlocklistSnapshot.from(
            listOf(
                BlocklistEntry(BlocklistEntryKind.Keyword, "/广告|代练/"),
                BlocklistEntry(BlocklistEntryKind.Keyword, "/[unclosed/"),
                BlocklistEntry(BlocklistEntryKind.Keyword, "普通词"),
            ),
        )
        assertTrue(snapshot.containsKeyword("这是一个广告贴"))
        assertTrue(snapshot.containsKeyword("专业代练上分"))
        assertTrue(snapshot.containsKeyword("包含普通词的内容"))
        assertTrue(snapshot.containsKeyword("literal /[unclosed/ text"))
        assertFalse(snapshot.containsKeyword("正常讨论帖"))
    }

    private fun recordingWriteService(
        onActivate: () -> Unit = {},
        onDrain: () -> Unit = {},
        onWrite: (String) -> Unit = { error("must not call: $it") },
    ): TiebaWriteService = object : TiebaWriteService {
        override suspend fun activateSession(account: Account) = onActivate()
        override suspend fun invalidateAndDrain(account: Account) = onDrain()
        override suspend fun setUserFollowed(account: Account, user: UserSummary, followed: Boolean) = onWrite("followUser")
        override suspend fun setForumFollowed(account: Account, forum: Forum, followed: Boolean): ForumMembership {
            onWrite("followForum")
            return ForumMembership(forumId = forum.id, isFollowed = followed)
        }
        override suspend fun setPostLiked(account: Account, threadId: Long, postId: ULong, objectType: TiebaLikeObjectType, liked: Boolean) =
            onWrite("like")
        override suspend fun setThreadFavorite(account: Account, threadId: Long, postId: ULong, favorited: Boolean) =
            onWrite("favorite")
        override suspend fun signForum(account: Account, forum: Forum): ForumSignResult {
            onWrite("sign")
            return ForumSignResult(forumId = forum.id, forumName = forum.name, wasAlreadySigned = false, bonusPoints = 2, continuousDays = 1, rank = 1)
        }
        override suspend fun updateOwnProfile(account: Account, request: UserProfileEditRequest) = onWrite("editProfile")
        override suspend fun deleteOwnThread(account: Account, target: OwnThreadDeletionTarget) = onWrite("deleteThread")
        override suspend fun submitContent(account: Account, request: ContentSubmissionRequest): ContentSubmissionReceipt {
            onWrite("submit")
            return ContentSubmissionReceipt(threadId = 123L, postId = 456uL)
        }
    }

    private suspend fun assertBlocked(block: suspend () -> Any?) {
        var threw = false
        try {
            block()
        } catch (_: PeaceReadOnlyBlockedException) {
            threw = true
        }
        assertTrue("Expected PeaceReadOnlyBlockedException", threw)
    }
}
