package com.scramble.launcher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.scramble.launcher.ui.theme.LocalScrambleGlass
import com.scramble.launcher.ui.theme.ScrambleClockStyle
import com.scramble.launcher.ui.theme.ScrambleGreetingStyle
import com.scramble.launcher.ui.theme.ScrambleMotion
import com.scramble.launcher.ui.theme.SquircleShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val Clock24 = DateTimeFormatter.ofPattern("HH:mm")
private val Clock12 = DateTimeFormatter.ofPattern("h:mm a")

/**
 * The persistent top bar: greeting over a Sora-Light 24h clock on page 0, quick actions on
 * every page. Fixed height, so swiping between pages never shifts the grid. One glass
 * squircle — the same material as the tiles.
 *
 * The old build crammed a date line into the bar and it wrapped to two lines on narrow
 * phones; the clock is the hero and the date added nothing the status bar doesn't say.
 */
@Composable
fun HomeHeaderBar(
    showClock: Boolean,
    modifier: Modifier = Modifier,
    use24h: Boolean = true,
    actions: @Composable RowScope.() -> Unit
) {
    val glass = LocalScrambleGlass.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(10_000)
            now = LocalDateTime.now()
        }
    }

    val greeting = greetingForHour(now.hour)
    val barShape = SquircleShape(24.dp)
    // The clock crossfades instead of being swapped in and out of the tree: the column
    // keeps its space on every page, so crossing the page-0 boundary mid-swipe never
    // re-layouts the header.
    val clockAlpha by animateFloatAsState(
        targetValue = if (showClock) 1f else 0f,
        animationSpec = tween(
            durationMillis = ScrambleMotion.scaled(ScrambleMotion.MEDIUM_MS),
            easing = ScrambleMotion.Easing
        ),
        label = "headerClock"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(88.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .background(
                Brush.verticalGradient(
                    listOf(glass.fill, glass.fill.copy(alpha = glass.fill.alpha * 0.82f))
                ),
                barShape
            )
            .border(1.dp, glass.hairline, barShape)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greeting,
                style = ScrambleGreetingStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.alpha(clockAlpha)
            )
            Text(
                text = now.format(if (use24h) Clock24 else Clock12),
                style = ScrambleClockStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.alpha(clockAlpha)
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

internal fun greetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..20 -> "Good evening"
    in 0..4, in 21..23 -> "Good night"
    else -> "Good day"
}

/**
 * One 40dp quick-action button inside the header bar. The description rides on the
 * button's semantics — the drawn glyphs carry none of their own.
 */
@Composable
fun QuickActionIcon(
    description: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .semantics { contentDescription = description }
    ) {
        icon()
    }
}
