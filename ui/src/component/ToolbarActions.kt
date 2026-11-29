package moe.yumeyuka.yumehub.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioMenuAnchorState
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderAction
import moe.yumeyuka.yumehub.ui.navigation.LocalHeaderActionsSink

/** 缺席的操作传 null;保留同一操作的身份,只有图标变化才替换前景。 */
@Composable
fun ToolbarActions(vararg actions: GlasmioHeaderAction?) {
    val filtered = actions.filterNotNull()
    val sink = LocalHeaderActionsSink.current
    if (sink != null) {
        val owner = remember { Any() }
        val registered = filtered.map { rememberHeaderAction(it) }
        SideEffect { sink.publish(owner, registered) }
        DisposableEffect(sink, owner) { onDispose { sink.clear(owner) } }
    } else {
        ToolbarMorph(filtered)
    }
}

@Composable
private fun rememberHeaderAction(action: GlasmioHeaderAction): GlasmioHeaderAction =
    key(action.key, action.visualKey) {
        // Keep the descriptor stable across fresh lambdas, but retain current behavior and content.
        val onClick = rememberUpdatedState(action.onClick)
        val content = rememberUpdatedState(action.content)
        remember(
            action.enabled,
            action.contentDescription,
            action.menuAnchor,
            action.overflowSystemName,
        ) {
            action.copy(onClick = { onClick.value() }, content = { content.value() })
        }
    }

fun toolbarIcon(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    key: Any = icon,
    menuAnchor: GlasmioMenuAnchorState? = null,
    onClick: () -> Unit,
) =
    GlasmioHeaderAction(
        key = key,
        visualKey = icon,
        contentDescription = label,
        enabled = enabled,
        menuAnchor = menuAnchor,
        onClick = onClick,
    ) {
        if (enabled) AppIcon(icon, contentDescription = null)
        else AppIcon(icon, contentDescription = null, tint = GlasmioTheme.colors.tertiaryContent)
    }
