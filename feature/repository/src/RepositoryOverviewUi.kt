package moe.yumeyuka.yumehub.feature.repository

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt
import moe.yumeyuka.yumehub.data.repository.RepositoryLanguage
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.yumeyucca.lucide.*
import java.util.Locale
import moe.yumeyuka.yumehub.core.model.GithubWebOrigin
import moe.yumeyuka.yumehub.data.api.dto.RepositoryDto
import moe.yumeyuka.yumehub.data.cache.WritePhase
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.component.AppIcon
import moe.yumeyuka.yumehub.ui.component.GithubButton
import moe.yumeyuka.yumehub.ui.component.GithubCornerShape
import moe.yumeyuka.yumehub.ui.component.GithubDivider
import moe.yumeyuka.yumehub.ui.component.GithubLinkText
import moe.yumeyuka.yumehub.ui.component.openOnClick
import moe.yumeyuka.yumehub.ui.component.profileUrl
import moe.yumeyuka.yumehub.ui.component.GithubTab
import moe.yumeyuka.yumehub.ui.component.GithubTabRow
import moe.yumeyuka.yumehub.ui.component.MaterialFileIcon
import moe.yumeyuka.yumehub.ui.component.UserAvatar
import moe.yumeyuka.yumehub.ui.component.formatRelativeTime
import moe.yumeyuka.yumehub.ui.component.githubCard
import moe.yumeyuka.yumehub.ui.platform.rememberPageLinkHandler

/** github.com prints large counts as 11.7k. */
private fun compactCount(value: Int): String =
    if (value < 1000) value.toString()
    else String.format(Locale.US, "%.1f", value / 1000.0).removeSuffix(".0") + "k"

