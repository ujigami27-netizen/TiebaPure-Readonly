package dev.infinityf4p.tiebapure

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TemporaryWriteAccessControllerTest {
    @Test
    fun defaultsToReadOnlyAndAutomaticallyRelocksWhenDurationExpires() = runTest(StandardTestDispatcher()) {
        var now = 1_000L
        var unlockCount = 0
        var relockCount = 0
        val controller = TemporaryWriteAccessController(
            scope = backgroundScope,
            monotonicClockMillis = { now },
            onUnlocked = { unlockCount += 1 },
            onRelocked = { relockCount += 1 },
        )

        assertTrue(controller.isReadOnlyNow)
        assertTrue(controller.state.value.isReadOnly)
        assertEquals(0, controller.state.value.remainingSeconds)

        controller.unlockTemporarily(durationMillis = 3_000L)
        assertFalse(controller.isReadOnlyNow)
        assertFalse(controller.state.value.isReadOnly)
        assertEquals(3, controller.state.value.remainingSeconds)

        runCurrent()
        assertEquals(1, unlockCount)

        now += 1_000L
        advanceTimeBy(1_000L)
        runCurrent()
        assertFalse(controller.state.value.isReadOnly)
        assertEquals(2, controller.state.value.remainingSeconds)

        now += 2_000L
        advanceTimeBy(2_000L)
        runCurrent()
        assertTrue(controller.isReadOnlyNow)
        assertTrue(controller.state.value.isReadOnly)
        assertEquals(0, controller.state.value.remainingSeconds)
        assertEquals(1, relockCount)
    }

    @Test
    fun synchronousClockGuardRelocksImmediatelyEvenIfCountdownCoroutineIsDelayed() = runTest(StandardTestDispatcher()) {
        var now = 5_000L
        var relockCount = 0
        val controller = TemporaryWriteAccessController(
            scope = backgroundScope,
            monotonicClockMillis = { now },
            onRelocked = { relockCount += 1 },
        )

        controller.unlockTemporarily(durationMillis = 2_000L)
        assertFalse(controller.isReadOnlyNow)

        // 模拟 Doze 休眠导致协程未推进，但单调时钟已越过截止时间
        now += 2_500L
        assertTrue(controller.isReadOnlyNow)
        assertTrue(controller.state.value.isReadOnly)
        runCurrent()
        assertEquals(1, relockCount)

        // 重复手动上锁保持幂等
        controller.restoreReadOnly()
        runCurrent()
        assertEquals(1, relockCount)
    }
}
