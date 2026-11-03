package io.github.soclear.oneuix.ui.category

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.ui.component.OneUILayout

@Composable
fun ListPaneCategory(
    categoryAppInfoList: List<CategoryAppInfo>,
    onItemClick: (Category) -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier
) {
    OneUILayout(
        title = stringResource(id = R.string.app_name),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onBackup,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = stringResource(id = R.string.backup_config))
            }
            Button(
                onClick = onRestore,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = stringResource(id = R.string.restore_config))
            }
        }
        CategoryType.entries.forEach { type ->
            val items = categoryAppInfoList.filter { it.type == type }.sortedBy { it.label }
            // "Other" holds every app without a dedicated category, so it is
            // rendered as the last entry of the Apps card like any other row.
            // It must only appear once the app list has actually loaded,
            // otherwise it is the only row visible during startup.
            val showOther = type == CategoryType.App && categoryAppInfoList.isNotEmpty()
            if (items.isNotEmpty() || showOther) {
                Text(
                    text = stringResource(id = type.labelRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp, top = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        items.forEachIndexed { index, it ->
                            CategoryRow(
                                label = it.label,
                                onClick = { onItemClick(it.category) },
                                leadingContent = it.icon?.let { bitmap ->
                                    {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = it.label,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                }
                            )
                            if (index < items.size - 1 || showOther) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                        if (showOther) {
                            CategoryRow(
                                label = stringResource(R.string.other),
                                onClick = { onItemClick(Category.Other) },
                                leadingContent = {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.apps),
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CategoryRow(
    label: String,
    onClick: () -> Unit,
    leadingContent: (@Composable () -> Unit)?
) {
    ListItem(
        headlineContent = {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium
            )
        },
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = leadingContent,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}
