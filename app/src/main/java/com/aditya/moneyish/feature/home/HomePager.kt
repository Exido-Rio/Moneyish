package com.aditya.moneyish.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.feature.activity.ActivityScreen
import com.aditya.moneyish.feature.insights.InsightsScreen
import kotlinx.coroutines.launch

/**
 * The swipeable hub, like the reference Home: calendar on the LEFT,
 * Home in the center, Insights on the RIGHT. Vertical edge labels
 * ("ACTIVITY" / "INSIGHTS") sit on the Home page like the reference and
 * animate the pager on tap.
 */
@Composable
fun HomePager(
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
) {
    val colors = MoneyishTheme.colors
    val pagerState = rememberPagerState(initialPage = PAGE_HOME) { PAGE_COUNT }
    val scope = rememberCoroutineScope()

    // Edit sheet shared with the Activity page (Home hosts its own).
    var editFromActivity by remember { mutableStateOf<Long?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            when (page) {
                PAGE_ACTIVITY -> ActivityScreen(
                    onEditTransaction = { id -> editFromActivity = id },
                )
                PAGE_HOME -> HomeScreen(onOpenSettings = onOpenSettings)
                PAGE_INSIGHTS -> InsightsScreen()
            }
        }

        editFromActivity?.let { editId ->
            AddEditSheet(editId = editId, onDismiss = { editFromActivity = null })
        }

        // Edge labels — visible on the Home page, fade out when swiped away.
        val labelAlpha by animateFloatAsState(
            targetValue = if (pagerState.currentPage == PAGE_HOME &&
                pagerState.targetPage == PAGE_HOME
            ) {
                1f
            } else {
                0f
            },
            label = "edgeLabelAlpha",
        )
        if (labelAlpha > 0.01f) {
            EdgeLabel(
                text = "ACTIVITY",
                rotate = 270f,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 2.dp),
                alpha = labelAlpha,
            ) {
                scope.launch { pagerState.animateScrollToPage(PAGE_ACTIVITY) }
            }
            EdgeLabel(
                text = "INSIGHTS",
                rotate = 90f,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 2.dp),
                alpha = labelAlpha,
            ) {
                scope.launch { pagerState.animateScrollToPage(PAGE_INSIGHTS) }
            }
        }
    }
}

@Composable
private fun EdgeLabel(
    text: String,
    rotate: Float,
    modifier: Modifier = Modifier,
    alpha: Float,
    onClick: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = colors.textTertiary,
        modifier = modifier
            .graphicsLayer {
                rotationZ = rotate
                this.alpha = alpha
            }
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    )
}

private const val PAGE_COUNT = 3
private const val PAGE_ACTIVITY = 0
private const val PAGE_HOME = 1
private const val PAGE_INSIGHTS = 2
