package moe.yumeyuka.yumehub.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.yumeyucca.lucide.Building2
import io.github.yumeyucca.lucide.FaceSlightlySmiling
import io.github.yumeyucca.lucide.Lucide
import io.github.yumeyucca.lucide.UsersRound
import moe.yumeyuka.yumehub.data.api.dto.ProfileDto
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.locale.ProfileStrings
import moe.yumeyuka.yumehub.ui.component.AppIcon
import moe.yumeyuka.yumehub.ui.component.GithubTab
import moe.yumeyuka.yumehub.ui.component.GithubTabRow
import moe.yumeyuka.yumehub.ui.component.UserAvatar
import moe.yumeyuka.yumehub.ui.component.githubCard
import moe.yumeyuka.yumehub.ui.component.placeholders.AvatarPlaceholder
import moe.yumeyuka.yumehub.ui.component.placeholders.LoadingContent
import moe.yumeyuka.yumehub.ui.component.placeholders.TextPlaceholder

/** The top of a github.com profile: tabs, avatar beside the name, status, bio and details. */
@Composable
internal fun ProfileHeader(
    profile: ProfileDto?,
    strings: ProfileStrings,
    onEditStatus: () -> Unit,
    onOpenFollowing: () -> Unit,
    onOpenRepositories: (String, Boolean) -> Unit,
    onOpenStarred: (String) -> Unit,
    onOpenOrganizations: (String) -> Unit,
    actions: @Composable () -> Unit,
    showEditStatus: Boolean = true,
    onEditAvatar: (() -> Unit)? = null,
    fallbackAvatarUrl: String? = null,
    fallbackName: String? = null,
    fallbackOrganization: Boolean = false,
) {
    val colors = GlasmioTheme.colors
    val appStrings = LocalAppStrings.current
    val emoji by rememberStatusEmoji(profile?.status?.emoji.orEmpty())
    val name = profile?.name?.takeIf(String::isNotBlank) ?: profile?.login.orEmpty()
    val organization = profile?.isOrganization ?: fallbackOrganization
    val avatarType = if (organization) "Organization" else null
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        GithubTabRow(
            buildList {
                add(GithubTab(appStrings.Repository.Overview, selected = true) {})
                add(
                    GithubTab(
                        strings.Repositories,
                        count = profile?.repositoriesCount?.toString(),
                        onClick = {
                            profile?.let { onOpenRepositories(it.login, it.isOrganization) }
                            Unit
                        },
                    ),
                )
                if (!organization) {
                    add(
                        GithubTab(
                            appStrings.Explore.Stars,
                            count = profile?.starredRepositoriesCount?.toString(),
                            onClick = {
                                profile?.let { onOpenStarred(it.login) }
                                Unit
                            },
                        ),
                    )
                }
            },
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(88.dp)
                    .then(
                        if (onEditAvatar == null) Modifier
                        else
                            Modifier.clickable(
                                onClickLabel = strings.SetAvatar,
                                onClick = onEditAvatar,
                            ),
                    ),
            ) {
                val avatarUrl = profile?.avatarUrl?.takeIf { it.isNotBlank() } ?: fallbackAvatarUrl
                UserAvatar(
                    avatarUrl,
                    profile?.login ?: fallbackName,
                    type = avatarType,
                    size = 88.dp,
                    placeholder = { AvatarPlaceholder(88.dp, type = avatarType) },
                )
            }
            LoadingContent(
                loading = profile == null && fallbackName == null,
                modifier = Modifier.weight(1f),
                placeholder = { TextPlaceholder(height = 22.dp, fraction = 0.7f) },
            ) {
                Column {
                    Text(
                        if (profile == null) fallbackName.orEmpty() else name,
                        color = colors.content,
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    profile?.login?.let {
                        Text(
                            it,
                            color = colors.secondaryContent,
                            fontSize = 20.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Light,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        val message = profile?.status?.message?.takeIf(String::isNotBlank)
        val editable = showEditStatus && profile != null
        if (emoji.isNotBlank() || message != null || editable) {
            Row(
                Modifier.padding(top = 16.dp)
                    .fillMaxWidth()
                    .githubCard()
                    .then(
                        if (editable)
                            Modifier.clickable(
                                onClickLabel = strings.EditStatus,
                                onClick = onEditStatus,
                            )
                        else Modifier,
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (emoji.isNotBlank()) Text(emoji, fontSize = 16.sp)
                else
                    AppIcon(
                        Lucide.FaceSlightlySmiling,
                        contentDescription = null,
                        size = 18.dp,
                        tint = colors.secondaryContent,
                    )
                Text(
                    message ?: if (editable) strings.EditStatus else "",
                    color = if (message == null) colors.secondaryContent else colors.content,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }
        }
        profile?.bio?.trim()?.takeIf(String::isNotEmpty)?.let {
            Text(
                it,
                modifier = Modifier.padding(top = 16.dp),
                color = colors.content,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            )
        }
        if (profile != null) {
            Box(Modifier.padding(top = 12.dp)) { ProfileDetailsSection(profile, strings) }
        }
        if (!organization && profile != null && profile.audienceResolved) {
            Row(
                Modifier.padding(top = 8.dp)
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFollowing)
                    .height(32.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    Lucide.UsersRound,
                    contentDescription = null,
                    size = 16.dp,
                    tint = colors.secondaryContent,
                )
                Text(
                    strings.Audience(profile.followers, profile.following),
                    color = colors.content,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // github.com has no Organizations tab; it lists them in the profile sidebar instead.
        if (!organization && profile != null) {
            Row(
                Modifier.fillMaxWidth()
                    .clickable { onOpenOrganizations(profile.login) }
                    .height(32.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    Lucide.Building2,
                    contentDescription = null,
                    size = 16.dp,
                    tint = colors.secondaryContent,
                )
                Text(
                    strings.Organizations,
                    color = colors.content,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(Modifier.padding(top = 12.dp)) { actions() }
    }
}
