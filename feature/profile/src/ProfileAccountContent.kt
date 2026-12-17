package moe.yumeyuka.yumehub.feature.profile

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.yumeyucca.lucide.*
import moe.yumeyuka.yumehub.core.model.GithubWebOrigin
import moe.yumeyuka.yumehub.data.api.dto.ProfileDto
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.locale.ProfileStrings
import moe.yumeyuka.yumehub.ui.component.*
import moe.yumeyuka.yumehub.ui.component.placeholders.*
import moe.yumeyuka.yumehub.ui.platform.rememberExternalUriHandler

/** 资料头部（含标签与操作按钮）、贡献图与直接渲染的 README。 */
internal fun LazyListScope.ProfileAccountContent(
    state: ProfileUiState,
    strings: ProfileStrings,
    readmeDocument: MarkdownBlockDocument?,
    readmeRetrying: Boolean,
    onRetryProfile: () -> Unit,
    onRetryReadme: () -> Unit,
    onEditStatus: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFollowing: () -> Unit,
    onOpenRepositories: (String, Boolean) -> Unit,
    onOpenStarred: (String) -> Unit,
    onOpenOrganizations: (String) -> Unit,
) {
    val content = state as? ProfileUiState.Content
    val profile = content?.profile
    if (state is ProfileUiState.Error) {
        item(key = "profile-actions") { ProfileSelfButtons(strings, onEditProfile, onOpenSettings) }
        item(key = "profile-error") {
            ReadFailureState(
                offline = state.cause.isEmptyStateNetworkFailure(),
                message = strings.LoadFailed,
                retry = onRetryProfile,
                modifier = Modifier.fillParentMaxHeight(),
            )
        }
    }
    if (state !is ProfileUiState.Error) {
        item(key = "profile-header") {
            val openExternal = rememberExternalUriHandler()
            ProfileHeader(
                profile,
                strings,
                onEditStatus,
                onOpenFollowing,
                onOpenRepositories,
                onOpenStarred,
                onOpenOrganizations,
                actions = { ProfileSelfButtons(strings, onEditProfile, onOpenSettings) },
                onEditAvatar = { openExternal("$GithubWebOrigin/settings/profile") },
            )
        }
        profileContributionItem(profile)
        profileReadmeItems(profile, readmeDocument, readmeRetrying, onRetryReadme)
    }
}

@Composable
private fun ProfileSelfButtons(
    strings: ProfileStrings,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GithubButton(
            text = strings.EditProfile,
            icon = Lucide.Pencil,
            modifier = Modifier.weight(1f),
            onClick = onEditProfile,
        )
        GithubButton(
            text = strings.Settings,
            icon = Lucide.Settings,
            modifier = Modifier.weight(1f),
            onClick = onOpenSettings,
        )
    }
}

/** Company, location and links as plain icon rows, as in the github.com profile sidebar. */
@Composable
internal fun ProfileDetailsSection(
    profile: ProfileDto,
    strings: ProfileStrings,
) {
    val open = rememberExternalUriHandler()
    Column {
        profile.company
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { ProfileDetailRow(it, Lucide.Building2) }
        profile.location
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { ProfileDetailRow(it, Lucide.MapPin) }
        if (profile.isHireable) ProfileDetailRow(strings.Hireable, Lucide.Briefcase)
        profile.email
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { address ->
                ProfileDetailRow(address, Lucide.Mail) {
                    open(Uri.fromParts("mailto", address, null).toString())
                }
            }
        val seen = mutableSetOf<String>()
        profile.websiteUrl
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { site ->
                val url = profileWebUrl(site)
                if (url != null) seen.add(socialKey(url))
                ProfileDetailRow(site, Lucide.Link, onClick = url?.let { { open(it) } })
            }
        profile.twitterUsername
            ?.takeIf { it.matches(Regex("[A-Za-z0-9_]{1,15}")) }
            ?.let { handle ->
                seen.add("https://x.com/$handle")
                seen.add("https://twitter.com/$handle")
                ProfileDetailRow("@$handle", Lucide.AtSign) { open("https://x.com/$handle") }
            }
        profile.socialAccounts.forEach { account ->
            val url = profileWebUrl(account.url)
            if (url != null && seen.add(socialKey(url))) {
                ProfileDetailRow(url, Lucide.Link) { open(url) }
            }
        }
    }
}

@Composable
internal fun rememberProfileReadmeDocument(profile: ProfileDto?): MarkdownBlockDocument? {
    val readme = profile?.readmeHtml?.takeIf(String::isNotBlank)
    val repositoryUrl = profile?.let {
        "$GithubWebOrigin/${it.login}/${if (it.isOrganization) ".github" else it.login}"
    }
    val pageUrl = profile?.let {
        val path = it.readmePath ?: if (it.isOrganization) "profile/README.md" else "README.md"
        "$repositoryUrl/blob/HEAD/${Uri.encode(path, "/")}"
    }
    return rememberMarkdownBlockDocument(
        text = "",
        enabled = readme != null,
        pageUrl = pageUrl,
        repositoryRootUrl = repositoryUrl,
        html = readme,
        readme = true,
        transparentBackground = true,
    )
}

/** README 正文：官方 HTML 按顶层块虚拟化渲染，走共享阅读分组。 */
internal fun LazyListScope.profileReadmeItems(
    profile: ProfileDto?,
    readmeDocument: MarkdownBlockDocument?,
    retrying: Boolean,
    onRetry: () -> Unit,
) {
    val readme = profile?.readmeHtml?.takeIf(String::isNotBlank)
    if (profile != null && readme == null) {
        if (!profile.readmeResolved) {
            item(key = "profile-readme:retry") {
                val strings = LocalAppStrings.current
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = strings.Profile.ReadmeLoadFailed,
                        detail = strings.Common.Retry,
                        systemName = null,
                        enabled = !retrying,
                        onClick = onRetry,
                    )
                }
            }
        }
        return
    }
    markdownReadingGroup(
        keyPrefix = "profile-readme",
        document = readmeDocument,
        loading = profile == null,
        placeholder = { ReadmePlaceholder() },
    )
}

@Composable
private fun ProfileDetailRow(
    title: String,
    icon: ImageVector,
    onClick: (() -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppIcon(icon, contentDescription = null, size = 16.dp, tint = colors.secondaryContent)
        Text(
            title,
            modifier = Modifier.weight(1f),
            style = GlasmioTheme.textStyles.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
