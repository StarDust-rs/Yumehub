package moe.yumeyuka.yumehub.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.yumeyucca.lucide.*
import moe.yumeyuka.yumehub.core.model.CollaborationKind
import moe.yumeyuka.yumehub.core.model.RepositoryActivityKind
import moe.yumeyuka.yumehub.feature.discovery.DiscoveryRoute
import moe.yumeyuka.yumehub.feature.issuesearch.IssueSearchRoute
import moe.yumeyuka.yumehub.feature.profile.ProfileRoute
import moe.yumeyuka.yumehub.feature.profilecollections.ProfileCollectionsRoute
import moe.yumeyuka.yumehub.feature.repositories.MyRepositoriesRoute
import moe.yumeyuka.yumehub.feature.repositoryactivity.RepositoryActivityRoute
import moe.yumeyuka.yumehub.feature.search.ExploreSearchRoute
import moe.yumeyuka.yumehub.feature.settings.SettingsRoute
import moe.yumeyuka.yumehub.feature.starred.StarredRoute
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.component.AppIcon
import moe.yumeyuka.yumehub.ui.component.UserAvatar
import moe.yumeyuka.yumehub.ui.navigation.AppBackHandler
import moe.yumeyuka.yumehub.ui.navigation.AppRoute

private val DrawerShape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
private val DrawerItemShape = RoundedCornerShape(6.dp)

/** The github.com global navigation menu, opened from the header's hamburger button. */
@Composable
internal fun GithubDrawer(
    component: AppNavigationComponent,
    open: Boolean,
    onClose: () -> Unit,
) {
    AppBackHandler(enabled = open, onBack = onClose)
    AnimatedVisibility(visible = open, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(interactionSource = null, indication = null, onClick = onClose),
        )
    }
    AnimatedVisibility(
        visible = open,
        enter = slideInHorizontally { -it },
        exit = slideOutHorizontally { -it },
    ) {
        val args = LocalNavigationShellArgs.current
        val strings = LocalAppStrings.current
        val colors = GlasmioTheme.colors
        val avatars by args.accounts.collectAsStateWithLifecycle()
        val login = args.currentLogin
        fun tab(tab: MainTab) {
            onClose()
            component.openMainTab(tab)
        }
        fun go(route: AppRoute) {
            onClose()
            if (!component.state.locked) component.navigator.push(route)
        }
        Column(
            Modifier.width(288.dp)
                .fillMaxHeight()
                .clip(DrawerShape)
                .background(colors.elevatedBackground)
                // 面板空白处的点击不能落到遮罩上。
                .pointerInput(Unit) {}
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                Modifier.fillMaxWidth()
                    .clip(DrawerItemShape)
                    .clickable(role = Role.Button) { go(ProfileRoute) }
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UserAvatar(
                    (avatars.firstOrNull { it.login == login } ?: avatars.firstOrNull())?.avatarUrl,
                    login,
                    size = 32.dp,
                )
                Text(
                    login,
                    color = colors.content,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DrawerDivider()
            DrawerItem(Lucide.House, strings.Home.Title) { tab(MainTab.Home) }
            DrawerItem(Lucide.Activity, strings.Explore.Title) { tab(MainTab.Explore) }
            DrawerItem(Lucide.Inbox, strings.Notifications.Title) { tab(MainTab.Notifications) }
            DrawerDivider()
            DrawerItem(Lucide.CircleDot, strings.Home.Issues) {
                go(IssueSearchRoute(CollaborationKind.Issue))
            }
            DrawerItem(Lucide.GitPullRequest, strings.Home.PullRequests) {
                go(IssueSearchRoute(CollaborationKind.PullRequest))
            }
            DrawerItem(Lucide.BookMarked, strings.Home.Repositories) { go(MyRepositoriesRoute) }
            DrawerItem(Lucide.Star, strings.Home.Starred) { go(StarredRoute) }
            DrawerItem(Lucide.Building2, strings.Home.Organizations) {
                go(ProfileCollectionsRoute(login, ProfileCollectionsRoute.Kind.Organizations))
            }
            DrawerItem(Lucide.FolderKanban, strings.Home.Projects) {
                go(RepositoryActivityRoute(login, "", RepositoryActivityKind.PersonalProjects))
            }
            DrawerItem(Lucide.MessagesSquare, strings.Home.Discussions) {
                go(RepositoryActivityRoute(login, "", RepositoryActivityKind.PersonalDiscussions))
            }
            DrawerDivider()
            DrawerItem(Lucide.Search, strings.Common.Search) { go(ExploreSearchRoute) }
            DrawerItem(Lucide.Flame, strings.Explore.Trending) { go(DiscoveryRoute.Trending) }
            DrawerItem(Lucide.Sparkles, strings.Explore.Featured) { go(DiscoveryRoute.Featured) }
            DrawerItem(Lucide.UserRound, strings.Profile.Title) { go(ProfileRoute) }
            DrawerItem(Lucide.Settings, strings.Profile.Settings) { go(SettingsRoute) }
        }
    }
}

@Composable
private fun DrawerItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = GlasmioTheme.colors
    Row(
        Modifier.fillMaxWidth()
            .clip(DrawerItemShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(icon, contentDescription = null, size = 17.dp, tint = colors.secondaryContent)
        Text(label, color = colors.content, fontSize = 14.sp)
    }
}

@Composable
private fun DrawerDivider() {
    Box(
        Modifier.padding(vertical = 6.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(GlasmioTheme.colors.separator),
    )
}
