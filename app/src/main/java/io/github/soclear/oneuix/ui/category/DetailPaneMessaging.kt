package io.github.soclear.oneuix.ui.category

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.ForceStopApp
import io.github.soclear.oneuix.ui.component.OneUILayout
import io.github.soclear.oneuix.ui.component.SwitchItem

@Composable
fun DetailPaneMessaging(
    uiState: Preference.Other,
    onEvent: (MessagingEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    OneUILayout(
        title = stringResource(id = R.string.messaging),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                ForceStopApp(Package.MESSAGING)
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.sms),
                    title = stringResource(id = R.string.supportBlockMessage_title),
                    checked = uiState.supportBlockMessage,
                    onCheckedChange = { onEvent(MessagingEvent.SupportBlockMessage(it)) }
                )
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.sms),
                    title = stringResource(id = R.string.unlockRcs_title),
                    summary = stringResource(id = R.string.unlockRcs_summary),
                    checked = uiState.unlockRcs,
                    onCheckedChange = { onEvent(MessagingEvent.UnlockRcs(it)) }
                )
            }
        }
    }
}

sealed interface MessagingEvent {
    @JvmInline
    value class SupportBlockMessage(val value: Boolean) : MessagingEvent

    @JvmInline
    value class UnlockRcs(val value: Boolean) : MessagingEvent
}

fun SettingViewModel.onMessagingEvent(event: MessagingEvent) {
    updateData { preference ->
        when (event) {
            is MessagingEvent.SupportBlockMessage -> preference.copy(
                other = preference.other.copy(
                    supportBlockMessage = event.value
                )
            )
            is MessagingEvent.UnlockRcs -> preference.copy(
                other = preference.other.copy(
                    unlockRcs = event.value
                )
            )
        }
    }
}
