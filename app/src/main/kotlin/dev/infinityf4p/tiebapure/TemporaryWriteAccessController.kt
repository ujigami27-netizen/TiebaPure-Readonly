package dev.infinityf4p.tiebapure

import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ReadOnlyModeState(
    val isReadOnly: Boolean = true,
    val remainingSeconds: Int = 0,
)

/**
 * 纯内存态可逆只读保护控制器：
 * - 默认始终处于只读保护（绝不持久化到磁盘），重启应用 100% 自动恢复只读；
 * - 支持在设置深处临时解除只读保护（默认 15 分钟），使用单调时钟倒计时，到期或手动点击即自动锁回；
 * - 底层网络/服务层通过 [isReadOnlyNow] 同步读取并附带单调时钟兜底校验，即使协程受系统休眠延迟也绝不超时放行。
 */
class TemporaryWriteAccessController(
    private val scope: CoroutineScope,
    private val monotonicClockMillis: () -> Long = SystemClock::elapsedRealtime,
    private val onUnlocked: suspend () -> Unit = {},
    private val onRelocked: suspend () -> Unit = {},
) {
    private val stateLock = Any()
    private val callbackMutex = Mutex()
    private val mutableState = MutableStateFlow(ReadOnlyModeState())
    val state: StateFlow<ReadOnlyModeState> = mutableState.asStateFlow()

    @Volatile
    private var unlockDeadlineMillis: Long = 0L
    private var countdownJob: Job? = null

    /**
     * 供网络层与服务层实时校验。若单调时钟已越过截止时间，立即判定为只读并触发异步锁回。
     */
    val isReadOnlyNow: Boolean
        get() {
            val deadline = unlockDeadlineMillis
            if (deadline <= 0L) return true
            if (monotonicClockMillis() >= deadline) {
                restoreReadOnly()
                return true
            }
            return false
        }

    fun unlockTemporarily(durationMillis: Long = DEFAULT_UNLOCK_DURATION_MILLIS) {
        require(durationMillis > 0L) { "durationMillis must be positive" }
        val now = monotonicClockMillis()
        val deadline = now + durationMillis
        val initialSeconds = remainingSecondsFor(deadline - now)
        synchronized(stateLock) {
            countdownJob?.cancel()
            unlockDeadlineMillis = deadline
            mutableState.value = ReadOnlyModeState(
                isReadOnly = false,
                remainingSeconds = initialSeconds,
            )
            countdownJob = scope.launch {
                runCallbackSafely {
                    if (!isReadOnlyNow) onUnlocked()
                }
                while (true) {
                    val remainingMillis = deadline - monotonicClockMillis()
                    if (remainingMillis <= 0L) {
                        restoreReadOnly()
                        break
                    }
                    mutableState.value = ReadOnlyModeState(
                        isReadOnly = false,
                        remainingSeconds = remainingSecondsFor(remainingMillis),
                    )
                    delay(minOf(TICK_INTERVAL_MILLIS, remainingMillis))
                }
            }
        }
    }

    fun restoreReadOnly() {
        val shouldNotify = synchronized(stateLock) {
            val wasUnlocked = unlockDeadlineMillis > 0L || !mutableState.value.isReadOnly
            countdownJob?.cancel()
            countdownJob = null
            unlockDeadlineMillis = 0L
            mutableState.value = ReadOnlyModeState(isReadOnly = true, remainingSeconds = 0)
            wasUnlocked
        }
        if (shouldNotify) {
            scope.launch {
                runCallbackSafely {
                    if (isReadOnlyNow) onRelocked()
                }
            }
        }
    }

    private suspend fun runCallbackSafely(action: suspend () -> Unit) {
        try {
            callbackMutex.withLock {
                action()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            // 保护状态切换本身不因外部回调异常中断
        }
    }

    companion object {
        const val DEFAULT_UNLOCK_MINUTES = 15
        const val DEFAULT_UNLOCK_DURATION_MILLIS = DEFAULT_UNLOCK_MINUTES * 60L * 1_000L
        private const val TICK_INTERVAL_MILLIS = 1_000L

        private fun remainingSecondsFor(remainingMillis: Long): Int =
            ((remainingMillis + 999L) / 1_000L).toInt().coerceAtLeast(1)
    }
}
