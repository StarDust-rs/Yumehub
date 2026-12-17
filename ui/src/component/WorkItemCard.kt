package moe.yumeyuka.yumehub.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.yumeyucca.lucide.Lucide
import io.github.yumeyucca.lucide.MessageSquare
import moe.yumeyuka.yumehub.core.model.CollaborationKind
import moe.yumeyuka.yumehub.data.api.dto.CollaborationItemDto
import moe.yumeyuka.yumehub.data.api.dto.UserDto
import moe.yumeyuka.yumehub.data.api.dto.workTarget
import moe.yumeyuka.yumehub.core.model.GithubWebOrigin
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.component.placeholders.AvatarPlaceholder
import moe.yumeyuka.yumehub.ui.component.placeholders.LoadingCard
import moe.yumeyuka.yumehub.ui.component.placeholders.PlaceholderTokens
import moe.yumeyuka.yumehub.ui.component.placeholders.TextLinePlaceholder
import moe.yumeyuka.yumehub.ui.component.placeholders.TextPlaceholder

/** 议题和拉取请求卡片尺寸固定：标题两行槽、统计行等高，骨架与正文等高交接。 */
@Composable
fun WorkItemCard(
    item: CollaborationItemDto?,
    kind: CollaborationKind,
    grouped: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    LoadingCard(
        loading = item == null,
        grouped = grouped,
        placeholder = { WorkItemSkeleton(showBodyPreview = false) },
    ) {
        if (item != null) WorkItemContent(item, kind, onClick)
    }
}

/** One row of a github.com issue list: state icon, title, then number, author and age. */
@Composable
private fun WorkItemContent(
    item: CollaborationItemDto,
    kind: CollaborationKind,
    onClick: (() -> Unit)?,
) {
    val target = remember(item.htmlUrl, item.number) { item.workTarget() }
    val write = rememberWorkRowProjection(target)
    val shown = remember(item, write) { write.apply(item) }
    val strings = LocalAppStrings.current
    val colors = GlasmioTheme.colors
    val reference =
        item.repositoryName?.takeIf(String::isNotBlank)?.let { "$it#${item.number}" }
            ?: "#${item.number}"
    val opened =
        formatRelativeTime(item.createdAt, strings.Notifications)?.let { time ->
            strings.WorkList.OpenedBy(item.user?.login ?: strings.Activity.Unavailable, time)
        } ?: item.user?.login
    val subIssues =
        shown.subIssuesTotal?.takeIf { it > 0 }?.let { "${shown.subIssuesCompleted ?: 0}/$it" }
    val mergeProgress = workMergeProgress(write.mergePhase)
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.padding(top = 2.dp)) {
            WorkItemStatusIcon(kind, shown.state, shown.draft, shown.merged, shown.stateReason)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                shown.title,
                style = workItemTitleStyle().copy(fontWeight = FontWeight.SemiBold),
                color = colors.content,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            val repository = item.repositoryName?.takeIf { it.count { c -> c == '/' } == 1 }
            val author = item.user?.login
            LinkedText(
                text = listOfNotNull(reference, opened, subIssues, mergeProgress).joinToString(" · "),
                links =
                    listOf(
                        repository to repository?.let { "$GithubWebOrigin/$it" },
                        author to author?.let(::profileUrl),
                    ),
                style = GlasmioTheme.textStyles.caption1.copy(fontSize = 12.sp, lineHeight = 18.sp),
                color = colors.secondaryContent,
                onTap = onClick,
            )
        }
        if (item.commentsCount > 0) {
            Row(
                Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    Lucide.MessageSquare,
                    contentDescription = null,
                    size = 16.dp,
                    tint = colors.secondaryContent,
                )
                Text(
                    item.commentsCount.toString(),
                    style = GlasmioTheme.textStyles.caption1.copy(fontSize = 12.sp),
                    color = colors.secondaryContent,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun WorkItemHeader(
    user: UserDto?,
    meta: String,
    relativeTime: String? = null,
    trailing: @Composable () -> Unit,
) {
    val styles = GlasmioTheme.textStyles
    val colors = GlasmioTheme.colors
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(
            user?.avatarUrl,
            user?.login,
            user?.type,
            modifier = Modifier.openOnClick(user?.login?.let(::profileUrl)),
            size = ActivityAuthorAvatarSize,
        )
        Column(Modifier.weight(1f)) {
            Text(
                user?.login ?: LocalAppStrings.current.Activity.Unavailable,
                modifier = Modifier.openOnClick(user?.login?.let(::profileUrl)),
                style = styles.subheadline,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(relativeTime, meta.takeIf(String::isNotBlank)).joinToString(" · "),
                style = styles.caption1,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}

@Composable
internal fun WorkItemStatusIcon(
    kind: CollaborationKind,
    state: String?,
    draft: Boolean,
    merged: Boolean,
    stateReason: String? = null,
) {
    val status = workStatusVisual(kind, state, draft, merged, stateReason)
    AppIcon(
        status.icon,
        contentDescription = workStatusLabel(kind, state, draft, merged),
        size = 20.dp,
        tint = status.color,
    )
}

@Composable
internal fun WorkItemSkeleton(showBodyPreview: Boolean = true) {
    val styles = GlasmioTheme.textStyles
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AvatarPlaceholder(ActivityAuthorAvatarSize)
            // 真实头部两行文本直接按 lineHeight 堆叠，没有额外间距；这里同样只占行槽。
            Column(Modifier.weight(1f)) {
                TextLinePlaceholder(styles.subheadline, fraction = 0.34f)
                TextLinePlaceholder(styles.caption1, fraction = 0.5f)
            }
            TextPlaceholder(
                Modifier.width(20.dp),
                height = 20.dp,
                fraction = 1f,
                corner = PlaceholderTokens.BlockCorner,
            )
        }
        Column {
            // 标题固定两行槽，骨架与正文等高。
            TextLinePlaceholder(workItemTitleStyle(), fraction = 0.76f)
            TextLinePlaceholder(workItemTitleStyle(), fraction = 0.52f)
            if (showBodyPreview) {
                // 摘要正文与真实正文一样只在标题下留 4dp，行与行之间由 lineHeight 堆叠。
                Spacer(Modifier.height(4.dp))
                TextLinePlaceholder(styles.footnote, fraction = 0.92f)
                TextLinePlaceholder(styles.footnote, fraction = 0.78f)
                TextLinePlaceholder(styles.footnote, fraction = 0.58f)
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = WorkItemMetaHeight),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextLinePlaceholder(styles.footnote, Modifier.width(112.dp))
            AvatarPlaceholder(WorkItemMetaHeight)
        }
    }
}
