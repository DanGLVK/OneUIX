package io.github.soclear.oneuix.ui.category

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import io.github.soclear.oneuix.ui.component.OneUILayout
import io.github.soclear.oneuix.ui.component.ForceStopApp
import io.github.soclear.oneuix.ui.component.SwitchItem

@Composable
fun DetailPaneGallery(
    uiState: Preference.Other,
    onEvent: (GalleryEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    OneUILayout(
        title = stringResource(id = R.string.gallery),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                ForceStopApp(Package.GALLERY)
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.photo_library),
                    title = stringResource(id = R.string.supportAllGallerySettings_title),
                    summary = stringResource(id = R.string.supportAllGallerySettings_summary),
                    checked = uiState.supportAllGallerySettings,
                    onCheckedChange = { onEvent(GalleryEvent.SupportAllGallerySettings(it)) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.photo_library),
                    title = stringResource(id = R.string.supportSharedAlbumsInHide_title),
                    summary = stringResource(id = R.string.supportSharedAlbumsInHide_summary),
                    checked = uiState.supportSharedAlbumsInHide,
                    onCheckedChange = { onEvent(GalleryEvent.SupportSharedAlbumsInHide(it)) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.photo_library),
                    title = stringResource(id = R.string.hideVideoEditorStudio_title),
                    checked = uiState.hideVideoEditorStudio,
                    onCheckedChange = { onEvent(GalleryEvent.HideVideoEditorStudio(it)) }
                )
            }
        }
    }
}

sealed interface GalleryEvent {
    @JvmInline
    value class SupportAllGallerySettings(val value: Boolean) : GalleryEvent

    @JvmInline
    value class SupportSharedAlbumsInHide(val value: Boolean) : GalleryEvent

    @JvmInline
    value class HideVideoEditorStudio(val value: Boolean) : GalleryEvent
}

fun SettingViewModel.onGalleryEvent(event: GalleryEvent) {
    updateData { preference ->
        when (event) {
            is GalleryEvent.SupportAllGallerySettings -> preference.copy(
                other = preference.other.copy(
                    supportAllGallerySettings = event.value
                )
            )

            is GalleryEvent.SupportSharedAlbumsInHide -> preference.copy(
                other = preference.other.copy(
                    supportSharedAlbumsInHide = event.value
                )
            )

            is GalleryEvent.HideVideoEditorStudio -> preference.copy(
                other = preference.other.copy(
                    hideVideoEditorStudio = event.value
                )
            )
        }
    }
}
