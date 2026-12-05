package io.github.acxxcxx.zecwear

import android.os.Bundle
import android.text.format.DateUtils
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.acxxcxx.zecwear.shared.Zatoshi
import io.github.acxxcxx.zecwear.wallet.BalanceView
import io.github.acxxcxx.zecwear.wallet.PoolTotals

class MainActivity : ComponentActivity() {
    private val viewModel: WalletViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The key and balances must not end up in screenshots or the recents preview.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val state by viewModel.state.collectAsStateWithLifecycle()
                    WalletScreen(state = state, onImport = viewModel::import, onSyncNow = viewModel::syncNow)
                }
            }
        }
    }
}

@Composable
private fun WalletScreen(
    state: UiState,
    onImport: (String, String) -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.app_title), style = MaterialTheme.typography.headlineSmall)
        when (state) {
            is UiState.Import -> ImportForm(state, onImport)
            UiState.Opening -> Text(stringResource(R.string.opening))
            is UiState.Watching -> Watching(state, onSyncNow)
            is UiState.Failed -> Text(stringResource(R.string.failed, state.reason))
        }
    }
}

@Composable
private fun ImportForm(
    state: UiState.Import,
    onImport: (String, String) -> Unit,
) {
    var key by rememberSaveable { mutableStateOf("") }
    var birthday by rememberSaveable { mutableStateOf("") }
    Text(stringResource(R.string.import_body), style = MaterialTheme.typography.bodyMedium)
    OutlinedTextField(
        value = key,
        onValueChange = { key = it },
        label = { Text(stringResource(R.string.import_key_label)) },
        // Password keyboards do not learn or suggest what is typed.
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = birthday,
        onValueChange = { birthday = it.filter(Char::isDigit) },
        label = { Text(stringResource(R.string.import_birthday_label, state.minBirthday)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    state.error?.let { Text(stringResource(it.message()), color = MaterialTheme.colorScheme.error) }
    Button(onClick = { onImport(key, birthday) }, enabled = !state.busy) {
        Text(stringResource(if (state.busy) R.string.import_busy else R.string.import_action))
    }
}

private fun ImportError.message(): Int =
    when (this) {
        ImportError.INVALID_KEY -> R.string.error_invalid_key
        ImportError.INVALID_BIRTHDAY -> R.string.error_invalid_birthday
        ImportError.IMPORT_FAILED -> R.string.error_import_failed
    }

@Composable
private fun Watching(
    state: UiState.Watching,
    onSyncNow: () -> Unit,
) {
    Text(stringResource(R.string.sync_status, state.status, state.percent))
    LinearProgressIndicator(progress = { state.percent / 100f }, modifier = Modifier.fillMaxWidth())
    Text(
        stringResource(
            R.string.sync_heights,
            state.scannedHeight?.toString() ?: "-",
            state.networkHeight?.toString() ?: "-",
        ),
    )
    LastSynced(state.lastSyncedAtMillis)
    Button(onClick = onSyncNow) { Text(stringResource(R.string.sync_now)) }
    state.balance?.let { BalanceDetails(it) } ?: Text(stringResource(R.string.balance_unknown))
}

@Composable
private fun LastSynced(millis: Long?) {
    val context = LocalContext.current
    val text =
        millis?.let {
            DateUtils.formatDateTime(context, it, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)
        } ?: stringResource(R.string.last_sync_never)
    Text(stringResource(R.string.last_sync, text))
}

@Composable
private fun BalanceDetails(balance: BalanceView) {
    Text(
        stringResource(R.string.balance_total, balance.total.toZecString()),
        style = MaterialTheme.typography.titleLarge,
    )
    Text(stringResource(R.string.balance_spendable, balance.spendable.toZecString()))
    Text(stringResource(R.string.balance_pending, balance.pending.toZecString()))
    Text(stringResource(R.string.pools_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.pool_line, "Orchard", balance.pools.orchard.value))
    Text(stringResource(R.string.pool_line, "Sapling", balance.pools.sapling.value))
    Text(stringResource(R.string.pool_line, "Ironwood", balance.pools.ironwood.value))
    Text(stringResource(R.string.pool_line, "Transparent", balance.pools.transparent.value))
}

@Preview
@Composable
private fun WatchingPreview() {
    val pools = PoolTotals(Zatoshi.ZERO, Zatoshi(225_000), Zatoshi(995_000), Zatoshi(100_000))
    MaterialTheme {
        WalletScreen(
            state =
                UiState.Watching(
                    "SYNCED",
                    100,
                    4_600_000,
                    4_600_000,
                    BalanceView(Zatoshi(1_320_000), Zatoshi.ZERO, pools),
                ),
            onImport = { _, _ -> },
            onSyncNow = {},
        )
    }
}
