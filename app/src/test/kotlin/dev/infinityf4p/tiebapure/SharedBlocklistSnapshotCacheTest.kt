package dev.infinityf4p.tiebapure

import dev.infinityf4p.tiebapure.core.data.BlocklistEntity
import dev.infinityf4p.tiebapure.core.model.BlocklistEntryKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SharedBlocklistSnapshotCacheTest {
    @Test
    fun awaitsFirstEmissionAndReusesSnapshotUntilBlocklistChanges() = runTest {
        val source = MutableSharedFlow<List<BlocklistEntity>>(extraBufferCapacity = 4)
        val cache = SharedBlocklistSnapshotCache(source, backgroundScope)

        val firstLookup = async { cache.current() }
        runCurrent()
        assertFalse(firstLookup.isCompleted)

        assertTrue(
            source.tryEmit(
                listOf(
                    BlocklistEntity(
                        kind = BlocklistEntryKind.Keyword.name,
                        identity = "keyword:name:/ad\\d+/",
                        value = "/ad\\d+/",
                        numericId = null,
                        createdAtMilliseconds = 1L,
                    ),
                ),
            ),
        )
        runCurrent()

        val firstSnapshot = firstLookup.await()
        assertTrue(firstSnapshot.containsKeyword("AD123"))
        assertSame(firstSnapshot, cache.current())

        assertTrue(
            source.tryEmit(
                listOf(
                    BlocklistEntity(
                        kind = BlocklistEntryKind.Keyword.name,
                        identity = "keyword:name:spam",
                        value = "spam",
                        numericId = null,
                        createdAtMilliseconds = 2L,
                    ),
                ),
            ),
        )
        runCurrent()

        val updatedSnapshot = cache.current()
        assertNotSame(firstSnapshot, updatedSnapshot)
        assertFalse(updatedSnapshot.containsKeyword("AD123"))
        assertTrue(updatedSnapshot.containsKeyword("SPAM"))
    }
}
