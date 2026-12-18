package moe.yumeyuka.yumehub.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import moe.yumeyuka.yumehub.core.model.CollaborationKind
import moe.yumeyuka.yumehub.core.model.WorkTarget
import moe.yumeyuka.yumehub.data.api.dto.*
import moe.yumeyuka.yumehub.data.repository.GithubReactionContent
import moe.yumeyuka.yumehub.data.repository.GithubReactionGroup
import moe.yumeyuka.yumehub.data.repository.GithubReactionUpdates
import moe.yumeyuka.yumehub.locale.LocalAppStrings

/** 富文本预览的最大高度；超出部分渐隐并出现“阅读更多”，不会在块中间截断标记。 */
private val FeedPreviewMaxHeight = 220.dp
private val FeedPreviewFadeHeight = 40.dp

@Composable
internal fun FeedWorkCard(
    event: FeedEventDto,
    state: FeedCardState?,
    open: (() -> Unit)?,
    reactionUpdates: GithubReactionUpdates?,
    onReact: (GithubReactionContent, Boolean) -> Unit,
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
        bodyHtml = work.bodyHtml.takeIf { discussion },
        pageUrl = repository?.htmlUrl,
        open = open,
        titleMaxLines = 2,
        compactSummary = mergedPullRequest,
        reactions =
            feedReactionBar(
                work.id.takeIf { discussion },
                work.reactions,
                work.viewerCanReact,
                reactionUpdates,
                onReact,
            ),
        // 讨论的仓库与分类已在卡片头部，标题直接作为内容首行。
        header =
            if (discussion) null
            else
                ({
                    RepositoryCardHeading(
                        repository = repository,
                        fallbackFullName = event.repo?.name,
                        number = number.takeUnless { mergedPullRequest },
                        trailing =
                            if (mergedPullRequest) null
                            else
                                ({
                                    workMergeProgress(write.mergePhase)?.let {
                                        Text(it, style = GlasmioTheme.textStyles.caption1)
                                    }
                                    WorkItemStatusIcon(
                                        kind,
                                        write.state ?: write.confirmed?.state ?: work.state,
                                        work.draft,
                                        merged,
                                    )
                                }),
                    )
                }),
    )
}

@Composable
internal fun FeedReleaseCard(
    event: FeedEventDto,
    repository: RepositoryDto?,
    open: (() -> Unit)?,
    reactionUpdates: GithubReactionUpdates?,
    onReact: (GithubReactionContent, Boolean) -> Unit,
) {
    val release = event.payload.release ?: return
    val strings = LocalAppStrings.current.Explore
    val title = release.name?.takeIf { it.isNotBlank() } ?: release.tagName ?: strings.ReleaseTitle
    FeedDetailCard(
        title = title,
        body = release.body,
        bodyHtml = release.bodyHtml,
        pageUrl = repository?.htmlUrl ?: release.htmlUrl,
        open = open,
        // 仓库身份已在卡片头部，标题直接作为内容首行。
        header = null,
        reactions =
            feedReactionBar(
                release.id,
                release.reactions,
                release.viewerCanReact,
                reactionUpdates,
                onReact,
            ),
    )
}

/** 没有反应且当前用户不能反应时不占位，避免卡片多出空白间距。 */
private fun feedReactionBar(
    subjectId: String?,
    reactions: List<GithubReactionGroup>,
    canReact: Boolean,
    updates: GithubReactionUpdates?,
    onReact: (GithubReactionContent, Boolean) -> Unit,
): (@Composable () -> Unit)? =
    if (subjectId == null || updates == null || !(canReact || reactions.isNotEmpty())) null
    else
        ({
            ReactionBar(
                subjectKey = subjectId,
                sourceReactions = reactions,
                canReact = canReact,
                enabled = true,
                contentPadding = PaddingValues(),
                updates = updates,
                onToggle = onReact,
            )
        })

@Composable
private fun FeedDetailCard(
    title: String,
    body: String?,
    bodyHtml: String?,
    pageUrl: String?,
    open: (() -> Unit)?,
    header: (@Composable () -> Unit)?,
    reactions: (@Composable () -> Unit)?,
    titleMaxLines: Int = 2,
    compactSummary: Boolean = false,
) {
    val colors = GlasmioTheme.colors
    val titleText: @Composable () -> Unit = {
        Text(
            title,
            style = if (compactSummary) workItemTitleStyle() else feedDetailTitleStyle(),
            color = colors.content,
            fontWeight = FontWeight.SemiBold,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
    val preview: (@Composable () -> Unit)? =
        if (body.isNullOrBlank() && bodyHtml.isNullOrBlank()) null
        else
            ({
                FeedBodyPreview(
                    text = body,
                    html = bodyHtml,
                    pageUrl = pageUrl,
                    open = open,
                    plainMaxLines = if (compactSummary) 3 else 6,
                )
            })
    if (header == null) {
        ActivityCard(onClick = open, header = titleText, summary = preview, metadata = reactions)
    } else {
        ActivityCard(
            onClick = open,
            header = header,
            summary = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    titleText()
                    preview?.invoke()
                }
            },
            metadata = reactions,
        )
    }
}

/**
 * github.com 把正文预览放在内嵌框里：富文本（标题、列表、链接）交给原生 Markdown 渲染器，超过
 * [FeedPreviewMaxHeight] 时整块渐隐并以“阅读更多”收尾；没有 HTML 的议题与合并请求仍显示纯文本摘要。
 */
@Composable
private fun FeedBodyPreview(
    text: String?,
    html: String?,
    pageUrl: String?,
    open: (() -> Unit)?,
    plainMaxLines: Int,
) {
    val colors = GlasmioTheme.colors
    val rich = !html.isNullOrBlank()
    var overflow by remember(html) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth()
            .clip(GithubCornerShape)
            .background(colors.elevatedBackground)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (rich) {
            val density = LocalDensity.current
            val maxHeight = with(density) { FeedPreviewMaxHeight.roundToPx() }
            val fadeHeight = with(density) { FeedPreviewFadeHeight.toPx() }
            val fadeColor = colors.elevatedBackground
            Box(
                Modifier.fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable =
                            measurable.measure(
                                constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                            )
                        overflow = placeable.height > maxHeight
                        layout(placeable.width, minOf(placeable.height, maxHeight)) {
                            placeable.place(0, 0)
                        }
                    }
                    .clipToBounds()
                    .drawWithContent {
                        drawContent()
                        if (overflow) {
                            val top = (size.height - fadeHeight).coerceAtLeast(0f)
                            drawRect(
                                brush =
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, fadeColor),
                                        startY = top,
                                        endY = size.height,
                                    ),
                                topLeft = Offset(0f, top),
                                size = Size(size.width, size.height - top),
                            )
                        }
                    },
            ) {
                MarkdownBody(
                    text = text.orEmpty(),
                    html = html,
                    pageUrl = pageUrl,
                    transparentBackground = true,
                    compactBodyTypography = true,
                )
            }
        } else {
            Text(
                text.orEmpty(),
                style = repositoryCardBodyStyle().copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = colors.content,
                maxLines = plainMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (open != null && (overflow || !rich)) {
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

@Composable
internal fun feedDetailTitleStyle() =
    workItemTitleStyle().copy(fontSize = 18.sp, lineHeight = 24.sp)
