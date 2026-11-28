package moe.yumeyuka.yumehub.ui.component

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import io.github.neoruaa.glasmio.scaffold.GlasmioPullToRefreshBox
import moe.yumeyuka.yumehub.locale.LocalAppStrings

@Composable
fun ReadFailureState(
    offline: Boolean,
    message: String,
    retry: (() -> Unit)?,
    modifier: Modifier = Modifier,
    scene: EmptyScene = EmptyScene.Inbox,
    verticalBias: Float = -0.1f,
) {
    val content: @Composable (Modifier) -> Unit = { body ->
        if (offline) OfflineEmptyState(body, verticalBias)
        else
            EmptyState(scene = scene, title = message, modifier = body, verticalBias = verticalBias)
    }
    if (retry == null) {
        content(modifier)
        return
    }
    val label = LocalAppStrings.current.Repository.Refresh
    GlasmioPullToRefreshBox(isRefreshing = false, onRefresh = retry, modifier = modifier) {
        // The empty viewport has no scrolling content to dispatch the pull gesture itself.
        content(
            Modifier.fillMaxSize()
                .scrollable(rememberScrollableState { 0f }, Orientation.Vertical)
                .semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(label) {
                                retry()
                                true
                            },
                        )
                },
        )
    }
}