/** Tabs, repository name, Watch / Fork / Star and the About section. */
@Composable
internal fun RepositoryWebHeader(
    repository: RepositoryDto,
    state: RepositoryOverviewState,
    description: String?,
    enabled: Boolean,
    onToggleStar: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenReadme: () -> Unit,
    onOpenIssues: (() -> Unit)?,
    onOpenPullRequests: (() -> Unit)?,
    onExternal: (String) -> Unit,
    onOpenLicense: () -> Unit,
) {
    val strings = LocalAppStrings.current.Repository
    val colors = GlasmioTheme.colors
    val overview = state.overview
    val open = rememberPageLinkHandler()
    fun openActivity(path: String) {
        repository.fullName?.let { open("$GithubWebOrigin/$it/$path") }
    }
    var more by rememberSaveable(repository.fullName) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        GithubTabRow(
            buildList {
                add(GithubTab(strings.Code, selected = true) {})
                if (onOpenIssues != null && overview?.issuesEnabled != false)
                    add(
                        GithubTab(
                            strings.Issues,
                            count = overview?.issues?.let(::compactCount),
                            onClick = onOpenIssues,
                        ),
                    )
                if (onOpenPullRequests != null)
                    add(
                        GithubTab(
                            strings.PullRequests,
                            count = overview?.pullRequests?.let(::compactCount),
                            onClick = onOpenPullRequests,
                        ),
                    )
                if (overview != null)
                    add(
                        GithubTab(
                            strings.More,
                            icon = if (more) Lucide.ChevronUp else Lucide.ChevronDown,
                        ) {
                            more = !more
                        },
                    )
            },
        )
        if (more && overview != null) {
            Column(Modifier.padding(top = 8.dp).fillMaxWidth().githubCard().padding(4.dp)) {
                if (overview.releases > 0)
                    MoreRow(Lucide.Tag, "${strings.Releases}  ${overview.releases}") {
                        onExternal("releases")
                    }
                if (overview.hasWorkflows)
                    MoreRow(Lucide.CirclePlay, strings.ActionsTitle) { openActivity("actions") }
                if (overview.discussionsEnabled)
                    MoreRow(Lucide.MessagesSquare, "${strings.Discussions}  ${overview.discussions}") {
                        openActivity("discussions")
                    }
                if (overview.hasProjects)
                    MoreRow(Lucide.Columns3, strings.Projects) { openActivity("projects") }
                if (overview.hasContributors)
                    MoreRow(Lucide.UsersRound, strings.Contributors) {
                        openActivity("graphs/contributors")
                    }
                if (overview.watchers > 0)
                    MoreRow(Lucide.Eye, "${strings.Watchers}  ${overview.watchers}") {
                        openActivity("watchers")
                    }
            }
        }

        Row(
            Modifier.padding(top = 16.dp)
                .fillMaxWidth()
                .clip(GithubCornerShape)
                .clickable(onClick = onOpenInfo)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val ownerLogin = repository.owner?.login
            UserAvatar(
                url = repository.owner?.avatarUrl,
                login = ownerLogin,
                type = repository.owner?.type,
                modifier = Modifier.openOnClick(ownerLogin?.let(::profileUrl)),
                size = 24.dp,
            )
            // github.com shows "owner / repository"; the owner opens the profile, the rest the info sheet.
            if (ownerLogin != null) {
                GithubLinkText(
                    ownerLogin,
                    profileUrl(ownerLogin),
                    modifier = Modifier.weight(1f, fill = false),
                    color = colors.secondaryContent,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Normal,
                )
                Text("/", color = colors.secondaryContent, fontSize = 20.sp)
            }
            Text(
                repository.name.orEmpty(),
                modifier = Modifier.weight(1f, fill = false),
                color = colors.content,
                fontSize = 20.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (repository.private == true) strings.Private else strings.Public,
                modifier =
                    Modifier.border(1.dp, colors.separator, CircleShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                color = colors.secondaryContent,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }

        val stars = overview?.stars ?: repository.stargazersCount
        val forks = overview?.forks ?: repository.forksCount
        val starred = overview?.starred == true
        Row(
            Modifier.padding(top = 12.dp).fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GithubButton(
                text = strings.Watch,
                icon = Lucide.Eye,
                count = overview?.watchers?.let(::compactCount),
                trailingIcon = Lucide.ChevronDown,
                enabled = enabled,
                onClick = onOpenNotifications,
            )
            GithubButton(
                text = strings.Fork,
                icon = Lucide.BookCopy,
                count = forks?.let(::compactCount),
                enabled = enabled,
                onClick = { onExternal("fork") },
            )
            GithubButton(
                text = if (starred) LocalAppStrings.current.Home.Starred else strings.Star,
                icon = Lucide.Star,
                count = stars?.let(::compactCount),
                enabled = enabled && state.coordinatorReady && overview != null,
                onClick = onToggleStar,
            )
        }
        val common = LocalAppStrings.current.Common
        val status =
            when (state.starPhase) {
                WritePhase.PENDING -> common.MutationPending
                WritePhase.UNCERTAIN -> "${common.MutationUncertain} · ${common.MutationReconcile}"
                else -> null
            }
        if (status != null)
            Text(
                status,
                modifier = Modifier.padding(top = 6.dp),
                color = colors.secondaryContent,
                fontSize = 12.sp,
            )

        GithubDivider(Modifier.padding(top = 16.dp))
        Text(
            strings.About,
            modifier = Modifier.padding(top = 16.dp),
            color = colors.content,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold,
        )
        description?.let {
            Text(
                it,
                modifier = Modifier.padding(top = 8.dp),
                color = colors.content,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            )
        }
        overview?.topics?.takeIf { it.isNotEmpty() }?.let { topics ->
            RepositoryTopics(topics) { open("$GithubWebOrigin/topics/$it") }
        }
        Column(
            Modifier.padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            overview?.homepage?.let { homepage ->
                AboutRow(
                    Lucide.Link,
                    homepage.removePrefix("https://").removePrefix("http://").trimEnd('/'),
                    strong = true,
                ) {
                    onExternal(
                        if (homepage.startsWith("http://") || homepage.startsWith("https://"))
                            homepage
                        else "https://$homepage",
                    )
                }
            }
            overview?.forkParent?.let { parent ->
                AboutRow(Lucide.GitBranch, "${strings.ForkedFrom} ${parent.login}") {
                    open(parent.url)
                }
            }
            AboutRow(Lucide.BookOpen, strings.Readme, onClick = onOpenReadme)
            overview?.license?.let { AboutRow(Lucide.Scale, it, onClick = onOpenLicense) }
            AboutRow(Lucide.Activity, strings.Activity) { onExternal("activity") }
            if (stars != null)
                AboutRow(Lucide.Star, "${compactCount(stars)} ${strings.Stars}") {
                    openActivity("stargazers")
                }
            if (overview != null)
                AboutRow(Lucide.Eye, "${compactCount(overview.watchers)} ${strings.Watchers}") {
                    openActivity("watchers")
                }
            if (forks != null)
                AboutRow(Lucide.BookCopy, "${compactCount(forks)} ${strings.Forks}") {
                    openActivity("forks")
                }
            overview?.commits?.let {
                AboutRow(Lucide.GitCommitHorizontal, "${compactCount(it)} ${strings.Commits}") {
                    openActivity("commits")
                }
            }
            overview?.latestRelease?.let { release ->
                val notifications = LocalAppStrings.current.Notifications
                val age = formatRelativeTime(release.publishedAt, notifications)
                AboutRow(
                    Lucide.Tag,
                    listOfNotNull("${strings.LatestRelease}: ${release.tag}", age)
                        .joinToString(" · "),
                    strong = true,
                ) {
                    open(release.url)
                }
            }
        }
        overview?.languages?.takeIf { it.isNotEmpty() }?.let { RepositoryLanguages(it) }
        GithubDivider(Modifier.padding(top = 16.dp))
    }
}

/** The blue topic pills under the description. */
@Composable
private fun RepositoryTopics(topics: List<String>, onTopic: (String) -> Unit) {
    val accent = GlasmioTheme.colors.accent
    FlowRow(
        Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        topics.forEach { topic ->
            Text(
                topic,
                modifier =
                    Modifier.clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f))
                        .clickable(role = Role.Button) { onTopic(topic) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** github.com's language bar and legend. */
@Composable
private fun RepositoryLanguages(languages: List<RepositoryLanguage>) {
    val colors = GlasmioTheme.colors
    val shades =
        remember(languages) {
            languages.map { language ->
                language.color
                    ?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
                    ?: Color.Gray
            }
        }
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            LocalAppStrings.current.Repository.Languages,
            color = colors.content,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            languages.forEachIndexed { index, language ->
                Box(
                    Modifier.weight(language.share.coerceAtLeast(0.005f))
                        .fillMaxHeight()
                        .background(shades[index]),
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            languages.forEachIndexed { index, language ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(shades[index]))
                    Text(language.name, color = colors.content, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${(language.share * 1000).roundToInt() / 10f}%",
                        color = colors.secondaryContent,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(icon, contentDescription = null, size = 16.dp, tint = GlasmioTheme.colors.secondaryContent)
        Text(label, color = GlasmioTheme.colors.content, fontSize = 14.sp)
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    label: String,
    strong: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(icon, contentDescription = null, size = 16.dp, tint = colors.secondaryContent)
        Text(
            label,
            color = if (strong) colors.accent else colors.secondaryContent,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Branch picker, the blue Code button and the root file listing. */
@Composable
internal fun RepositoryWebFiles(
    state: RepositoryDetailUiState,
    currentRef: String?,
    enabled: Boolean,
    onSwitchRef: (String) -> Unit,
    onLoadRefs: () -> Unit,
    onBrowseFiles: () -> Unit,
    onOpenEntry: (path: String, directory: Boolean) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = GlasmioTheme.colors
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RepositoryRefSelector(
                state.refs,
                currentRef.orEmpty(),
                enabled,
                onSwitchRef,
                onLoadRefs,
                trigger = { open ->
                    GithubButton(
                        text =
                            currentRef
                                ?.removePrefix("refs/heads/")
                                ?.removePrefix("refs/tags/")
                                ?: strings.Repository.ChooseRef,
                        icon = Lucide.GitBranch,
                        trailingIcon = Lucide.ChevronDown,
                        enabled = enabled,
                        onClick = open,
                    )
                },
            )
            GithubButton(
                text = strings.Repository.Code,
                icon = Lucide.CodeXml,
                trailingIcon = Lucide.ChevronDown,
                primary = true,
                enabled = enabled,
                onClick = onBrowseFiles,
            )
        }
        val files = state.files
        if (files != null && files.entries.isNotEmpty()) {
            Column(Modifier.padding(top = 16.dp).fillMaxWidth().githubCard()) {
                files.commit?.let { commit ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UserAvatar(
                            commit.avatarUrl,
                            commit.authorLogin,
                            modifier = Modifier.openOnClick(commit.authorLogin?.let(::profileUrl)),
                            size = 20.dp,
                        )
                        Text(
                            commit.authorLogin ?: commit.authorName.orEmpty(),
                            modifier = Modifier.openOnClick(commit.authorLogin?.let(::profileUrl)),
                            color = colors.content,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Text(
                            commit.message,
                            modifier = Modifier.weight(1f),
                            color = colors.secondaryContent,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        formatRelativeTime(commit.committedDate, strings.Notifications)?.let {
                            Text(it, color = colors.secondaryContent, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    GithubDivider()
                }
                // github.com lists the first nine entries and folds the rest behind "Show all files".
                var showAll by rememberSaveable(currentRef) { mutableStateOf(false) }
                val shown =
                    if (showAll) files.entries else files.entries.take(RootEntryPreviewCount)
                shown.forEachIndexed { index, entry ->
                    if (index > 0) GithubDivider()
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(enabled = enabled && !entry.submodule) {
                                onOpenEntry(entry.path, entry.directory)
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MaterialFileIcon(
                            name = entry.name,
                            directory = entry.directory || entry.submodule,
                            path = entry.path,
                            size = 20.dp,
                        )
                        Text(
                            entry.name,
                            modifier = Modifier.weight(1f),
                            color = colors.content,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        formatRelativeTime(files.updatedAt[entry.path], strings.Notifications)?.let {
                            Text(it, color = colors.secondaryContent, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
                if (!showAll && files.entries.size > RootEntryPreviewCount) {
                    GithubDivider()
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(role = Role.Button) { showAll = true }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(
                            Lucide.ChevronDown,
                            contentDescription = null,
                            size = 16.dp,
                            tint = colors.secondaryContent,
                        )
                        Text(
                            strings.Repository.ViewAllFiles,
                            color = colors.accent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

/** How many root entries the repository page shows before "Show all files". */
private const val RootEntryPreviewCount = 9
