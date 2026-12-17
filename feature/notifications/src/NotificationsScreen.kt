package moe.yumeyuka.yumehub.feature.notifications

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import moe.yumeyuka.yumehub.ui.component.GithubCornerShape
import moe.yumeyuka.yumehub.ui.component.githubListRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.ui.*
import moe.yumeyuka.yumehub.data.api.dto.NotificationDto
import moe.yumeyuka.yumehub.data.api.dto.NotificationPreviewDto
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.locale.NotificationsStrings
import moe.yumeyuka.yumehub.ui.component.EmptyScene
import moe.yumeyuka.yumehub.ui.component.EmptyState
import moe.yumeyuka.yumehub.ui.component.ReadFailureState
import moe.yumeyuka.yumehub.ui.component.cardItemMotion
import moe.yumeyuka.yumehub.ui.component.isEmptyStateNetworkFailure

internal fun LazyListScope.NotificationsScreen(
    strings: NotificationsStrings,
    state: NotificationsUiState,
    onFilterChange: (NotificationFilter) -> Unit,
    notifications: List<NotificationDto>,
    hasActiveSearch: Boolean,
    onLoadMore: () -> Unit,
    onLoadPrevious: () -> Unit,
    onOpenNotification: (NotificationDto, NotificationTarget) -> Unit,
    onThreadActions: (NotificationDto) -> Unit,
    onRetryAction: () -> Unit,
    onRetryInitialLoad: () -> Unit,
    onRetryWindow: () -> Unit,
    retryLabel: String,
    rowKeys: List<String>,
    onReconcileUncertain: () -> Unit = {},
    onAcknowledgeUncertain: () -> Unit = {},
) {
    item(key = "notifications-header") { NotificationsHeader(state.filter, onFilterChange) }
    if (state.uncertainThreadIds.isNotEmpty()) {
        item(key = "notifications-uncertain-banner") {
            val common = LocalAppStrings.current.Common
            GlasmioGroupedList {
                GlasmioListRow(
                    title = common.MutationUncertain,
                    subtitle = "${state.uncertainThreadIds.size}",
                    systemName = null,
                )
                GlasmioListRow(
                    title = common.MutationReconcile,
                    systemName = null,
                    onClick = onReconcileUncertain,
                )
                GlasmioListRow(
                    title = common.MutationAcknowledged,
                    systemName = null,
                    onClick = onAcknowledgeUncertain,
                )
            }
        }
    }
    state.actionError?.let { message ->
        notificationStatus(
            "notifications-action-error",
            strings.ActionFailed,
            message,
            onRetryAction,
        )
    }
    state.loadError?.let { error ->
        if (!state.hasCachedContent) {
            item(key = "notifications-offline") {
                ReadFailureState(
                    offline = error.isEmptyStateNetworkFailure(),
                    message = error.messageForUser(),
                    retry = onRetryInitialLoad,
                    modifier = Modifier.fillParentMaxHeight(),
                )
            }
        }
    }
    if (
        rowKeys.isEmpty() &&
            notifications.isEmpty() &&
            state.hasCachedContent &&
            state.appendError == null
    ) {
        val hasActiveFilters =
            hasActiveSearch ||
                state.repository != null ||
                state.reasonFilter != NotificationReasonFilter.All
        item(key = "notifications-empty", contentType = "notifications-empty") {
            EmptyState(
                scene = if (hasActiveFilters) EmptyScene.Search else EmptyScene.Done,
                title = if (hasActiveFilters) strings.NoMatches else strings.Empty,
                description = strings.EmptyHint.takeUnless { hasActiveFilters },
                modifier =
                    if (hasActiveSearch && (state.hasMore || state.hasPrevious)) Modifier
                    else Modifier.fillParentMaxHeight(),
            )
        }
    }
    items(
        count = rowKeys.size,
        key = { rowKeys[it] },
        contentType = { "notification-card" },
    ) { index ->
        val notification = notifications.getOrNull(index)
        Box(cardItemMotion().githubListRow()) {
            NotificationRow(
                notification,
                notification?.let { state.previews[it] },
                notification?.threadId in state.pendingThreadIds,
                notification?.threadId in state.uncertainThreadIds,
                onOpenNotification,
                onThreadActions,
            )
        }
    }
    if (state.hasPrevious) {
        notificationStatus(
            "notifications-previous-page",
            strings.Previous,
            onClick =
                onLoadPrevious.takeIf {
                    !state.isRefreshing && !state.isLoadingMore
                },
        )
    }
    val appendError = state.appendError
    if (appendError != null) {
        notificationStatus(
            "notifications-next-page-error",
            retryLabel,
            appendError,
            onRetryWindow.takeUnless { state.isLoadingMore },
        )
    } else if (state.hasMore && !state.isLoadingMore) {
        notificationStatus(
            "notifications-next-page",
            strings.More,
            onClick = onLoadMore.takeUnless { state.isRefreshing },
        )
    }
}

/** The Inbox / Unread / Done tabs above a github.com notification list. */
@Composable
internal fun NotificationsHeader(
    selected: NotificationFilter,
    onFilterChange: (NotificationFilter) -> Unit,
) {
    val strings = LocalAppStrings.current.Notifications
    val colors = GlasmioTheme.colors
    val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
    Row(
        Modifier.fillMaxWidth()
            .clip(shape)
            .background(colors.elevatedBackground)
            .border(1.dp, colors.separator, shape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        NotificationFilter.entries.forEach { filter ->
            val active = filter == selected
            Text(
                filter.label(strings),
                modifier =
                    Modifier.clip(GithubCornerShape)
                        .clickable(role = Role.Tab) { onFilterChange(filter) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                color = if (active) colors.content else colors.secondaryContent,
                fontSize = 14.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

private fun LazyListScope.notificationStatus(
    key: String,
    title: String,
    message: String? = null,
    onClick: (() -> Unit)? = null,
) {
    item(key = key) {
        GlasmioGroupedList {
            GlasmioListRow(title = title, subtitle = message, systemName = null, onClick = onClick)
        }
    }
}

@Composable
private fun NotificationRow(
    notification: NotificationDto?,
    preview: NotificationPreviewDto?,
    pending: Boolean,
    uncertain: Boolean,
    onOpenNotification: (NotificationDto, NotificationTarget) -> Unit,
    onThreadActions: (NotificationDto) -> Unit,
) {
    val target = remember(notification) { notification?.toTarget() }
    val threadId = notification?.threadId
    val enabled = !pending && !uncertain
    NotificationCard(
        notification = notification,
        preview = preview,
        onLongClick =
            if (enabled && threadId != null) {
                { onThreadActions(notification) }
            } else null,
        onClick =
            if (notification != null && target != null) {
                { onOpenNotification(notification, target) }
            } else null,
    )
}
