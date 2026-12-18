package moe.yumeyuka.yumehub.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.ui.*
import io.github.yumeyucca.lucide.*
import moe.yumeyuka.yumehub.core.model.GithubWebOrigin
import moe.yumeyuka.yumehub.data.api.dto.*
import moe.yumeyuka.yumehub.data.repository.GithubReactionContent
import moe.yumeyuka.yumehub.data.repository.GithubReactionUpdates
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.component.placeholders.AnimatedCardField
import moe.yumeyuka.yumehub.ui.theme.ActivityColors
import moe.yumeyuka.yumehub.ui.theme.readableForeground

private const val GithubRecommendationActor = "github"
private const val GithubRecommendationAvatar = "$GithubWebOrigin/$GithubRecommendationActor.png"
private val FeedPlatformTextStyle = PlatformTextStyle(includeFontPadding = false)
private val FeedLineHeightStyle =
    LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
private val FeedActionTintSpec = tween<androidx.compose.ui.graphics.Color>(180)

@Composable
fun FeedActivity(
    event: FeedEventDto,
    state: FeedCardState?,
    onRetry: () -> Unit,
    onToggle: () -> Unit,
    onOpen: (() -> Unit)?,
    reactionUpdates: GithubReactionUpdates?,
    onReact: (GithubReactionContent, Boolean) -> Unit,
) {
    val colors = GlasmioTheme.colors
    val styles = GlasmioTheme.textStyles
    val strings = LocalAppStrings.current
    val actor = event.actor
    val release = event.payload.release
    val discussion = event.payload.discussion
    // github.com 的发布与讨论卡片以仓库为主语，头像也是仓库所有者而不是触发者。
    val repoFirst = release != null || discussion != null
    val repository = state?.repository ?: event.repositoryDetails
    val repoName = repository?.fullName ?: event.repo?.name
    val activityLabel = if (repoFirst) "" else event.activityLabel()
    val recommended =
        event.type == "FollowRecommendationEvent" || event.type == "RepositoryRecommendationEvent"
    val activityColor =
        when {
            recommended -> ActivityColors.neutral
            event.type == "FollowEvent" || event.type == "ReleaseEvent" -> ActivityColors.accent
            event.type == "IssuesEvent" -> ActivityColors.success
            event.type.startsWith("PullRequest") ||
                event.type == "ForkEvent" ||
                event.type == "DiscussionEvent" -> ActivityColors.done
            event.type == "WatchEvent" -> ActivityColors.starred
            event.type == "PublicEvent" || event.type == "MemberEvent" -> ActivityColors.severe
            event.type == "CreateEvent" -> ActivityColors.accent
            else -> ActivityColors.neutral
        }
    Column(Modifier.fillMaxWidth().githubCard()) {
        val avatarSize = 32.dp
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val badgeSize = 16.dp
            val badgeOutsetX = 6.dp
            val badgeOutsetY = 2.dp
            Box(
                Modifier.size(
                    width = avatarSize + badgeOutsetX,
                    height = avatarSize + badgeOutsetY,
                ),
            ) {
                Box(
                    Modifier.size(avatarSize).drawWithCache {
                        val radius = badgeSize.toPx() / 2f
                        val cutout =
                            Path().apply {
                                addOval(
                                    Rect(
                                        center =
                                            Offset(
                                                size.width + badgeOutsetX.toPx() - radius,
                                                size.height + badgeOutsetY.toPx() - radius,
                                            ),
                                        radius = radius + 2.5.dp.toPx(),
                                    ),
                                )
                            }
                        // 仅从头像挖去缺口，间隙透出页面背景；角标自身不绘制边框。
                        onDrawWithContent {
                            clipPath(cutout, clipOp = ClipOp.Difference) {
                                this@onDrawWithContent.drawContent()
                            }
                        }
                    },
                ) {
                    val owner = repository?.owner
                    UserAvatar(
                        url =
                            when {
                                recommended -> GithubRecommendationAvatar
                                repoFirst -> owner?.avatarUrl
                                else -> actor?.avatarUrl
                            },
                        login =
                            when {
                                recommended -> GithubRecommendationActor
                                repoFirst -> owner?.login ?: repoName?.substringBefore('/')
                                else -> actor?.login
                            },
                        type =
                            when {
                                recommended -> null
                                repoFirst -> owner?.type
                                else -> actor?.type
                            },
                        size = avatarSize,
                    )
                }
                Box(
                    Modifier.align(Alignment.BottomEnd)
                        .size(badgeSize)
                        .background(activityColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        event.activityIcon(),
                        contentDescription = null,
                        size = 11.dp,
                        tint = ActivityColors.onBadge,
                        filled = event.type == "WatchEvent",
                    )
                }
            }
            val relativeTime =
                remember(event.createdAt, strings.Notifications) {
                    formatRelativeTime(event.createdAt, strings.Notifications)
                }
            val inlineTime = discussion != null
            val headerText =
                remember(
                    event,
                    repoName,
                    activityLabel,
                    relativeTime,
                    strings.Explore,
                    colors.content,
                ) {
                    val strong =
                        SpanStyle(
                            color = colors.content,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    buildAnnotatedString {
                        when {
                            discussion != null -> {
                                withStyle(strong) { append(repoName.orEmpty()) }
                                append(" ${strings.Explore.PostedDiscussionIn}")
                                discussion.category?.let { category ->
                                    append(" ")
                                    withStyle(SpanStyle(color = colors.content)) {
                                        category.emoji
                                            ?.takeIf(String::isNotBlank)
                                            ?.let { append("$it ") }
                                        append(category.name)
                                    }
                                }
                                (discussion.author ?: actor)
                                    ?.takeIf { !it.login.isNullOrBlank() }
                                    ?.let { author ->
                                        append(" ${strings.Explore.DiscussionFrom} ")
                                        withStyle(strong) { append(author.login.orEmpty()) }
                                        author.name
                                            ?.takeIf { it.isNotBlank() && it != author.login }
                                            ?.let { append(" ($it)") }
                                    }
                                relativeTime?.let { append(" $it") }
                            }
                            release != null -> {
                                withStyle(strong) { append(repoName.orEmpty()) }
                                append(" ${strings.Explore.Released}")
                            }
                            else -> {
                                actor?.login?.takeIf(String::isNotBlank)?.let { login ->
                                    withStyle(strong) { append(login) }
                                    append(" ")
                                }
                                append(activityLabel)
                            }
                        }
                    }
                }
            val headerStyle =
                remember(styles.body) {
                    styles.body.copy(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        platformStyle = FeedPlatformTextStyle,
                        lineHeightStyle = FeedLineHeightStyle,
                    )
                }
            Column(Modifier.weight(1f)) {
                Text(
                    headerText,
                    style = headerStyle,
                    color = colors.secondaryContent,
                    maxLines = if (repoFirst) 4 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                relativeTime?.takeUnless { inlineTime }?.let { time ->
                    Text(
                        time,
                        style = styles.footnote.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = colors.secondaryContent,
                        maxLines = 1,
                    )
                }
            }
        }
        CompositionLocalProvider(LocalActivityCardBordered provides false) {
        when {
            event.workItem() != null ->
                FeedWorkCard(event, state, onOpen, reactionUpdates, onReact)
            release != null -> FeedReleaseCard(event, repository, onOpen, reactionUpdates, onReact)
            state?.repository != null ->
                RepositoryRow(
                    repository = state.repository,
                    showCover = false,
                    onClick = onOpen,
                    action = { FeedAction(state, false, onRetry, onToggle) },
                    contributorsCount = state.contributorsCount,
                )
            state?.user != null -> {
                val user = state.user
                ActivityCard(
                    onClick = onOpen,
                    header = { FeedUserDetails(user) },
                    action = { FeedAction(state, true, onRetry, onToggle) },
                )
            }
        }
        }
    }
}

@Composable
private fun FeedUserDetails(user: UserDto) {
    val colors = GlasmioTheme.colors
    val styles = GlasmioTheme.textStyles
    val strings = LocalAppStrings.current
    Column(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UserAvatar(user.avatarUrl, user.login, type = user.type, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    user.name?.takeIf(String::isNotBlank) ?: user.login.orEmpty(),
                    style =
                        styles.body.copy(
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    user.login.orEmpty(),
                    style = styles.footnote.copy(fontSize = 15.sp, lineHeight = 20.sp),
                    color = colors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AnimatedCardField(user.bio?.takeIf(String::isNotBlank)) { bio ->
            Text(
                bio,
                modifier = Modifier.padding(top = 14.dp),
                style =
                    styles.body.copy(
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                color = colors.secondaryContent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AnimatedCardField(user.takeIf { it.publicRepos != null || it.followers != null }) { profile
            ->
            Text(
                listOfNotNull(
                        profile.publicRepos?.let(strings.Explore.RepositoryCount),
                        profile.followers?.let(strings.Profile.Followers),
                    )
                    .joinToString(" · "),
                modifier = Modifier.padding(top = 14.dp),
                style = styles.footnote.copy(fontSize = 15.sp, lineHeight = 20.sp),
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FeedAction(
    state: FeedCardState,
    following: Boolean,
    onRetry: () -> Unit,
    onToggle: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var confirm by remember { mutableStateOf(false) }
    val selected = state.selected == true
    val label =
        if (state.phase == moe.yumeyuka.yumehub.data.cache.WritePhase.UNCERTAIN)
            strings.Common.MutationReconcile
        else if (state.selected == null) {
            if (state.busy) strings.Common.MutationPreparing else strings.Common.Retry
        } else if (following) {
            if (selected) strings.Explore.FollowingUser else strings.Profile.FollowUser
        } else {
            if (selected) strings.Home.Starred else strings.Repository.Star
        }
    val icon =
        if (following) {
            if (selected) Lucide.Check else Lucide.Plus
        } else Lucide.Star
    val filled = !following && selected
    val colors = GlasmioTheme.colors
    val starredTint =
        remember(colors.accent, colors.elevatedBackground, colors.content) {
            readableForeground(
                preferred = colors.accent,
                background = colors.elevatedBackground,
                fallback = colors.content,
            )
        }
    val tint by
        animateColorAsState(
            targetValue = if (!following && selected) starredTint else colors.content,
            animationSpec = FeedActionTintSpec,
            label = "feed-action-tint",
        )
    GlasmioButton(
        onClick = {
            if (state.phase == moe.yumeyuka.yumehub.data.cache.WritePhase.UNCERTAIN) onToggle()
            else if (state.selected == null) onRetry()
            else if (following && selected) confirm = true else onToggle()
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.busy,
    ) {
        // 图文整体居中，文字按实际宽度测量，避免固定文字槽造成视觉偏移和间距漂移。
        Row(
            modifier = Modifier.heightIn(min = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedIcon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                size = 20.dp,
                filled = filled,
                tint = tint,
            )
            val baseBody = GlasmioTheme.textStyles.body
            val style =
                remember(baseBody) {
                    baseBody.copy(
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        platformStyle = FeedPlatformTextStyle,
                        lineHeightStyle = FeedLineHeightStyle,
                    )
                }
            Text(
                if (state.phase == moe.yumeyuka.yumehub.data.cache.WritePhase.PENDING)
                    "$label · ${strings.Common.MutationPending}"
                else label,
                style = style,
                color = GlasmioTheme.colors.content,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
    state.actionError?.let {
        Text(
            it,
            style = GlasmioTheme.textStyles.caption1,
            color = GlasmioTheme.colors.secondaryContent,
        )
    }
    val buttons =
        remember(strings, onToggle) {
            listOf(
                GlasmioAlertButtonSpec(
                    strings.Common.Cancel,
                    { confirm = false },
                    GlasmioAlertButtonRole.Cancel,
                ),
                GlasmioAlertButtonSpec(
                    strings.Explore.Unfollow,
                    {
                        confirm = false
                        onToggle()
                    },
                    GlasmioAlertButtonRole.Destructive,
                ),
            )
        }
    GlasmioAlertDialog(
        visible = confirm,
        onDismissRequest = { confirm = false },
        title = strings.Explore.Unfollow,
        message = strings.Explore.UnfollowPrompt,
        buttons = buttons,
    )
}

@Composable
private fun FeedEventDto.activityLabel(): String {
    val name = repo?.name.orEmpty()
    val strings = LocalAppStrings.current.Explore
    return when (type) {
        "FollowRecommendationEvent" -> strings.RecommendedUser(payload.target?.login.orEmpty())
        "RepositoryRecommendationEvent" -> strings.RecommendedRepository(name)
        else ->
            strings.FeedEvent(
                type,
                if (type == "FollowEvent") payload.target?.login.orEmpty() else name,
                if (payload.pullRequest?.merged == true || payload.pullRequest?.mergedAt != null)
                    "merged"
                else payload.action,
            )
    }
}

private fun FeedEventDto.activityIcon() =
    when {
        type == "DiscussionEvent" -> Lucide.MessagesSquare
        type == "FollowRecommendationEvent" || type == "RepositoryRecommendationEvent" ->
            Lucide.Feather
        type == "WatchEvent" -> Lucide.Star
        type == "FollowEvent" -> Lucide.UserStar
        type == "ForkEvent" -> Lucide.BookCopy
        type == "ReleaseEvent" -> Lucide.Tag
        type == "PublicEvent" -> Lucide.Megaphone
        type == "MemberEvent" -> Lucide.UserPlus
        type == "CreateEvent" -> Lucide.Package
        type == "PullRequestEvent" &&
            (payload.pullRequest?.merged == true || payload.pullRequest?.mergedAt != null) ->
            Lucide.GitMerge
        type.startsWith("PullRequest") -> Lucide.GitPullRequest
        type == "IssuesEvent" -> Lucide.CircleDot
        else -> Lucide.Activity
    }
