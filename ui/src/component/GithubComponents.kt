package moe.yumeyuka.yumehub.ui.component

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme

val GithubCornerShape = RoundedCornerShape(6.dp)

/** The bordered box github.com draws around lists, feed entries and files. */
@Composable
fun Modifier.githubCard(): Modifier =
    clip(GithubCornerShape)
        .background(GlasmioTheme.colors.groupedBackground)
        .border(1.dp, GlasmioTheme.colors.separator, GithubCornerShape)

/** Side and bottom borders of one row in a github.com list whose header draws the top. */
@Composable
fun Modifier.githubListRow(): Modifier {
    val border = GlasmioTheme.colors.separator
    return fillMaxWidth().drawBehind {
        val stroke = 1.dp.toPx()
        val half = stroke / 2
        val bottom = size.height - half
        drawLine(border, Offset(half, 0f), Offset(half, size.height), stroke)
        drawLine(border, Offset(size.width - half, 0f), Offset(size.width - half, size.height), stroke)
        drawLine(border, Offset(0f, bottom), Offset(size.width, bottom), stroke)
    }
}

@Composable
fun GithubDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(GlasmioTheme.colors.separator))
}

/** github.com button: bordered gray by default, filled with the accent when [primary]. */
@Composable
fun GithubButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    count: String? = null,
    trailingIcon: ImageVector? = null,
    primary: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = GlasmioTheme.colors
    val foreground =
        when {
            !enabled -> colors.tertiaryContent
            primary -> MaterialTheme.colorScheme.onPrimary
            else -> colors.content
        }
    Row(
        modifier
            .height(32.dp)
            .clip(GithubCornerShape)
            .background(if (primary && enabled) colors.accent else colors.elevatedBackground)
            .border(
                1.dp,
                if (primary && enabled) Color.Transparent else colors.separator,
                GithubCornerShape,
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { AppIcon(it, contentDescription = null, size = 16.dp, tint = foreground) }
        Text(
            text,
            color = foreground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        count?.let { GithubCounter(it) }
        trailingIcon?.let { AppIcon(it, contentDescription = null, size = 14.dp, tint = foreground) }
    }
}

/** The rounded count pill github.com puts next to tab and button labels. */
@Composable
fun GithubCounter(text: String) {
    Text(
        text,
        modifier =
            Modifier.clip(CircleShape)
                .background(GlasmioTheme.colors.separator.copy(alpha = 0.55f))
                .padding(horizontal = 6.dp, vertical = 1.dp),
        color = GlasmioTheme.colors.content,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        maxLines = 1,
    )
}

class GithubTab(
    val label: String,
    val selected: Boolean = false,
    val count: String? = null,
    val icon: ImageVector? = null,
    val onClick: () -> Unit,
)

/** Underline navigation used by repository and profile pages; the active tab is marked orange. */
@Composable
fun GithubTabRow(
    tabs: List<GithubTab>,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
) {
    val colors = GlasmioTheme.colors
    val border = colors.separator
    Row(
        modifier.fillMaxWidth().drawBehind {
            val y = size.height - 0.5.dp.toPx()
            drawLine(border, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
            .then(if (scrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        tabs.forEach { tab ->
            Row(
                (if (scrollable) Modifier else Modifier.weight(1f, fill = false))
                    .height(44.dp)
                    .clip(GithubCornerShape)
                    .clickable(role = Role.Tab, onClick = tab.onClick)
                    .drawBehind {
                        if (tab.selected) {
                            val stroke = 2.dp.toPx()
                            val y = size.height - stroke / 2
                            drawLine(Color(0xFFF78166), Offset(0f, y), Offset(size.width, y), stroke)
                        }
                    }
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    tab.label,
                    modifier = if (scrollable) Modifier else Modifier.weight(1f, fill = false),
                    color = colors.content,
                    fontSize = 14.sp,
                    fontWeight = if (tab.selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                tab.count?.let { GithubCounter(it) }
                tab.icon?.let {
                    AppIcon(it, contentDescription = null, size = 14.dp, tint = colors.secondaryContent)
                }
            }
        }
    }
}
