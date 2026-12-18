package moe.yumeyuka.yumehub.ui.navigation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.glass.LocalGlassSurfaceBrightness
import io.github.neoruaa.glasmio.glass.LocalGlassSurfaceStyle
import top.yukonga.miuix.kmp.basic.ScrollBehavior

@Immutable
internal data class LargeTitleOptions(
    val loading: Boolean = false,
    val leading: (@Composable () -> Unit)? = null,
    val subtitle: String? = null,
    val maxLines: Int = 1,
    val style: TextStyle? = null,
    val eyebrow: (@Composable () -> Unit)? = null,
    val trailing: (@Composable () -> Unit)? = null,
    val footer: (@Composable () -> Unit)? = null,
    val onClick: (() -> Unit)? = null,
    /** Makes a two-line owner/repository small title tappable; see [RepositoryTitle]. */
    val repositoryTitle: RepositoryTitle? = null,
)

/** 官方 Miuix 顶栏与大小标题联动，只适配原有返回和 Action 槽。 */
@Composable
internal fun PageTopBar(
    title: String,
    backgroundColor: Color,
    scrollBehavior: ScrollBehavior,
    isContentScrolled: Boolean,
    modifier: Modifier = Modifier,
    largeTitle: String = title,
    largeTitleSuffix: String? = null,
    largeTitleOptions: LargeTitleOptions = LargeTitleOptions(),
    contentModifier: Modifier = Modifier,
    navigation: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val sharedHeader = LocalHeaderMotion.current != null && LocalHeaderEntryKey.current != null
    CompositionLocalProvider(
        LocalGlassSurfaceBrightness provides 1f,
        LocalGlassSurfaceStyle provides GlassSurfaceStyle.Navigation,
        LocalContentColor provides GlasmioTheme.colors.content,
    ) {
        MiuixGlassTopAppBar(
            title = title,
            largeTitle = largeTitle,
            largeTitleSuffix = largeTitleSuffix,
            largeTitleOptions = largeTitleOptions,
            backgroundColor = backgroundColor,
            scrollBehavior = scrollBehavior,
            isContentScrolled = isContentScrolled,
            modifier = modifier,
            contentModifier = contentModifier,
            navigationIcon = {
                if (!sharedHeader) navigation()
            },
            actions = {
                if (!sharedHeader) Row(content = actions)
            },
        )
    }
}
