package moe.yumeyuka.yumehub.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.rememberLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import moe.yumeyuka.yumehub.ui.navigation.AppBackHandler
import moe.yumeyuka.yumehub.ui.navigation.AppPageState
import moe.yumeyuka.yumehub.ui.navigation.LocalAppPageState
import moe.yumeyuka.yumehub.ui.navigation.LocalCardMotionEnabled
import moe.yumeyuka.yumehub.ui.navigation.LocalHeaderEntryKey
import moe.yumeyuka.yumehub.ui.navigation.LocalPageBackdrop
import moe.yumeyuka.yumehub.ui.navigation.LocalSkeletonEntrance
import moe.yumeyuka.yumehub.ui.navigation.recordSkeletonEntrance

/** 主标签同属主根路由，按标签保存列表偏移。 */
private class MainTabPageStateViewModel : ViewModel() {
    val pageState = AppPageState()
}

/**
 * 主根路由的全部内容：三个主标签的 Pager。
 *
 * 返回时页号取自保留组件。
 */
@Composable
internal fun MainScreen(navigator: AppNavigator) {
    val args = LocalNavigationShellArgs.current
    val component = args.component
    val child = LocalRouteChild.current
    val currentTab = component.mainTab

    // 不走 saveable：页号以保留组件里的主标签为准，进程重建后不会与回到首页的标签状态打架。
    val pagerState =
        remember(component) {
            PagerState(
                currentPage = component.mainTab.ordinal,
                pageCount = { mainNavigationTabs.size },
            )
        }
    val mainPagerState = rememberMainPagerState(pagerState)
    LaunchedEffect(currentTab) { mainPagerState.animateToPage(currentTab.ordinal) }
    LaunchedEffect(pagerState, mainPagerState, component) {
        snapshotFlow { pagerState.currentPage to mainPagerState.isNavigating }
            .collect {
                mainPagerState.syncPage()
                if (!mainPagerState.isNavigating) {
                    component.selectTab(mainNavigationTabs[pagerState.currentPage])
                }
            }
    }

    // 非首页主标签先回首页，首页交还系统默认返回。它先于各标签页注册，页面自己的拦截优先。
    AppBackHandler(enabled = currentTab != MainTab.Home) {
        component.selectTab(MainTab.Home)
    }

    // github.com 没有底栏也不支持左右滑动切页，主标签由抽屉菜单和页头按钮切换。
    HorizontalPager(
        state = pagerState,
        key = { mainNavigationTabs[it].name },
        userScrollEnabled = false,
        overscrollEffect = null,
        modifier = Modifier.fillMaxSize(),
    ) { index ->
        MainTabPage(tab = mainNavigationTabs[index], navigator = navigator)
    }
}

/** 后台标签降低生命周期并关闭自己的返回 dispatcher；每个标签只订阅自己是否被选中。 */
@Composable
private fun MainTabPage(tab: MainTab, navigator: AppNavigator) {
    val component = LocalNavigationShellArgs.current.component
    val isActive = component.mainTab == tab
    val lifecycleOwner =
        rememberLifecycleOwner(
            maxLifecycle =
                if (isActive && LocalRouteChild.current.isTop) Lifecycle.State.RESUMED
                else Lifecycle.State.CREATED,
        )
    val dispatcherOwner =
        rememberChildDispatcherOwner(
            parent = checkNotNull(LocalNavigationEventDispatcherOwner.current),
            enabled = isActive,
        )
    val pageBackdrop = LocalNavigationShellArgs.current.pageBackdrops.getValue(tab)
    val state =
        viewModel<MainTabPageStateViewModel>(key = "main-tab-${tab.name}") {
            MainTabPageStateViewModel()
        }
    val entrance = state.pageState.skeletonEntrance
    val animate = isActive && LocalCardMotionEnabled.current
    CompositionLocalProvider(
        LocalLifecycleOwner provides lifecycleOwner,
        LocalNavigationEventDispatcherOwner provides dispatcherOwner,
        LocalCardMotionEnabled provides animate,
        LocalAppPageState provides state.pageState,
        LocalSkeletonEntrance provides entrance,
        LocalPageBackdrop provides pageBackdrop,
        LocalBlurBackdrop provides pageBackdrop,
        LocalHeaderEntryKey provides tab,
    ) {
        Box(if (animate) Modifier.recordSkeletonEntrance(entrance) else Modifier) {
            AppRouteContent(route = tab.rootRoute(), navigator = navigator)
        }
    }
}
