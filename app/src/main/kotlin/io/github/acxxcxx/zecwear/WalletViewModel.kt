package io.github.acxxcxx.zecwear

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cash.z.ecc.android.sdk.CloseableSynchronizer
import io.github.acxxcxx.zecwear.sync.SyncWorker
import io.github.acxxcxx.zecwear.wallet.BalanceView
import io.github.acxxcxx.zecwear.wallet.ViewOnlyWallet
import io.github.acxxcxx.zecwear.wallet.toBalanceView
import io.github.acxxcxx.zecwear.watch.SummaryPublisher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the phone screen shows. */
sealed interface UiState {
    /** No account yet: ask for a viewing key. */
    data class Import(
        val minBirthday: Long,
        val busy: Boolean = false,
        val error: ImportError? = null,
    ) : UiState

    /** Opening an existing account. */
    data object Opening : UiState

    /** Following the chain with the imported account. */
    data class Watching(
        val status: String,
        val percent: Int,
        val scannedHeight: Long?,
        val networkHeight: Long?,
        val balance: BalanceView?,
        val lastSyncedAtMillis: Long? = null,
        val server: String = "",
    ) : UiState

    /** Opening or syncing failed. Carries only the error type, never key material. */
    data class Failed(
        val reason: String,
    ) : UiState
}

enum class ImportError { INVALID_KEY, INVALID_BIRTHDAY, IMPORT_FAILED }

class WalletViewModel(
    app: Application,
) : AndroidViewModel(app) {
    private val wallet = ViewOnlyWallet.get(app)
    private val synchronizer = MutableStateFlow<CloseableSynchronizer?>(null)
    private val fallback =
        MutableStateFlow<UiState>(
            if (wallet.isImported) UiState.Opening else UiState.Import(wallet.minBirthday),
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<UiState> =
        synchronizer
            .flatMapLatest { sync -> sync?.let(::watch) ?: fallback }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), fallback.value)

    init {
        if (wallet.isImported) {
            SyncWorker.schedule(app)
            viewModelScope.launch {
                wallet
                    .runCatching { acquire() }
                    .onSuccess(::hold)
                    .onFailure { fallback.value = UiState.Failed(it.javaClass.simpleName) }
            }
        }
    }

    /** Validates and imports a viewing key. The key text is not stored or logged here. */
    fun import(
        ufvk: String,
        birthdayText: String,
    ) {
        val birthday = birthdayText.trim().toLongOrNull()
        val key = ufvk.trim()
        val form = UiState.Import(wallet.minBirthday)
        if (birthday == null || birthday < wallet.minBirthday) {
            fallback.value = form.copy(error = ImportError.INVALID_BIRTHDAY)
            return
        }
        fallback.value = form.copy(busy = true)
        viewModelScope.launch {
            if (!wallet.runCatching { isValidKey(key) }.getOrDefault(false)) {
                fallback.value = form.copy(error = ImportError.INVALID_KEY)
                return@launch
            }
            wallet
                .runCatching {
                    import(key, birthday)
                    acquire()
                }.onSuccess {
                    hold(it)
                    SyncWorker.schedule(getApplication())
                }.onFailure { fallback.value = form.copy(error = ImportError.IMPORT_FAILED) }
        }
    }

    /** Asks the background sync to run now; it shares the synchronizer this screen holds. */
    fun syncNow() {
        SyncWorker.syncNow(getApplication())
    }

    override fun onCleared() {
        // viewModelScope is already cancelled here, so release outside it.
        if (synchronizer.value != null) wallet.releaseInBackground()
        super.onCleared()
    }

    /** Shows [sync] on screen and keeps the watch up to date while this screen holds it. */
    private fun hold(sync: CloseableSynchronizer) {
        synchronizer.value = sync
        viewModelScope.launch { SummaryPublisher.get(getApplication()).publishWhileSynced(sync) }
    }

    private fun watch(sync: CloseableSynchronizer) =
        combine(
            sync.status,
            sync.progress,
            sync.fullyScannedHeight,
            sync.networkHeight,
            sync.walletBalances,
        ) { status, progress, scanned, network, balances ->
            UiState.Watching(
                status = status.name,
                percent = progress.toPercentage(),
                scannedHeight = scanned?.value,
                networkHeight = network?.value,
                balance = balances?.values?.firstOrNull()?.toBalanceView(),
            )
        }.combine(wallet.lastSyncedAtMillis) { watching, lastSynced ->
            watching.copy(lastSyncedAtMillis = lastSynced, server = wallet.server)
        }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
