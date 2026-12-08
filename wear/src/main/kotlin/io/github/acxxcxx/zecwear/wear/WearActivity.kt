package io.github.acxxcxx.zecwear.wear

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import io.github.acxxcxx.zecwear.shared.WalletNetwork
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.wear.theme.RingEmblem
import io.github.acxxcxx.zecwear.wear.theme.ThemePalette
import io.github.acxxcxx.zecwear.wear.theme.ThemeStore
import io.github.acxxcxx.zecwear.wear.theme.WatchTheme
import io.github.acxxcxx.zecwear.wear.tile.requestTileUpdate
import kotlinx.coroutines.delay

class WearActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) askForNotifications()
        val summary = SummaryStore.get(this).summary
        val themes = ThemeStore.get(this)
        val settings = WatchSettingsStore.get(this).settings
        setContent {
            MaterialTheme {
                var refresh by rememberSaveable { mutableStateOf<RefreshResult?>(null) }
                // Show the outcome briefly, then go back to "Refresh" so the button stays usable.
                LaunchedEffect(refresh) {
                    if (refresh != null) {
                        delay(REFRESH_RESULT_MILLIS)
                        refresh = null
                    }
                }
                val theme = themes.theme.value
                ThemedFace(
                    theme = theme,
                    summary = summary.value,
                    revealSeconds = settings.value.revealSeconds,
                    refresh = refresh,
                    actions =
                        FaceActions(
                            onRefresh = { RefreshRequester.request(this) { refresh = it } },
                            onNextTheme = {
                                themes.select(theme.next())
                                requestTileUpdate(this)
                            },
                        ),
                )
            }
        }
    }

    /** The "incoming payment" notification needs this on Android 13 and later. */
    private fun askForNotifications() {
        val needed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        if (needed &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            // The answer needs no callback: the notifier checks the permission each time.
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NOTIFICATION_REQUEST)
        }
    }
}

/** What the user can do on the watch screen besides revealing the balance. */
private class FaceActions(
    val onRefresh: () -> Unit,
    val onNextTheme: () -> Unit,
)

/** The whole watch face: theme background, faint Z emblem, and the summary or a waiting message. */
@Composable
private fun ThemedFace(
    theme: WatchTheme,
    summary: WalletSummary?,
    revealSeconds: Int,
    refresh: RefreshResult?,
    actions: FaceActions,
) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    // A shown balance hides again by itself after the time set on the phone.
    LaunchedEffect(revealed, revealSeconds) {
        if (revealed) {
            delay(revealSeconds * MILLIS_PER_SEC)
            revealed = false
        }
    }
    val colors = theme.palette.resolve()
    Box(
        modifier = Modifier.fillMaxSize().background(colors.background),
        contentAlignment = Alignment.Center,
    ) {
        RingEmblem(colors.emblem, Modifier.fillMaxSize().padding(6.dp))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clickable(enabled = summary != null) { revealed = !revealed },
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (summary == null) {
                Text(
                    text = stringResource(R.string.waiting_for_phone),
                    color = colors.content,
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                )
            } else {
                Balance(colors, summary, revealed, rememberNowEpochSec())
            }
            Spacer(Modifier.height(6.dp))
            RefreshButton(colors, refresh, actions.onRefresh)
            Text(
                text = stringResource(R.string.theme_name, stringResource(theme.label)),
                color = colors.muted,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.clickable(onClick = actions.onNextTheme).padding(6.dp),
            )
        }
    }
}

/** The balance, hidden until the user taps, and how far the phone has synced. */
@Composable
private fun Balance(
    colors: FaceColors,
    summary: WalletSummary,
    revealed: Boolean,
    nowEpochSec: Long,
) {
    val unit = if (summary.network == WalletNetwork.MAINNET) "ZEC" else "TAZ"
    if (revealed) {
        Text(
            text = stringResource(R.string.spendable),
            color = colors.muted,
            style = MaterialTheme.typography.labelSmall,
        )
        Text(
            text = "${summary.spendable.toZecString()} $unit",
            color = colors.content,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        if (summary.pending.value > 0L) {
            Text(
                text = stringResource(R.string.pending_amount, summary.pending.toZecString(), unit),
                color = colors.muted,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    } else {
        Text(
            text = stringResource(R.string.tap_to_show),
            color = colors.content,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
    }
    UpdatedAgo(colors, ageOf(summary.updatedAtEpochSec, nowEpochSec))
    val behind = (summary.networkHeight - summary.syncHeight).coerceAtLeast(0L)
    Text(
        text =
            if (behind == 0L) {
                stringResource(R.string.synced_at, summary.syncHeight)
            } else {
                pluralStringResource(
                    R.plurals.blocks_behind,
                    behind.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    behind,
                )
            },
        color = colors.muted,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelSmall,
    )
}

@Composable
private fun RefreshButton(
    colors: FaceColors,
    refresh: RefreshResult?,
    onRefresh: () -> Unit,
) {
    Button(
        onClick = onRefresh,
        modifier = Modifier.height(40.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.button,
                contentColor = colors.buttonContent,
            ),
    ) {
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

/** A [ThemePalette] resolved to Compose colours. */
private data class FaceColors(
    val background: Color,
    val content: Color,
    val muted: Color,
    val button: Color,
    val buttonContent: Color,
    val emblem: Color,
)

@Composable
private fun ThemePalette.resolve() =
    FaceColors(
        background = colorResource(background),
        content = colorResource(content),
        muted = colorResource(muted),
        button = colorResource(button),
        buttonContent = colorResource(buttonContent),
        emblem = colorResource(emblem),
    )

/** How old the summary is. Turns into a warning once it is [Age.stale]. */
@Composable
private fun UpdatedAgo(
    colors: FaceColors,
    age: Age,
) {
    val count = age.value.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val ago =
        when (age.unit) {
            AgeUnit.JUST_NOW -> stringResource(R.string.updated_just_now)
            AgeUnit.MINUTES -> pluralStringResource(R.plurals.updated_minutes, count, age.value)
            AgeUnit.HOURS -> pluralStringResource(R.plurals.updated_hours, count, age.value)
            AgeUnit.DAYS -> pluralStringResource(R.plurals.updated_days, count, age.value)
        }
    Text(
        text = if (age.stale) stringResource(R.string.stale, ago) else ago,
        color = if (age.stale) colors.content else colors.muted,
        fontWeight = if (age.stale) FontWeight.Bold else null,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelSmall,
    )
}

/** Wall-clock seconds, refreshed every minute so the age label keeps up. */
@Composable
private fun rememberNowEpochSec(): Long {
    val now by produceState(System.currentTimeMillis() / MILLIS_PER_SEC) {
        while (true) {
            delay(TICK_MILLIS)
            value = System.currentTimeMillis() / MILLIS_PER_SEC
        }
    }
    return now
}

private const val MILLIS_PER_SEC = 1_000L
private const val TICK_MILLIS = 60_000L
private const val REFRESH_RESULT_MILLIS = 3_000L
private const val NOTIFICATION_REQUEST = 1
