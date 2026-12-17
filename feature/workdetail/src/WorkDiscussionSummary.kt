package moe.yumeyuka.yumehub.feature.workdetail

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.yumeyucca.lucide.*
import moe.yumeyuka.yumehub.data.api.dto.CollaborationItemDto
import moe.yumeyuka.yumehub.data.api.dto.PullRequestStatusCheckDto
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.component.AppIcon
import moe.yumeyuka.yumehub.ui.component.ListSection
import moe.yumeyuka.yumehub.ui.component.placeholders.LoadingContent
import moe.yumeyuka.yumehub.ui.theme.WorkColors

@Composable
internal fun WorkDiscussionSummary(
    item: CollaborationItemDto?,
    enabled: Boolean,
    onStatus: (WorkStatusPanel) -> Unit,
) {
    val strings = LocalAppStrings.current.WorkDetail
    Column {
        WorkSummarySection(strings.Status, item) { entry ->
            val reviewColor =
                when (entry.viewerLatestReviewState.takeUnless { entry.viewerReviewRequested }) {
                    "APPROVED" -> WorkColors.open
                    "CHANGES_REQUESTED" -> WorkColors.closed
                    else -> WorkColors.draft
                }
            GlasmioListRow(
                title = strings.Review,
                detail = entry.viewerReviewLabel(strings),
                leading = {
                    AppIcon(
                        Lucide.MessageCircleCheck,
                        contentDescription = null,
                        size = 20.dp,
                        tint = reviewColor,
                    )
                },
                systemName = null,
                showTopSeparator = false,
                onClick = if (enabled) ({ onStatus(WorkStatusPanel.Reviews) }) else null,
            )
            val summary = summarizeStatusChecks(entry.requiredStatusChecks)
            val checksIcon =
                when {
                    entry.allStatusChecksPassed -> Lucide.CircleCheck
                    summary.hasFailed -> Lucide.CircleSlash
                    else -> Lucide.CircleDot
                }
            val checksColor =
                when {
                    entry.allStatusChecksPassed -> WorkColors.open
                    summary.hasFailed -> WorkColors.closed
                    summary.hasPending -> WorkColors.draft
                    else -> GlasmioTheme.colors.secondaryContent
                }
            val requiredCount = entry.requiredStatusCheckCount ?: 0
            GlasmioListRow(
                title = strings.Checks,
                leading = {
                    AppIcon(
                        checksIcon,
                        contentDescription = null,
                        size = 20.dp,
                        tint = checksColor,
                    )
                },
                detail = if (requiredCount > 0) "${summary.passed}/$requiredCount" else null,
                systemName = null,
                onClick = if (enabled) ({ onStatus(WorkStatusPanel.Checks) }) else null,
            )
        }
    }
}

internal data class StatusChecksSummary(
    val passed: Int,
    val hasFailed: Boolean,
    val hasPending: Boolean,
)

internal fun summarizeStatusChecks(checks: List<PullRequestStatusCheckDto>): StatusChecksSummary {
    var passed = 0
    var hasFailed = false
    var hasPending = false
    for (check in checks) {
        when (check.state) {
            "SUCCESS" -> passed++
            "FAILURE",
            "ERROR" -> hasFailed = true
            "PENDING",
            "EXPECTED",
            "IN_PROGRESS" -> hasPending = true
        }
    }
    return StatusChecksSummary(passed, hasFailed, hasPending)
}

@Composable
private fun WorkSummarySection(
    title: String,
    item: CollaborationItemDto?,
    rows: @Composable (CollaborationItemDto) -> Unit,
) {
    ListSection(title) {
        LoadingContent(
            loading = item == null,
            placeholder = {
                Column {
                    WorkInfoRowPlaceholder()
                    WorkInfoRowPlaceholder(showTopSeparator = true)
                }
            },
        ) {
            if (item != null) Column { rows(item) }
        }
    }
}
