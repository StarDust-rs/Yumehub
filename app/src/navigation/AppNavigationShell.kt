package moe.yumeyuka.yumehub.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.scaffold.GlasmioAdaptiveNavigationScaffold
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationLayout
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationLayout
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioAdaptiveNavigationState
import io.github.yumeyucca.lucide.*
import kotlinx.coroutines.flow.StateFlow
import moe.yumeyuka.yumehub.data.storage.mmkv.AccountAvatar
import moe.yumeyuka.yumehub.feature.profile.SettingsViewModel
import moe.yumeyuka.yumehub.locale.AppStrings

internal enum class MainTab(val icon: ImageVector) {
    Home(Lucide.House),
    Notifications(Lucide.Inbox),
    Explore(Lucide.Telescope);

    fun title(strings: AppStrings): String =
        when (this) {
            Home -> strings.Home.Title
            Notifications -> strings.Notifications.Title
            Explore -> strings.Explore.Title
        }
}

internal val mainNavigationTabs = MainTab.entries

/**
 * 已登录外壳：只负责脚手架、玻璃采样源和路由环境。
 *
 * 外壳不订阅路由栈。
 */
@Composable
internal fun AppNavigationShell(
    navigationComponent: AppNavigationComponent,
    currentLogin: String,
    accounts: StateFlow<List<AccountAvatar>>,
    onAddAccount: () -> Unit,
    onSwitchAccount: (String) -> Unit,
    onSignOut: () -> Unit,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val predictiveBackPercent by
        settingsViewModel.predictiveBackMaxProgress.collectAsStateWithLifecycle()

    // The amplitude is applied per gesture, so the slider takes effect without a restart.
    LaunchedEffect(predictiveBackPercent) {
        navigationComponent.updatePredictiveBackPercent(predictiveBackPercent)
    }

    // MeiloX wiring: page content is recorded into its own layer; the bar samples only the
    // visible tab's layer over a static material, so hidden tabs never bleed into it.
    val home = rememberLayerBackdrop()
    val notifications = rememberLayerBackdrop()
    val explore = rememberLayerBackdrop()
    val pageBackdrops =
        remember(home, notifications, explore) {
            mapOf(
                MainTab.Home to home,
                MainTab.Notifications to notifications,
                MainTab.Explore to explore,
            )
        }
    val glassBase = rememberCanvasBackdrop(LocalGlassColors.current.groupedBackground)
    val adaptiveNavigation = rememberGlasmioAdaptiveNavigationState()
    val navigationLayout = glasmioNavigationLayout()
    val topTabs = navigationLayout == GlasmioNavigationLayout.TopTabs
    val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val pageReports =
        remember(navigationComponent) { PageInteractionLocks(navigationComponent.state) }
    val latestOnSignOut by rememberUpdatedState(onSignOut)
    val signOut: () -> Unit = remember { { latestOnSignOut() } }
    // 只在真正会变的入参变化时换对象；路由内容经 CompositionLocal 读取，谁读到变化谁重组。
    val shellArgs =
        remember(
            navigationComponent,
            pageReports,
            topTabs,
            navigationInset,
            currentLogin,
            accounts,
            onAddAccount,
            onSwitchAccount,
            pageBackdrops,
            glassBase,
        ) {
            NavigationShellArgs(
                component = navigationComponent,
                pageReports = pageReports,
                topTabs = topTabs,
                navigationInset = navigationInset,
                currentLogin = currentLogin,
                accounts = accounts,
                onAddAccount = onAddAccount,
                onSwitchAccount = onSwitchAccount,
                pageBackdrops = pageBackdrops,
                glassBase = glassBase,
                onSignOut = signOut,
            )
        }

    GlasmioAdaptiveNavigationScaffold(
        state = adaptiveNavigation,
        layout = navigationLayout,
        sidebarEnabled = false,
        // 主页已提供内容采样，避免脚手架再录制包含底栏的整个外壳。
        contentBackdrop = home,
        modifier = modifier,
        sidebar = {},
    ) {
        CompositionLocalProvider(
            LocalGlassBackdrop provides glassBase,
            LocalBlurBackdrop provides glassBase,
            LocalNavigationShellArgs provides shellArgs,
        ) {
            AppNavContainer(
                component = navigationComponent,
                modifier = Modifier.fillMaxSize().clipToBounds(),
            )
        }
    }
}

