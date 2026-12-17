package moe.yumeyuka.yumehub.feature.profile

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import moe.yumeyuka.yumehub.core.model.GithubWebOrigin
import moe.yumeyuka.yumehub.data.cache.DataDomain
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.component.GithubButton
import moe.yumeyuka.yumehub.ui.component.ReadFailureState
import moe.yumeyuka.yumehub.ui.component.isEmptyStateNetworkFailure
import moe.yumeyuka.yumehub.ui.navigation.AppPage
import moe.yumeyuka.yumehub.ui.navigation.AppRoute
import moe.yumeyuka.yumehub.ui.navigation.PageRefreshEffect
import moe.yumeyuka.yumehub.ui.platform.rememberExternalUriHandler
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

data class UserProfileRoute(
    val login: String,
    val avatarUrl: String? = null,
    val name: String? = null,
    val nodeId: String? = null,
    val instance: String = java.util.UUID.randomUUID().toString(),
    val organization: Boolean = false,
) : AppRoute

@Composable
fun UserProfilePage(
    login: String,
    avatarUrl: String? = null,
    name: String? = null,
    nodeId: String? = null,
    onOpenFollowing: (String) -> Unit,
    onOpenRepositories: (String, Boolean) -> Unit,
    onOpenStarred: (String) -> Unit,
    onOpenOrganizations: (String) -> Unit,
    organization: Boolean = false,
) {
    val strings = LocalAppStrings.current
    val viewModel: UserProfileViewModel =
        koinViewModel(parameters = { parametersOf(login, nodeId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    PageRefreshEffect(
        viewModel,
        DataDomain.Profile,
        DataDomain.Relationships,
        refreshOnFirstActivation = false,
        enabled = !state.followSubmitting,
        onRefresh = viewModel::load,
    )
    val targetLogin = state.profile?.login ?: login
    val openExternal = rememberExternalUriHandler()
    val context = LocalContext.current
    LaunchedEffect(viewModel, context) {
        viewModel.followMessages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
    val readmeDocument = rememberProfileReadmeDocument(state.profile)
    AppPage(
        title = targetLogin.ifBlank { strings.Profile.ProfileLink },
        smallTitle = targetLogin.ifBlank { strings.Profile.ProfileLink },
        showTitle = false,
        horizontalPadding = 16.dp,
        itemSpacing = 0.dp,
        actions = {
            UserProfileActions(
                visible = !viewModel.isSelf && !state.unavailable && targetLogin.isNotBlank(),
                state = state,
                strings = strings.Profile,
                onToggleFollowing = viewModel::toggleFollowing,
                onReport = {
                    openExternal(
                        Uri.parse("$GithubWebOrigin/contact/report-abuse")
                            .buildUpon()
                            .appendQueryParameter("report", targetLogin)
                            .toString(),
                    )
                },
            )
        },
    ) {
        val current = state.profile
        if (current == null && (state.failure != null || state.unavailable)) {
            item(key = "profile-error") {
                ReadFailureState(
                    offline = state.failure?.isEmptyStateNetworkFailure() == true,
                    message = strings.Profile.LoadFailed,
                    retry = viewModel::load,
                    modifier = Modifier.fillParentMaxHeight(),
                )
            }
        }
        if (current != null || state.failure == null && !state.unavailable) {
            item(key = "profile-header") {
                ProfileHeader(
                    current,
                    strings.Profile,
                    {},
                    { current?.login?.let(onOpenFollowing) },
                    onOpenRepositories,
                    onOpenStarred,
                    onOpenOrganizations,
                    actions = {
                        if (!viewModel.isSelf && current?.isOrganization != true) {
                            val following = state.following == true
                            val explore = strings.Explore
                            GithubButton(
                                text =
                                    if (following) explore.Unfollow else strings.Profile.FollowUser,
                                modifier = Modifier.fillMaxWidth(),
                                enabled =
                                    state.following != null &&
                                        current?.nodeId != null &&
                                        !state.unavailable &&
                                        !state.followSubmitting,
                                onClick = viewModel::toggleFollowing,
                            )
                        }
                    },
                    showEditStatus = false,
                    fallbackAvatarUrl = avatarUrl,
                    fallbackName = name ?: login.takeIf { it.isNotBlank() },
                    fallbackOrganization = organization,
                )
            }
            profileContributionItem(current)
            profileReadmeItems(
                current,
                readmeDocument,
                state.readmeRetrying,
                viewModel::retryReadme,
            )
        }
    }
}
