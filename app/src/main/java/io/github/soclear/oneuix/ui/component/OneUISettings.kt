package io.github.soclear.oneuix.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/**
 * Marks a row-rendering helper composable (e.g. a custom ListItem row) that is
 * always called from inside a [OneUICard]/[OneUISection]/[OneUIPackagePane].
 * The UI verification task skips item nesting checks inside such helpers.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class SettingsRow

/**
 * The one and only settings card style.
 *
 * Every settings row (SwitchItem, SelectItem, SimOperatorItem, ForceStopApp,
 * ChargingLimitItem, ListItem) must be rendered inside a [OneUICard], either
 * directly or through [OneUISection] / [OneUIPackagePane]. Do not hand-roll a
 * `Surface` card in a pane: use these primitives so shape, colour and spacing
 * cannot drift between screens.
 */
@Composable
fun OneUICard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

/** Divider between rows inside a [OneUICard]. */
@Composable
fun OneUICardDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

/** Section header shown above a card. */
@Composable
fun OneUISectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun OneUISectionTitle(@StringRes id: Int, modifier: Modifier = Modifier) =
    OneUISectionTitle(stringResource(id), modifier)

/** Section header followed by a card: the standard multi-section pane block. */
@Composable
fun OneUISection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    OneUISectionTitle(title, modifier)
    OneUICard(content = content)
}

@Composable
fun OneUISection(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) = OneUISection(stringResource(title), modifier, content)

/**
 * Standard detail pane for an app/package category: the large OneUI header
 * from [OneUILayout] plus a single card wrapping all rows.
 */
@Composable
fun OneUIPackagePane(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    OneUILayout(title = title, modifier = modifier) {
        OneUICard(content = content)
    }
}

@Composable
fun OneUIPackagePane(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) = OneUIPackagePane(stringResource(title), modifier, content)
