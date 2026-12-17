package moe.yumeyuka.yumehub.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.yumeyucca.lucide.Lucide
import io.github.yumeyucca.lucide.MessagesSquare
import moe.yumeyuka.yumehub.core.model.CollaborationKind
import moe.yumeyuka.yumehub.core.model.WorkTarget
import moe.yumeyuka.yumehub.data.api.dto.*
import moe.yumeyuka.yumehub.locale.LocalAppStrings

@Composable
internal fun FeedWorkCard(
    event: FeedEventDto,
    state: FeedCardState?,
    open: (() -> Unit)?,
) {
    val work = state?.work ?: event.workItem() ?: return
    val repository = state?.repository ?: event.repositoryDetails
    val pullRequest = event.isPullRequestWork()
    val number = work.number ?: event.payload.number
    val strings = LocalAppStrings.current
    val discussion = event.payload.discussion != null
    val slug = repository?.fullName ?: event.repo?.name
    val kind = if (pullRequest) CollaborationKind.PullRequest else CollaborationKind.Issue
    val target =
        remember(slug, number, kind, discussion) {
            if (discussion || number == null || slug == null || '/' !in slug) null
            else WorkTarget(slug.substringBefore('/'), slug.substringAfter('/'), number, kind)
        }
    val write = rememberWorkRowProjection(target)
    val merged =
        write.merged || write.confirmed?.merged == true || work.merged || work.mergedAt != null
    val mergedPullRequest =
        pullRequest &&
            (merged ||
                event.sourceType == "MergedPullRequestFeedItem" ||
                event.payload.action == "merged")
    val title =
        write.title
            ?: write.confirmed?.title
            ?: work.title?.takeIf(String::isNotBlank)
            ?: if (discussion) strings.Repository.Discussions
            else strings.Explore.WorkTitle(pullRequest, number)
    FeedDetailCard(
        title = title,
        body = write.body ?: write.confirmed?.body ?: work.body,
        open = open,
        titleMaxLines = 2,
        compactSummary = mergedPullRequest,
        header = {
            RepositoryCardHeading(
                repository = repository,
                fallbackFullName = event.repo?.name,
                number = number.takeUnless { mergedPullRequest },
                trailing =
                    if (mergedPullRequest) null
                    else
                        ({
                            if (discussion) {
                                AppIcon(
                                    Lucide.MessagesSquare,
                                    contentDescription = strings.Repository.Discussions,
                                    size = 20.dp,
                                )
                            } else {
                                workMergeProgress(write.mergePhase)?.let {
                                    Text(it, style = GlasmioTheme.textStyles.caption1)
                                }
                                WorkItemStatusIcon(
                                    kind,
                                    write.state ?: write.confirmed?.state ?: work.state,
                                    work.draft,
                                    merged,
                                )
                            }
                        }),
            )
        },
    )
}

@Composable
internal fun FeedReleaseCard(event: FeedEventDto, repository: RepositoryDto?, open: (() -> Unit)?) {
    val release = event.payload.release ?: return
    val strings = LocalAppStrings.current.Explore
    val title = release.name?.takeIf { it.isNotBlank() } ?: release.tagName ?: strings.ReleaseTitle
    FeedDetailCard(
        title = title,
        body = release.body,
        open = open,
        header = {
            RepositoryCardHeading(
                repository = repository,
                fallbackFullName = event.repo?.name,
            )
        },
    )
}

@Composable
private fun FeedDetailCard(
    title: String,
    body: String?,
    open: (() -> Unit)?,
    header: @Composable () -> Unit,
    titleMaxLines: Int = 2,
    compactSummary: Boolean = false,
) {
    val colors = GlasmioTheme.colors
    ActivityCard(
        onClick = open,
        header = header,
        summary = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    title,
                    style = if (compactSummary) workItemTitleStyle() else feedDetailTitleStyle(),
                    color = colors.content,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                // github.com previews the body in an inset box that ends with "Read more".
                body?.takeIf(String::isNotBlank)?.let { preview ->
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(GithubCornerShape)
                            .background(colors.elevatedBackground)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            preview,
                            style = repositoryCardBodyStyle().copy(fontSize = 14.sp, lineHeight = 20.sp),
                            color = colors.content,
                            maxLines = if (compactSummary) 3 else 6,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (open != null) {
                            Text(
                                LocalAppStrings.current.Explore.ReadMore,
                                style =
                                    GlasmioTheme.textStyles.body.copy(
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        textDecoration = TextDecoration.Underline,
                                    ),
                                color = colors.content,
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
internal fun feedDetailTitleStyle() =
    workItemTitleStyle().copy(fontSize = 18.sp, lineHeight = 24.sp)
