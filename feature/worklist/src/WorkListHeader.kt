package moe.yumeyuka.yumehub.feature.worklist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import io.github.yumeyucca.lucide.ChevronDown
import io.github.yumeyucca.lucide.Lucide
import io.github.yumeyucca.lucide.Search
import moe.yumeyuka.yumehub.core.model.CollaborationKind
import moe.yumeyuka.yumehub.core.model.CollaborationListFilter
import moe.yumeyuka.yumehub.core.model.CollaborationStateFilter
import moe.yumeyuka.yumehub.data.repository.WorkStateCounts
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.component.AppIcon
import moe.yumeyuka.yumehub.ui.component.GithubCornerShape
import moe.yumeyuka.yumehub.ui.component.GithubDivider
import moe.yumeyuka.yumehub.ui.component.LocalWorkListOpeners

/** The query box and the Open / Closed header row above a github.com issue list. */
@Composable
internal fun WorkListHeader(
    kind: CollaborationKind,
    filter: CollaborationListFilter,
    counts: WorkStateCounts?,
    onSelect: (CollaborationListFilter) -> Unit,
) {
    val colors = GlasmioTheme.colors
    val strings = LocalAppStrings.current.WorkList
    val openers = LocalWorkListOpeners.current
    val query =
        listOfNotNull(
                if (kind == CollaborationKind.PullRequest) "is:pr" else "is:issue",
                when (filter.state) {
                    CollaborationStateFilter.Open -> "state:open"
                    CollaborationStateFilter.Closed -> "state:closed"
                    CollaborationStateFilter.All -> null
                },
                filter.searchQuery.takeIf(String::isNotBlank),
            )
            .joinToString(" ")
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .height(36.dp)
                .clip(GithubCornerShape)
                .border(1.dp, colors.separator, GithubCornerShape)
                .clickable(role = Role.Button, onClick = openers.search)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                query,
                modifier = Modifier.weight(1f),
                color = colors.content,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AppIcon(
                Lucide.Search,
                contentDescription = LocalAppStrings.current.Common.Search,
                size = 16.dp,
                tint = colors.secondaryContent,
            )
        }
        val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
        Column(
            Modifier.padding(top = 16.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(colors.elevatedBackground)
                .border(1.dp, colors.separator, shape),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                        CollaborationStateFilter.Open to
                            labelWithCount(counts?.open, strings.Open),
                        CollaborationStateFilter.Closed to
                            labelWithCount(counts?.closed, strings.Closed),
                    )
                    .forEach { (state, label) ->
                        val selected = filter.state == state
                        Text(
                            label,
                            modifier =
                                Modifier.clip(GithubCornerShape)
                                    .clickable(role = Role.Tab) {
                                        onSelect(filter.copy(state = state))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                            color = if (selected) colors.content else colors.secondaryContent,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Row(
                        Modifier.clip(GithubCornerShape)
                            .clickable(role = Role.Button, onClick = openers.filters)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.Filter, color = colors.secondaryContent, fontSize = 14.sp)
                        AppIcon(
                            Lucide.ChevronDown,
                            contentDescription = null,
                            size = 14.dp,
                            tint = colors.secondaryContent,
                        )
                    }
                }
            }
            GithubDivider()
        }
    }
}

/** github.com writes the total before the word: "1,234 Open". */
private fun labelWithCount(count: Int?, label: String): String =
    if (count == null) label else "${String.format(java.util.Locale.US, "%,d", count)} $label"
