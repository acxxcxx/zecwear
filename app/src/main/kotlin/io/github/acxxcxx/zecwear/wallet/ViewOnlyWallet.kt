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

/**
 * Opens the one view-only account this app watches.
 *
 * The viewing key is handed to the SDK once, on import, and is not kept anywhere else by
 * this class. The SDK stores the account in its own database in the app's no-backup storage.
 * Only the birthday height is remembered here, to reopen the wallet later.
 *
 * v0.1 runs on testnet only.
 */
class ViewOnlyWallet(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** True once an account was imported on this device. */
    val isImported: Boolean get() = prefs.contains(KEY_BIRTHDAY)

    /** Lowest birthday the network accepts. */
    val minBirthday: Long get() = NETWORK.saplingActivationHeight.value

    /** Returns true when [ufvk] is a unified full viewing key for this app's network. */
    suspend fun isValidKey(ufvk: String): Boolean =
        DerivationTool
            .getInstance()
            .describeUnifiedFullViewingKey(UnifiedFullViewingKey(ufvk), NETWORK) != null

    /**
     * Imports [ufvk] as a view-only account and starts syncing from [birthday].
     *
     * Call [isValidKey] first. If the import fails, the synchronizer is closed again.
     */
    suspend fun importAndOpen(
        ufvk: String,
        birthday: Long,
    ): CloseableSynchronizer {
        val height = BlockHeight.new(birthday)
        val synchronizer = open(height, WalletInitMode.RestoreWallet)
        runCatching {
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
        }.onFailure {
            synchronizer.close()
            throw it
        }
        prefs.edit { putLong(KEY_BIRTHDAY, birthday) }
        return synchronizer
    }

    /** Reopens the account imported earlier. */
    suspend fun reopen(): CloseableSynchronizer =
        open(BlockHeight.new(prefs.getLong(KEY_BIRTHDAY, minBirthday)), WalletInitMode.ExistingWallet)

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

    private companion object {
        const val PREFS_NAME = "zecwear_wallet"
        const val KEY_BIRTHDAY = "birthday"
        const val WALLET_ALIAS = "zecwear"
        const val ACCOUNT_NAME = "Watched account"
        const val TESTNET_PORT = 9067
        val NETWORK: ZcashNetwork = ZcashNetwork.Testnet
        val ENDPOINT = LightWalletEndpoint("lightwalletd.testnet.electriccoin.co", TESTNET_PORT, isSecure = true)
    }
}
