package io.github.acxxcxx.zecwear.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import io.github.acxxcxx.zecwear.shared.WalletNetwork
import io.github.acxxcxx.zecwear.shared.WalletSummary

class WearActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val summary = SummaryStore.get(this).summary
        setContent {
            MaterialTheme {
                var refresh by rememberSaveable { mutableStateOf<RefreshResult?>(null) }
                val onRefresh = { RefreshRequester.request(this) { refresh = it } }
                val current = summary.value
                if (current == null) {
                    WaitingScreen(refresh, onRefresh)
                } else {
                    SummaryScreen(current, refresh, onRefresh)
                }
            }
        }
    }
}

@Composable
private fun WaitingScreen(
    refresh: RefreshResult?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.waiting_for_phone), textAlign = TextAlign.Center)
        RefreshButton(refresh, onRefresh)
    }
}

@Composable
private fun RefreshButton(
    refresh: RefreshResult?,
    onRefresh: () -> Unit,
) {
    Button(onClick = onRefresh) {
        Text(
            stringResource(
                when (refresh) {
                    null -> R.string.refresh
                    RefreshResult.SENT -> R.string.refresh_sent
                    RefreshResult.NO_PHONE -> R.string.refresh_no_phone
                    RefreshResult.FAILED -> R.string.refresh_failed
                },
            ),
        )
    }
}

/** Shows the cached summary. The balance stays hidden until tapped, and hides again on the next tap. */
@Composable
private fun SummaryScreen(
    summary: WalletSummary,
    refresh: RefreshResult?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxSize().clickable { revealed = !revealed },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val unit = if (summary.network == WalletNetwork.MAINNET) "ZEC" else "TAZ"
        Text(
            text =
                if (revealed) {
                    "${summary.spendable.toZecString()} $unit"
                } else {
                    stringResource(R.string.tap_to_show)
                },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (revealed && summary.pending.value > 0L) {
            Text(stringResource(R.string.pending_amount, summary.pending.toZecString(), unit))
        }
        Text(
            text = stringResource(R.string.synced_height, summary.syncHeight, summary.networkHeight),
            style = MaterialTheme.typography.bodySmall,
        )
        RefreshButton(refresh, onRefresh)
    }
}
