package io.github.acxxcxx.zecwear.ui

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.acxxcxx.zecwear.R
import io.github.acxxcxx.zecwear.UiState
import io.github.acxxcxx.zecwear.shared.WatchSettings
import io.github.acxxcxx.zecwear.shared.Zatoshi
import io.github.acxxcxx.zecwear.wallet.BalanceView

/** Total balance in large type, then what can be spent and what is still pending. */
@Composable
fun BalanceCard(balance: BalanceView?) {
    SectionCard(title = stringResource(R.string.balance_title)) {
        if (balance == null) {
            Text(stringResource(R.string.balance_unknown), color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@SectionCard
        }
        Text(
            text = stringResource(R.string.amount_taz, balance.total.toZecString()),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.SemiBold,
        )
        LabelValue(stringResource(R.string.balance_spendable), balance.spendable)
        LabelValue(stringResource(R.string.balance_pending), balance.pending)
    }
}

/** Sync progress, block heights, the last background sync and the "Sync now" button. */
@Composable
fun SyncCard(
    state: UiState.Watching,
    onSyncNow: () -> Unit,
) {
    SectionCard(title = stringResource(R.string.sync_title)) {
        Text(
            text = stringResource(R.string.sync_status, state.status.readable(), state.percent),
            style = MaterialTheme.typography.titleMedium,
        )
        LinearProgressIndicator(progress = { state.percent / FULL_PERCENT }, modifier = Modifier.fillMaxWidth())
        Muted(
            stringResource(
                R.string.sync_heights,
                state.scannedHeight?.toString() ?: "-",
                state.networkHeight?.toString() ?: "-",
            ),
        )
        Muted(stringResource(R.string.last_sync, state.lastSyncedAtMillis.asDateTime()))
        FilledTonalButton(onClick = onSyncNow) { Text(stringResource(R.string.sync_now)) }
    }
}

/** Which lightwalletd server the phone talks to, and what that server can learn. */
@Composable
fun ServerCard(server: String) {
    SectionCard(title = stringResource(R.string.server_title)) {
        Text(text = server, fontFamily = FontFamily.Monospace)
        Muted(stringResource(R.string.server_note))
    }
}

/**
 * Watch settings, which live on the phone: how long the watch shows a balance the user tapped to
 * see, and whether the "incoming payment" notification may show the amount (off by default).
 */
@Composable
fun WatchSettingsCard(
    settings: WatchSettings,
    onRevealSeconds: (Int) -> Unit,
    onShowAmount: (Boolean) -> Unit,
) {
    SectionCard(title = stringResource(R.string.watch_settings_title)) {
        Text(stringResource(R.string.reveal_label), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WatchSettings.REVEAL_CHOICES.forEach { seconds ->
                FilterChip(
                    selected = seconds == settings.revealSeconds,
                    onClick = { onRevealSeconds(seconds) },
                    label = { Text(stringResource(R.string.reveal_seconds, seconds)) },
                )
            }
        }
        Muted(stringResource(R.string.reveal_note))
        Row(
            modifier =
                Modifier.fillMaxWidth().toggleable(
                    settings.showAmountInNotification,
                    onValueChange = onShowAmount,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.notification_amount_label),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            // The row handles the tap, so the switch only shows the state.
            Switch(checked = settings.showAmountInNotification, onCheckedChange = null)
        }
        Muted(stringResource(R.string.notification_amount_note))
    }
}

/** The balance split by shielded and transparent pool. */
@Composable
fun PoolsCard(balance: BalanceView) {
    SectionCard(title = stringResource(R.string.pools_title)) {
        LabelValue("Orchard", balance.pools.orchard)
        LabelValue("Sapling", balance.pools.sapling)
        LabelValue("Ironwood", balance.pools.ironwood)
        LabelValue("Transparent", balance.pools.transparent)
    }
}

@Composable
private fun LabelValue(
    label: String,
    amount: Zatoshi,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.amount_taz, amount.toZecString()))
    }
}

@Composable
private fun Muted(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Long?.asDateTime(): String {
    val context = LocalContext.current
    return this?.let {
        DateUtils.formatDateTime(context, it, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)
    } ?: stringResource(R.string.last_sync_never)
}

/** "SYNCING" from the SDK becomes "Syncing". */
private fun String.readable(): String = lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

private const val FULL_PERCENT = 100f
