package io.github.acxxcxx.zecwear.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.acxxcxx.zecwear.R

/** How far along a roadmap feature is. */
enum class Stage(
    @param:StringRes val label: Int,
) {
    /** Being built in the current phase. */
    IN_DEVELOPMENT(R.string.stage_in_development),

    /** On the roadmap, not started. */
    PLANNED(R.string.stage_planned),
}

/**
 * Features on the public roadmap that the app does not have yet. Each one only opens a short
 * description; none of them does anything else.
 */
enum class PlannedFeature(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    val stage: Stage,
) {
    TILE(R.string.feature_tile, R.string.feature_tile_body, Stage.IN_DEVELOPMENT),
    COMPLICATION(R.string.feature_complication, R.string.feature_complication_body, Stage.IN_DEVELOPMENT),
    NOTIFICATIONS(R.string.feature_notifications, R.string.feature_notifications_body, Stage.IN_DEVELOPMENT),
    PRIVACY(R.string.feature_privacy, R.string.feature_privacy_body, Stage.PLANNED),
    SERVER(R.string.feature_server, R.string.feature_server_body, Stage.PLANNED),
    INCOMING_ONLY(R.string.feature_incoming_only, R.string.feature_incoming_only_body, Stage.PLANNED),
    RECEIVE_QR(R.string.feature_receive_qr, R.string.feature_receive_qr_body, Stage.PLANNED),
    MAINNET(R.string.feature_mainnet, R.string.feature_mainnet_body, Stage.PLANNED),
}

/** The list of upcoming features. Tapping one explains it in a dialog. */
@Composable
fun RoadmapSection(modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf<PlannedFeature?>(null) }
    SectionCard(title = stringResource(R.string.roadmap_title), modifier = modifier) {
        Text(
            text = stringResource(R.string.roadmap_intro),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column {
            PlannedFeature.entries.forEachIndexed { index, feature ->
                if (index > 0) HorizontalDivider()
                FeatureRow(feature, onClick = { open = feature })
            }
        }
    }
    open?.let { FeatureDialog(it, onDismiss = { open = null }) }
}

@Composable
private fun FeatureRow(
    feature: PlannedFeature,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(feature.title),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        StagePill(feature.stage)
    }
}

@Composable
private fun StagePill(stage: Stage) {
    val colors = MaterialTheme.colorScheme
    when (stage) {
        Stage.IN_DEVELOPMENT -> Pill(stringResource(stage.label), colors.primary, colors.onPrimary)
        Stage.PLANNED -> Pill(stringResource(stage.label), colors.surfaceContainerHigh, colors.onSurfaceVariant)
    }
}

@Composable
private fun FeatureDialog(
    feature: PlannedFeature,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
        title = { Text(stringResource(feature.title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StagePill(feature.stage)
                Text(stringResource(feature.description))
                Text(
                    text = stringResource(R.string.coming_soon_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}
