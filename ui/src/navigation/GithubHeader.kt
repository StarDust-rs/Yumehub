package moe.yumeyuka.yumehub.ui.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.glasmioMenuAnchor
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderAction
import io.github.yumeyucca.lucide.ChevronLeft
import io.github.yumeyucca.lucide.Inbox
import io.github.yumeyucca.lucide.Lucide
import io.github.yumeyucca.lucide.Search
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.component.AppIcon

/** Global destinations of the github.com header, provided by the app shell. */
@Stable
class GithubShell(
    val openMenu: () -> Unit,
    val openSearch: () -> Unit,
    val openInbox: () -> Unit,
    val openProfile: () -> Unit,
    val avatar: @Composable () -> Unit,
)

val LocalGithubShell = staticCompositionLocalOf<GithubShell?> { null }

private val HeaderButtonShape = RoundedCornerShape(6.dp)

@Composable
private fun GithubHeaderButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .height(32.dp)
            .defaultMinSize(minWidth = 32.dp)
            .clip(HeaderButtonShape)
            .border(1.dp, GlasmioTheme.colors.separator, HeaderButtonShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
internal fun GithubHeaderNavigation(
    back: Boolean,
    backEnabled: Boolean,
    onBack: () -> Unit,
    leading: @Composable () -> Unit,
) {
    val shell = LocalGithubShell.current
    val strings = LocalAppStrings.current.Common
    val muted = GlasmioTheme.colors.secondaryContent
    Row(
        Modifier.padding(start = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (shell != null) {
            GithubHeaderButton(strings.Menu, shell.openMenu) {
                Canvas(Modifier.size(16.dp)) {
                    listOf(0.2f, 0.5f, 0.8f).forEach { fraction ->
                        val y = size.height * fraction
                        drawLine(
                            muted,
                            Offset(0f, y),
                            Offset(size.width, y),
                            strokeWidth = 1.75.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
        if (back) {
            GithubHeaderButton(strings.Back, onBack, enabled = backEnabled) {
                AppIcon(
                    Lucide.ChevronLeft,
                    contentDescription = null,
                    size = 20.dp,
                    tint = if (backEnabled) muted else GlasmioTheme.colors.tertiaryContent,
                )
            }
        } else {
            leading()
        }
    }
}

/** Page actions as bordered buttons, followed by the global ones when there is room for them. */
@Composable
internal fun GithubHeaderActions(actions: List<GlasmioHeaderAction>, root: Boolean) {
    val shell = LocalGithubShell.current
    val strings = LocalAppStrings.current
    val muted = GlasmioTheme.colors.secondaryContent
    Row(
        Modifier.padding(end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEach { action ->
            val anchor = action.menuAnchor
            GithubHeaderButton(
                label = action.contentDescription,
                onClick = action.onClick,
                modifier = if (anchor == null) Modifier else Modifier.glasmioMenuAnchor(anchor),
                enabled = action.enabled,
            ) {
                Box(
                    Modifier.graphicsLayer {
                        scaleX = 0.8f
                        scaleY = 0.8f
                    },
                ) {
                    action.content()
                }
            }
        }
        if (shell == null) return@Row
        if (actions.isEmpty()) {
            GithubHeaderButton(strings.Common.Search, shell.openSearch) {
                AppIcon(Lucide.Search, contentDescription = null, size = 17.dp, tint = muted)
            }
        }
        if (actions.isEmpty() || (root && actions.size <= 2)) {
            GithubHeaderButton(strings.Notifications.Title, shell.openInbox) {
                AppIcon(Lucide.Inbox, contentDescription = null, size = 17.dp, tint = muted)
            }
            Box(Modifier.clickable(role = Role.Button, onClick = shell.openProfile)) {
                shell.avatar()
            }
        }
    }
}
