package io.github.acxxcxx.zecwear.wallet

import android.content.Context
import androidx.core.content.edit
import cash.z.ecc.android.sdk.CloseableSynchronizer
import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.WalletInitMode
import cash.z.ecc.android.sdk.model.AccountImportSetup
import cash.z.ecc.android.sdk.model.AccountPurpose
import cash.z.ecc.android.sdk.model.BlockHeight
import cash.z.ecc.android.sdk.model.UnifiedFullViewingKey
import cash.z.ecc.android.sdk.model.ZcashNetwork
import cash.z.ecc.android.sdk.tool.DerivationTool
import co.electriccoin.lightwallet.client.model.LightWalletEndpoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The one view-only account this app watches, shared by the screen and the background sync.
 *
 * The viewing key is handed to the SDK once, on import, and is not kept anywhere else by
 * this class. The SDK stores the account in its own database in the app's no-backup storage,
 * which backups and device transfers exclude. Only the birthday height and the time of the
 * last completed sync are remembered here.
 *
 * v0.1 runs on testnet only.
 */
class ViewOnlyWallet private constructor(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val shared = RefCounted { open(birthday(), WalletInitMode.ExistingWallet) }

    /** Outlives screens, so a screen that goes away can still give its synchronizer back. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lastSynced = MutableStateFlow(prefs.getLong(KEY_LAST_SYNCED_AT, 0L).takeIf { it > 0L })

    /** True once an account was imported on this device. */
    val isImported: Boolean get() = prefs.contains(KEY_BIRTHDAY)

    /** Lowest birthday the network accepts. */
    val minBirthday: Long get() = NETWORK.saplingActivationHeight.value

    /**
     * The lightwalletd server this app syncs through, as host:port. That server can see when this
     * phone syncs, so the screen names it.
     */
    val server: String get() = "${ENDPOINT.host}:${ENDPOINT.port}"

    /** Wall-clock time of the last background sync that reached the chain tip, or null if none yet. */
    val lastSyncedAtMillis: StateFlow<Long?> = lastSynced.asStateFlow()

    /** Returns true when [ufvk] is a unified full viewing key for this app's network. */
    suspend fun isValidKey(ufvk: String): Boolean =
        DerivationTool
            .getInstance()
            .describeUnifiedFullViewingKey(UnifiedFullViewingKey(ufvk), NETWORK) != null

    /**
     * Imports [ufvk] as a view-only account that starts at [birthday].
     *
     * Call [isValidKey] first. Afterwards use [acquire] or [use] to follow the chain.
     */
    suspend fun import(
        ufvk: String,
        birthday: Long,
    ) {
        val height = BlockHeight.new(birthday)
        open(height, WalletInitMode.RestoreWallet).use { synchronizer ->
            if (synchronizer.getAccounts().isEmpty()) {
                synchronizer.importAccountByUfvk(
                    AccountImportSetup(
                        accountName = ACCOUNT_NAME,
                        keySource = null,
                        purpose = AccountPurpose.ViewOnly,
                        ufvk = UnifiedFullViewingKey(ufvk),
                        birthday = height,
                    ),
                )
            }
        }
        prefs.edit { putLong(KEY_BIRTHDAY, birthday) }
    }

    /** Returns the shared synchronizer, which keeps syncing until every user has called [release]. */
    suspend fun acquire(): CloseableSynchronizer = shared.acquire()

    /** Gives back one [acquire]. */
    suspend fun release() = shared.release()

    /** Like [release], for callers whose own coroutine scope is already gone. */
    fun releaseInBackground() {
        scope.launch { release() }
    }

    /** Runs [block] with the shared synchronizer and releases it afterwards. */
    suspend fun <R> use(block: suspend (CloseableSynchronizer) -> R): R = shared.use(block)

    /** Records that a sync reached the chain tip at [nowMillis]. */
    fun recordSynced(nowMillis: Long) {
        prefs.edit { putLong(KEY_LAST_SYNCED_AT, nowMillis) }
        lastSynced.value = nowMillis
    }

    private fun birthday(): BlockHeight = BlockHeight.new(prefs.getLong(KEY_BIRTHDAY, minBirthday))

    private suspend fun open(
        birthday: BlockHeight,
        mode: WalletInitMode,
    ): CloseableSynchronizer =
        Synchronizer.new(
            alias = WALLET_ALIAS,
            birthday = birthday,
            context = appContext,
            lightWalletEndpoint = ENDPOINT,
            setup = null,
            walletInitMode = mode,
            zcashNetwork = NETWORK,
            isTorEnabled = false,
            isExchangeRateEnabled = false,
        )

    companion object {
        private const val PREFS_NAME = "zecwear_wallet"
        private const val KEY_BIRTHDAY = "birthday"
        private const val KEY_LAST_SYNCED_AT = "last_synced_at"
        private const val WALLET_ALIAS = "zecwear"
        private const val ACCOUNT_NAME = "Watched account"
        private const val TESTNET_PORT = 443
        private val NETWORK: ZcashNetwork = ZcashNetwork.Testnet
        private val ENDPOINT = LightWalletEndpoint("testnet.zec.rocks", TESTNET_PORT, isSecure = true)

        @Volatile
        private var instance: ViewOnlyWallet? = null

        /** The process-wide wallet. There must be only one, because the SDK allows one synchronizer. */
        fun get(context: Context): ViewOnlyWallet =
            instance ?: synchronized(this) {
                instance ?: ViewOnlyWallet(context).also { instance = it }
            }
    }
}

/** Suspends until this synchronizer has scanned up to the chain tip. */
suspend fun Synchronizer.awaitSynced() {
    combine(status, progress) { status, progress ->
        status == Synchronizer.Status.SYNCED && progress.toPercentage() == FULL_PERCENT
    }.first { it }
}

private const val FULL_PERCENT = 100
