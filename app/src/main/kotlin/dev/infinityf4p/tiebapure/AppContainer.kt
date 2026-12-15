package dev.infinityf4p.tiebapure

import android.content.Context
import android.os.Build
import dev.infinityf4p.tiebapure.core.data.AccountCredentialVault
import dev.infinityf4p.tiebapure.core.data.AppSettingsStore
import dev.infinityf4p.tiebapure.core.data.NetworkAccountMutationRepository
import dev.infinityf4p.tiebapure.core.data.NetworkAccountRepository
import dev.infinityf4p.tiebapure.core.data.NetworkAuthenticationRepository
import dev.infinityf4p.tiebapure.core.data.TiebaPureDatabase
import dev.infinityf4p.tiebapure.core.data.TiebaRepositories
import dev.infinityf4p.tiebapure.core.model.Account
import dev.infinityf4p.tiebapure.core.model.ReaderFontFamily
import dev.infinityf4p.tiebapure.core.model.UserProfile
import dev.infinityf4p.tiebapure.core.network.DefaultTiebaAccountService
import dev.infinityf4p.tiebapure.core.network.DefaultTiebaReadService
import dev.infinityf4p.tiebapure.core.network.DefaultTiebaWriteService
import dev.infinityf4p.tiebapure.core.network.SwitchableTiebaWriteService
import dev.infinityf4p.tiebapure.core.network.TiebaDeviceProfile
import dev.infinityf4p.tiebapure.core.network.TiebaHttpClientFactory
import dev.infinityf4p.tiebapure.core.network.TiebaRequestBuilder
import dev.infinityf4p.tiebapure.core.network.TiebaTransport
import dev.infinityf4p.tiebapure.feature.account.clearBaiduWebSession
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val credentialVault = AccountCredentialVault(appContext)
    val settings = AppSettingsStore(appContext)
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val currentSettings = settings.values.stateIn(
        scope = applicationScope,
        started = SharingStarted.Eagerly,
        initialValue = dev.infinityf4p.tiebapure.core.data.AppSettings(),
    )
    val database = TiebaPureDatabase.getInstance(appContext)
    val readerFonts = AppReaderFontStore(appContext)
    private val blocklistSnapshotCache = SharedBlocklistSnapshotCache(
        blocklistEntities = database.blocklistDao().observeAll(),
        scope = applicationScope,
    )

    val readOnlyController: TemporaryWriteAccessController = TemporaryWriteAccessController(
        scope = applicationScope,
        onUnlocked = {
            account.value?.let { writeService.resumeForTemporaryUnlock(it) }
        },
        onRelocked = {
            account.value?.let { writeService.drainForReadOnlyLock(it) }
        },
    )

    private val requestBuilder = TiebaRequestBuilder(deviceProfile(appContext))
    private val transport = TiebaTransport(TiebaHttpClientFactory.create(isReadOnly = readOnlyController::isReadOnlyNow))
    private val readService = DefaultTiebaReadService(
        transport = transport,
        requestBuilder = requestBuilder,
    )
    private val accountService = DefaultTiebaAccountService(transport, requestBuilder)
    private val writeService = SwitchableTiebaWriteService(
        isReadOnly = readOnlyController::isReadOnlyNow,
        delegate = DefaultTiebaWriteService(transport, accountService, requestBuilder),
    )
    private val accountSessions = AppAccountSessionController(
        initialState = credentialVault.load(),
        saveState = credentialVault::save,
        clearState = credentialVault::clear,
        activateSession = writeService::activateSession,
        invalidateAndDrain = writeService::invalidateAndDrain,
    )
    val account: StateFlow<Account?> = accountSessions.account
    val accounts: StateFlow<List<Account>> = accountSessions.accounts
    val sessionExpiration = SessionExpirationCoordinator(
        currentAccount = { account.value },
        logOut = ::removeCurrentAccount,
    )
    val authenticationRepository = NetworkAuthenticationRepository(accountService)
    val accountRepository = NetworkAccountRepository(accountService)
        .monitorSessions(sessionExpiration::report)
    val mutationRepository = NetworkAccountMutationRepository(writeService)
        .monitorSessions(sessionExpiration::report)
    val repositories = TiebaRepositories.network(readService)
        .monitorSessions(sessionExpiration::report)
    val savedThreadMedia = AppSavedThreadMediaStore(appContext)
    val savedThreads = AppSavedThreadRepository(
        database = database,
        repositories = repositories,
        account = { account.value },
        mediaStore = savedThreadMedia,
        context = appContext,
    )
    val featureRepositories = AppFeatureRepositories(
        repositories = repositories,
        database = database,
        account = { account.value },
        accountRepository = accountRepository,
        mutationRepository = mutationRepository,
        settings = { currentSettings.value },
        applicationScope = applicationScope,
        blocklistCache = blocklistSnapshotCache,
    )
    val accountFeatures = AppAccountFeatureRepositories(
        account = account,
        accounts = accounts,
        saveAccount = ::replaceAccount,
        clearAccount = ::logOut,
        activateSavedAccount = ::switchAccount,
        removeSavedAccount = ::removeAccount,
        database = database,
        repositories = repositories,
        authenticationRepository = authenticationRepository,
        accountRepository = accountRepository,
        mutationRepository = mutationRepository,
        blocklistCache = blocklistSnapshotCache,
    )
    val settingsRepository = AppSettingsRepository(settings, database, readerFonts)
    val settingsAccountActions = AppSettingsAccountActions(
        account = account,
        accountRepository = accountRepository,
        mutationRepository = mutationRepository,
        onLogout = ::removeCurrentAccount,
        automaticSignStore = AutomaticSignStore(appContext),
    )
    // 延迟按需初始化原版草稿/发帖仓库：默认纯只读冷启动零开销，临时解锁时 100% 复用原版可靠实现
    val composerRepository: AppComposerRepository by lazy {
        AppComposerRepository(
            account,
            database,
            mutationRepository,
            AppDraftFileStore(appContext),
            submissionAllowed = { kind ->
                val current = currentSettings.value
                !readOnlyController.isReadOnlyNow &&
                    contentSubmissionEnabled(kind, current.postingEnabled, current.replyingEnabled)
            },
        )
    }
    var profilePendingEdit: UserProfile? = null
        private set

    init {
        applicationScope.launch {
            readerFonts.load()
            val persisted = settings.values.first()
            val selected = persisted.reading.fontFamily
            if (selected.importedId != null && readerFonts.entries.value.none { it.id == selected.importedId }) {
                settings.setReadingPreferences(persisted.reading.copy(fontFamily = ReaderFontFamily.System))
            }
        }
        // 纯只读版本不启用草稿箱与自动签到，避免冷启动扫描草稿存储
        applicationScope.launch { savedThreads.repairStorage() }
    }

    fun stageProfileEdit(profile: UserProfile?) {
        profilePendingEdit = profile
    }

    private suspend fun replaceAccount(expectedCurrent: Account?, value: Account) {
        if (accountSessions.addOrReplace(value, expectedCurrent)) resetSessionState()
    }

    suspend fun logOut() {
        account.value?.let { removeCurrentAccount(it) }
    }

    suspend fun switchAccount(accountId: String) {
        if (accountSessions.switchTo(accountId)) resetSessionState()
    }

    suspend fun removeAccount(accountId: String) {
        val sessionChanged = accountSessions.remove(accountId)
        if (sessionChanged) {
            resetSessionState()
            clearBaiduWebSession()
        }
    }

    private suspend fun removeCurrentAccount(expected: Account) {
        if (accountSessions.removeCurrent(expected)) {
            resetSessionState()
            clearBaiduWebSession()
        }
    }

    private fun resetSessionState() {
        profilePendingEdit = null
        featureRepositories.clearSessionCaches()
        sessionExpiration.dismissNotice()
    }

    private fun deviceProfile(context: Context): TiebaDeviceProfile {
        val preferences = context.getSharedPreferences("installation", Context.MODE_PRIVATE)
        val clientId = preferences.getString(CLIENT_ID_KEY, null)
            ?.takeIf(String::isNotBlank)
            ?: UUID.randomUUID().toString().also {
                check(preferences.edit().putString(CLIENT_ID_KEY, it).commit())
            }
        val metrics = context.resources.displayMetrics
        return TiebaDeviceProfile(
            clientId = clientId,
            osVersion = Build.VERSION.RELEASE,
            model = Build.MODEL.ifBlank { "Android" },
            brand = Build.BRAND.ifBlank { "Android" },
            screenWidthPixels = metrics.widthPixels.coerceAtLeast(1),
            screenHeightPixels = metrics.heightPixels.coerceAtLeast(1),
            screenDensity = metrics.density.toDouble().coerceAtLeast(0.1),
        )
    }

    private companion object {
        const val CLIENT_ID_KEY = "tieba_client_id_v1"
    }
}
