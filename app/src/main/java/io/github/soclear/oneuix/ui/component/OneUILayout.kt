package io.github.soclear.oneuix.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment

@Composable
fun OneUILayout(
    title: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollState = rememberScrollState()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    val screenHeight = configuration.screenHeightDp.dp
    val expandedHeaderHeight = screenHeight * 0.35f
    val collapsedHeaderHeight = 64.dp

    val expandedHeaderHeightPx = with(density) { expandedHeaderHeight.toPx() }
    val collapsedHeaderHeightPx = with(density) { collapsedHeaderHeight.toPx() }
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }

    val totalScrollRangePx = expandedHeaderHeightPx - collapsedHeaderHeightPx

    // Used to calculate exact centering during animation
    var textWidthPx by remember { mutableFloatStateOf(0f) }
    var textHeightPx by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Action Button
        if (action != null) {
            Box(
                modifier = Modifier
                    .padding(end = 16.dp, top = 8.dp)
                    .zIndex(3f)
                    .align(Alignment.TopEnd)
            ) {
                action()
            }
        }

        // Scrollable Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            // Pushes the content down below the expanded header space
            Spacer(modifier = Modifier.height(expandedHeaderHeight))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 24.dp,
                        bottom = 16.dp
                    )
            ) {
                content()
            }

            Spacer(modifier = Modifier.height(collapsedHeaderHeight))
        }

        // Top Bar Background (Appears as you scroll)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(collapsedHeaderHeight)
                .zIndex(1f)
                .graphicsLayer {
                    val scrollValue = scrollState.value.toFloat()
                    val progress = if (totalScrollRangePx <= 0) 1f
                    else (scrollValue / totalScrollRangePx).coerceIn(0f, 1f)

                    alpha = progress
                    shadowElevation = if (alpha > 0.9f) 3.dp.toPx() else 0f
                },
            color = MaterialTheme.colorScheme.background
        ) {}

        // Animated Text Overlay
        Text(
            text = title,
            onTextLayout = {
                textWidthPx = it.size.width.toFloat()
                textHeightPx = it.size.height.toFloat()
            },
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .zIndex(2f)
                .graphicsLayer {
                    // Prevent drawing on the first frame before dimensions are known
                    if (textWidthPx == 0f) {
                        alpha = 0f
                        return@graphicsLayer
                    }

                    val scrollValue = scrollState.value.toFloat()
                    val progress = if (totalScrollRangePx <= 0) 1f
                    else (scrollValue / totalScrollRangePx).coerceIn(0f, 1f)

                    val expandedScale = 1f
                    // Target font size (20.sp) divided by base font size (36.sp)
                    val collapsedScale = 20f / 36f
                    val currentScale = lerp(expandedScale, collapsedScale, progress)

                    // Expanded position: Bottom Left
                    val expandedX = 24.dp.toPx()
                    val expandedY = expandedHeaderHeightPx - 16.dp.toPx() - textHeightPx

                    // Collapsed position: Center of the top bar
                    val collapsedX = (screenWidthPx - (textWidthPx * collapsedScale)) / 2f
                    val collapsedY = (collapsedHeaderHeightPx - (textHeightPx * collapsedScale)) / 2f

                    scaleX = currentScale
                    scaleY = currentScale
                    translationX = lerp(expandedX, collapsedX, progress)
                    translationY = lerp(expandedY, collapsedY, progress)

                    // Set origin to top-left so translations align perfectly with the bounding box
                    transformOrigin = TransformOrigin(0f, 0f)
                }
        )
    }
}
