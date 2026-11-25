package dev.infinityf4p.tiebapure.core.network

import dev.infinityf4p.tiebapure.core.model.Account
import dev.infinityf4p.tiebapure.core.model.Forum
import dev.infinityf4p.tiebapure.core.model.TiebaLikeObjectType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlinx.coroutines.runBlocking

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
    fun allowsReadAndAuthenticationEndpoints() {
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.ThreadPage.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.Subposts.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.ForumPage.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.Personalized.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.SearchThread.url.encodedPath))
    }

    @Test
    fun readOnlyWriteServiceRejectsMutations() = runBlocking {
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
        service.activateSession(account)
        service.invalidateAndDrain(account)

        try {
            service.setPostLiked(account, 100L, 1uL, TiebaLikeObjectType.Thread, true)
            fail("Expected read-only write service to reject like mutation")
        } catch (_: ContentSubmissionException.Unsupported) {
            // Expected
        }

        try {
            service.signForum(account, Forum(1L, "test", "test吧"))
            fail("Expected read-only write service to reject forum sign")
        } catch (_: ContentSubmissionException.Unsupported) {
            // Expected
        }
    }
}
