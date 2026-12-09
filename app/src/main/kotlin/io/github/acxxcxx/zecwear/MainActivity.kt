package io.github.acxxcxx.zecwear

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.acxxcxx.zecwear.shared.WatchSettings
import io.github.acxxcxx.zecwear.shared.Zatoshi
import io.github.acxxcxx.zecwear.ui.BalanceCard
import io.github.acxxcxx.zecwear.ui.Pill
import io.github.acxxcxx.zecwear.ui.PoolsCard
import io.github.acxxcxx.zecwear.ui.RoadmapSection
import io.github.acxxcxx.zecwear.ui.SectionCard
import io.github.acxxcxx.zecwear.ui.ServerCard
import io.github.acxxcxx.zecwear.ui.SyncCard
import io.github.acxxcxx.zecwear.ui.WatchSettingsCard
import io.github.acxxcxx.zecwear.ui.ZecwearTheme
import io.github.acxxcxx.zecwear.wallet.BalanceView
import io.github.acxxcxx.zecwear.wallet.PoolTotals
import io.github.acxxcxx.zecwear.watch.WatchSettingsStore

class MainActivity : ComponentActivity() {
    private val viewModel: WalletViewModel by viewModels()
    private val settingsStore by lazy { WatchSettingsStore.get(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The key and balances must not end up in screenshots or the recents preview.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            ZecwearTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val state by viewModel.state.collectAsStateWithLifecycle()
                    val watchSettings by settingsStore.settings.collectAsStateWithLifecycle()
                    WalletScreen(
                        state = state,
                        watchSettings = watchSettings,
                        actions =
                            WalletActions(
                                onImport = viewModel::import,
                                onSyncNow = viewModel::syncNow,
                                onRevealSeconds = settingsStore::selectRevealSeconds,
                                onShowAmount = settingsStore::setShowAmountInNotification,
                            ),
                    )
                }
            }
        }
    }
}

/** What the user can do on the main screen. */
private class WalletActions(
    val onImport: (String, String) -> Unit,
    val onSyncNow: () -> Unit,
    val onRevealSeconds: (Int) -> Unit,
    val onShowAmount: (Boolean) -> Unit,
)

@Composable
private fun WalletScreen(
    state: UiState,
    watchSettings: WatchSettings,
    actions: WalletActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header()
        when (state) {
            is UiState.Import -> {
                ImportForm(state, actions.onImport)
            }

            UiState.Opening -> {
                Opening()
            }

            is UiState.Watching -> {
                Watching(state, actions.onSyncNow)
                WatchSettingsCard(watchSettings, actions.onRevealSeconds, actions.onShowAmount)
            }

            is UiState.Failed -> {
                SectionCard(title = stringResource(R.string.failed_title)) {
                    Text(stringResource(R.string.failed, state.reason), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        RoadmapSection()
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Pill(
            text = stringResource(R.string.testnet),
            container = MaterialTheme.colorScheme.tertiary,
            content = MaterialTheme.colorScheme.onTertiary,
        )
    }
}

@Composable
private fun Opening() {
    SectionCard(title = stringResource(R.string.sync_title)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(modifier = Modifier.padding(4.dp))
            Text(stringResource(R.string.opening))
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
    SectionCard(title = stringResource(R.string.import_title)) {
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
        Button(onClick = { onImport(key, birthday) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (state.busy) R.string.import_busy else R.string.import_action))
        }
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
    BalanceCard(state.balance)
    SyncCard(state, onSyncNow)
    ServerCard(state.server)
    state.balance?.let { PoolsCard(it) }
}

@Preview
@Composable
private fun WatchingPreview() {
    val pools = PoolTotals(Zatoshi.ZERO, Zatoshi(225_000), Zatoshi(995_000), Zatoshi(100_000))
    ZecwearTheme {
        WalletScreen(
            state =
                UiState.Watching(
                    status = "SYNCED",
                    percent = 100,
                    scannedHeight = 4_600_000,
                    networkHeight = 4_600_000,
                    balance = BalanceView(Zatoshi(1_320_000), Zatoshi.ZERO, pools),
                    server = "testnet.zec.rocks:443",
                ),
            watchSettings = WatchSettings(),
            actions = WalletActions(onImport = { _, _ -> }, onSyncNow = {}, onRevealSeconds = {}, onShowAmount = {}),
        )
    }
}
