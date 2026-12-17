package moe.yumeyuka.yumehub.feature.workdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import moe.yumeyuka.yumehub.core.model.GithubWebOrigin
import moe.yumeyuka.yumehub.data.api.dto.CollaborationItemDto
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.component.GithubCornerShape
import moe.yumeyuka.yumehub.ui.component.GithubLinkText
import moe.yumeyuka.yumehub.ui.component.UserAvatar
import moe.yumeyuka.yumehub.ui.component.formatRelativeTime
import moe.yumeyuka.yumehub.ui.component.profileUrl
import moe.yumeyuka.yumehub.ui.component.repositoryUrl
import moe.yumeyuka.yumehub.ui.platform.rememberPageLinkHandler

/**
 * The lines github.com puts above the status box of an issue or pull request: owner/repository,
 * who opened it and when, and for pull requests the base and head branches. Every name is a link.
 */
@Composable
internal fun WorkDetailContext(
    entry: CollaborationItemDto,
    owner: String,
    name: String,
    isPullRequest: Boolean,
) {
    val colors = GlasmioTheme.colors
    val strings = LocalAppStrings.current
    val open = rememberPageLinkHandler()
    val createdAt =
        remember(entry.createdAt, strings.Notifications) {
            formatRelativeTime(entry.createdAt, strings.Notifications)
        }
    DisableSelection {
        Column(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GithubLinkText(
                    owner,
                    profileUrl(owner),
                    color = colors.secondaryContent,
                    fontWeight = FontWeight.Normal,
                )
                Text(" / ", color = colors.secondaryContent, fontSize = 14.sp)
                GithubLinkText(name, repositoryUrl(owner, name))
            }
            val author = entry.user
            val login = author?.login?.takeIf(String::isNotBlank)
            if (author != null && login != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    UserAvatar(
                        url = author.avatarUrl,
                        login = login,
                        type = author.type,
                        modifier = Modifier.clickable(role = Role.Button) { open(profileUrl(login)) },
                        size = 20.dp,
                    )
                    GithubLinkText(login, profileUrl(login))
                    createdAt?.let { Text(it, color = colors.secondaryContent, fontSize = 12.sp, maxLines = 1) }
                }
            }
            val head = entry.headRefName
            val base = entry.baseRefName
            if (isPullRequest && head != null && base != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BranchChip(base, "$GithubWebOrigin/$owner/$name/tree/$base")
                    Text("←", color = colors.secondaryContent, fontSize = 14.sp)
                    BranchChip(head, null)
                    entry.commitCount?.let {
                        Text(
                            LocalAppStrings.current.WorkDetail.CommitCount(it),
                            color = colors.secondaryContent,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** The blue monospace pill github.com draws branch names in. */
@Composable
private fun BranchChip(branch: String, url: String?) {
    val open = rememberPageLinkHandler()
    val accent = GlasmioTheme.colors.accent
    Text(
        branch,
        modifier =
            Modifier.clip(GithubCornerShape)
                .background(accent.copy(alpha = 0.12f))
                .then(if (url != null) Modifier.clickable(role = Role.Button) { open(url) } else Modifier)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        color = accent,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
