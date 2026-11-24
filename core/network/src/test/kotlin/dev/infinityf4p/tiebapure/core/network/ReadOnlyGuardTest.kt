package dev.infinityf4p.tiebapure.core.network

import dev.infinityf4p.tiebapure.core.model.Account
import dev.infinityf4p.tiebapure.core.model.Forum
import dev.infinityf4p.tiebapure.core.model.TiebaLikeObjectType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ReadOnlyGuardTest {
    @Test
    fun `blocks all authenticated write endpoints and dynamic web write paths`() {
        val writeEndpoints = TiebaEndpoint.All.filter { it.access == EndpointAccess.AuthenticatedWrite }
        assertTrue(writeEndpoints.isNotEmpty())
        writeEndpoints.forEach { endpoint ->
            assertTrue(
                "Expected write path to be blocked: ${endpoint.url.encodedPath}",
                ReadOnlyNetworkInterceptor.isBlockedWritePath(endpoint.url.encodedPath),
            )
        }
        assertTrue(ReadOnlyNetworkInterceptor.isBlockedWritePath("/mo/q/apubpost"))
        assertTrue(ReadOnlyNetworkInterceptor.isBlockedWritePath("/mo/q/cooluploadpic"))
    }

    @Test
    fun `allows read and authentication endpoints`() {
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.ThreadPage.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.Subposts.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.ForumPage.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.Personalized.url.encodedPath))
        assertFalse(ReadOnlyNetworkInterceptor.isBlockedWritePath(TiebaEndpoint.SearchThread.url.encodedPath))
    }

    @Test
    fun `read only write service rejects mutations`() = runBlocking {
        val service = ReadOnlyTiebaWriteService()
        val account = Account(
            uid = "1",
            name = "reader",
            displayName = "Reader",
            portrait = "tb.1.test",
            bduss = "bduss",
            stoken = "stoken",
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
