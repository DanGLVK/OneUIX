package io.github.soclear.oneuix.ui.category

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.OneUILayout
import io.github.soclear.oneuix.ui.component.SelectItem
import io.github.soclear.oneuix.ui.component.ForceStopApp
import io.github.soclear.oneuix.ui.component.SwitchItem
import kotlin.math.roundToInt

@Composable
fun DetailPaneLauncher(
    uiState: Preference.Other,
    onEvent: (LauncherEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    OneUILayout(
        title = stringResource(id = R.string.launcher),
        modifier = modifier
    ) {
        ForceStopApp(Package.LAUNCHER)
        MediaPageSettings(uiState, onEvent)
        Button(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            onClick = {
                runCatching { Runtime.getRuntime().exec("su -c killall com.sec.android.app.launcher") }
            },
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(id = R.drawable.power_settings_new),
                contentDescription = null,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(text = stringResource(R.string.rebootLauncher))
        }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    var height by remember { mutableFloatStateOf(uiState.memoryUsageHeight.toFloat()) }
                    var landscapeHeight by remember { mutableFloatStateOf(uiState.memoryUsageLandscapeHeight.toFloat()) }
                    Column(modifier = Modifier.animateContentSize()) {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.memory),
                            title = stringResource(id = R.string.showMemoryUsageInRecents_title),
                            checked = uiState.showMemoryUsageInRecents,
                            onCheckedChange = { onEvent(LauncherEvent.ShowMemoryUsageInRecents(it)) }
                        )
                        AnimatedVisibility(visible = uiState.showMemoryUsageInRecents) {
                            Column {
                                SelectItem(
                                    title = stringResource(id = R.string.memoryUsagePosition_title),
                                    icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                                    entries = listOf(
                                        stringResource(id = R.string.memoryUsagePosition_bottom),
                                        stringResource(id = R.string.memoryUsagePosition_top)
                                    ),
                                    selectedIndex = uiState.memoryUsagePosition,
                                    onSelectedIndexChange = { onEvent(LauncherEvent.MemoryUsagePosition(it)) }
                                )

                                Text(
                                    text = stringResource(id = R.string.memoryUsageHeight_title) + ": ${height.roundToInt()}dp",
                                    modifier = Modifier.padding(start = 72.dp, top = 8.dp, end = 24.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Slider(
                                    value = height,
                                    onValueChange = { height = it },
                                    modifier = Modifier.padding(start = 72.dp, end = 24.dp),
                                    valueRange = 0f..500f,
                                    onValueChangeFinished = {
                                        onEvent(LauncherEvent.MemoryUsageHeight(height.roundToInt()))
                                    }
                                )

                                Text(
                                    text = stringResource(id = R.string.memoryUsageLandscapeHeight_title) + ": ${landscapeHeight.roundToInt()}dp",
                                    modifier = Modifier.padding(start = 72.dp, top = 8.dp, end = 24.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Slider(
                                    value = landscapeHeight,
                                    onValueChange = { landscapeHeight = it },
                                    modifier = Modifier.padding(start = 72.dp, end = 24.dp, bottom = 16.dp),
                                    valueRange = 0f..500f,
                                    onValueChangeFinished = {
                                        onEvent(LauncherEvent.MemoryUsageLandscapeHeight(landscapeHeight.roundToInt()))
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                    title = stringResource(id = R.string.recentsGridThreeRows_title),
                    summary = stringResource(id = R.string.recentsGridThreeRows_summary),
                    checked = uiState.recentsGridThreeRows,
                    onCheckedChange = { onEvent(LauncherEvent.RecentsGridThreeRows(it)) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                    title = stringResource(id = R.string.recentsGridVerticalScroll_title),
                    summary = stringResource(id = R.string.recentsGridVerticalScroll_summary),
                    checked = uiState.recentsGridVerticalScroll,
                    onCheckedChange = { onEvent(LauncherEvent.RecentsGridVerticalScroll(it)) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                    title = stringResource(id = R.string.allowLandscapeInDiyMode_title),
                    summary = stringResource(id = R.string.allowLandscapeInDiyMode_summary),
                    checked = uiState.allowLandscapeInDiyMode,
                    onCheckedChange = { onEvent(LauncherEvent.AllowLandscapeInDiyMode(it)) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                var widgetOffset by remember { mutableFloatStateOf(uiState.widgetTopOffsetDp.toFloat()) }
                Column(modifier = Modifier.animateContentSize()) {
                    Text(
                        text = stringResource(id = R.string.widgetTopOffset_title) + ": ${widgetOffset.roundToInt()}dp",
                        modifier = Modifier.padding(start = 72.dp, top = 8.dp, end = 24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(id = R.string.widgetTopOffset_summary),
                        modifier = Modifier.padding(start = 72.dp, end = 24.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Slider(
                        value = widgetOffset,
                        onValueChange = { widgetOffset = it },
                        modifier = Modifier.padding(start = 72.dp, end = 24.dp, bottom = 16.dp),
                        valueRange = 0f..300f,
                        onValueChangeFinished = {
                            onEvent(LauncherEvent.WidgetTopOffset(widgetOffset.roundToInt()))
                        }
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                var cellInset by remember { mutableFloatStateOf(uiState.cellTopInsetDp.toFloat()) }
                Column(modifier = Modifier.animateContentSize()) {
                    Text(
                        text = stringResource(id = R.string.cellTopInset_title) + ": ${cellInset.roundToInt()}dp",
                        modifier = Modifier.padding(start = 72.dp, top = 8.dp, end = 24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(id = R.string.cellTopInset_summary),
                        modifier = Modifier.padding(start = 72.dp, end = 24.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Slider(
                        value = cellInset,
                        onValueChange = { cellInset = it },
                        modifier = Modifier.padding(start = 72.dp, end = 24.dp, bottom = 16.dp),
                        valueRange = 0f..150f,
                        onValueChangeFinished = {
                            onEvent(LauncherEvent.CellTopInset(cellInset.roundToInt()))
                        }
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.block),
                    title = stringResource(id = R.string.hideRecentsCloseAllButton_title),
                    checked = uiState.hideRecentsCloseAllButton,
                    onCheckedChange = { onEvent(LauncherEvent.HideRecentsCloseAllButton(it)) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.apps),
                    title = stringResource(id = R.string.hideAppsSearchBar_title),
                    checked = uiState.hideAppsSearchBar,
                    onCheckedChange = { onEvent(LauncherEvent.HideAppsSearchBar(it)) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                    title = stringResource(id = R.string.hidePageIndicator_title),
                    summary = stringResource(id = R.string.hidePageIndicator_summary),
                    checked = uiState.hidePageIndicator,
                    onCheckedChange = { onEvent(LauncherEvent.HidePageIndicator(it)) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.position_bottom_right),
                    title = stringResource(id = R.string.removeShortcutBadge_title),
                    summary = stringResource(id = R.string.removeShortcutBadge_summary),
                    checked = uiState.removeShortcutBadge,
                    onCheckedChange = { onEvent(LauncherEvent.RemoveShortcutBadge(it)) }
                )
            }
        }

        Column {
            var padding by remember(uiState.dockBottomPaddingDp) {
                mutableFloatStateOf(
                    uiState.dockBottomPaddingDp.takeIf { it.isFinite() }?.coerceIn(0f, 100f) ?: 0f
                )
            }
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.padding),
                title = stringResource(R.string.modifyDockBottomPadding_title),
                summary = stringResource(R.string.modifyDockBottomPadding_summary, padding),
                checked = uiState.modifyDockBottomPadding,
                onCheckedChange = { onEvent(LauncherEvent.ModifyDockBottomPadding(it)) }
            )
            AnimatedVisibility(uiState.modifyDockBottomPadding) {
                Slider(
                    state = rememberSliderState(trackRange = 0f..100f).apply { value = padding },
                    onValueChange = { padding = it },
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onValueChangeFinished = { onEvent(LauncherEvent.DockBottomPaddingDp(padding)) }
                )
            }
        }
    }
}

sealed interface LauncherEvent {
    @JvmInline
    value class EmbedAppInMediaPage(val value: Boolean) : LauncherEvent

    @JvmInline
    value class MediaPagePackage(val value: String) : LauncherEvent

    @JvmInline
    value class ModifyDockBottomPadding(val value: Boolean) : LauncherEvent

    @JvmInline
    value class DockBottomPaddingDp(val value: Float) : LauncherEvent

    @JvmInline
    value class ShowMemoryUsageInRecents(val value: Boolean) : LauncherEvent

    @JvmInline
    value class MemoryUsageHeight(val value: Int) : LauncherEvent

    @JvmInline
    value class MemoryUsageLandscapeHeight(val value: Int) : LauncherEvent

    @JvmInline
    value class MemoryUsagePosition(val value: Int) : LauncherEvent

    @JvmInline
    value class WidgetTopOffset(val value: Int) : LauncherEvent

    @JvmInline
    value class CellTopInset(val value: Int) : LauncherEvent

    @JvmInline
    value class AllowLandscapeInDiyMode(val value: Boolean) : LauncherEvent

    @JvmInline
    value class RecentsGridThreeRows(val value: Boolean) : LauncherEvent

    @JvmInline
    value class RecentsGridVerticalScroll(val value: Boolean) : LauncherEvent

    @JvmInline
    value class HideRecentsCloseAllButton(val value: Boolean) : LauncherEvent

    @JvmInline
    value class HideAppsSearchBar(val value: Boolean) : LauncherEvent

    @JvmInline
    value class HidePageIndicator(val value: Boolean) : LauncherEvent

    @JvmInline
    value class RemoveShortcutBadge(val value: Boolean) : LauncherEvent
}

fun SettingViewModel.onLauncherEvent(event: LauncherEvent) {
    updateData { preference ->
        when (event) {
            is LauncherEvent.EmbedAppInMediaPage -> preference.copy(
                other = preference.other.copy(embedAppInMediaPage = event.value)
            )

            is LauncherEvent.MediaPagePackage -> preference.copy(
                other = preference.other.copy(mediaPagePackage = event.value)
            )

            is LauncherEvent.ModifyDockBottomPadding -> preference.copy(
                other = preference.other.copy(modifyDockBottomPadding = event.value)
            )

            is LauncherEvent.DockBottomPaddingDp -> preference.copy(
                other = preference.other.copy(dockBottomPaddingDp = event.value)
            )

            is LauncherEvent.ShowMemoryUsageInRecents -> preference.copy(
                other = preference.other.copy(
                    showMemoryUsageInRecents = event.value
                )
            )

            is LauncherEvent.MemoryUsageHeight -> preference.copy(
                other = preference.other.copy(
                    memoryUsageHeight = event.value
                )
            )

            is LauncherEvent.MemoryUsageLandscapeHeight -> preference.copy(
                other = preference.other.copy(
                    memoryUsageLandscapeHeight = event.value
                )
            )

            is LauncherEvent.MemoryUsagePosition -> preference.copy(
                other = preference.other.copy(
                    memoryUsagePosition = event.value
                )
            )

            is LauncherEvent.WidgetTopOffset -> preference.copy(
                other = preference.other.copy(
                    widgetTopOffsetDp = event.value
                )
            )

            is LauncherEvent.CellTopInset -> preference.copy(
                other = preference.other.copy(
                    cellTopInsetDp = event.value
                )
            )

            is LauncherEvent.AllowLandscapeInDiyMode -> preference.copy(
                other = preference.other.copy(
                    allowLandscapeInDiyMode = event.value
                )
            )

            is LauncherEvent.RecentsGridThreeRows -> preference.copy(
                other = preference.other.copy(
                    recentsGridThreeRows = event.value
                )
            )

            is LauncherEvent.RecentsGridVerticalScroll -> preference.copy(
                other = preference.other.copy(
                    recentsGridVerticalScroll = event.value
                )
            )

            is LauncherEvent.HideRecentsCloseAllButton -> preference.copy(
                other = preference.other.copy(
                    hideRecentsCloseAllButton = event.value
                )
            )

            is LauncherEvent.HideAppsSearchBar -> preference.copy(
                other = preference.other.copy(
                    hideAppsSearchBar = event.value
                )
            )

            is LauncherEvent.HidePageIndicator -> preference.copy(
                other = preference.other.copy(
                    hidePageIndicator = event.value
                )
            )

            is LauncherEvent.RemoveShortcutBadge -> preference.copy(
                other = preference.other.copy(
                    removeShortcutBadge = event.value
                )
            )
        }
    }
}
