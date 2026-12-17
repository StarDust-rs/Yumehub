package moe.yumeyuka.yumehub.ui.component

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.delay
import moe.yumeyuka.yumehub.core.model.CollaborationKind
import moe.yumeyuka.yumehub.core.model.CollaborationListFilter
import moe.yumeyuka.yumehub.core.model.CollaborationScopeFilter
import moe.yumeyuka.yumehub.data.api.dto.CollaborationLabelDto
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.navigation.AppBackHandler
import moe.yumeyuka.yumehub.ui.navigation.LocalAppPageHost

/** Lets list content open the search field and the filter sheet that [WorkListControls] owns. */
class WorkListOpeners(val search: () -> Unit, val filters: () -> Unit)

val LocalWorkListOpeners = compositionLocalOf { WorkListOpeners({}, {}) }

/** 讨论不属于 Issue/PR 的 CollaborationKind；kind 为空时使用讨论筛选项。 */
@Composable
fun WorkListControls(
    kind: CollaborationKind?,
    filter: CollaborationListFilter,
    scopes: List<CollaborationScopeFilter>,
    onQueryChange: (String) -> Unit,
    onApply: (CollaborationListFilter) -> Unit,
    labels: List<CollaborationLabelDto> = emptyList(),
    milestones: List<String> = emptyList(),
    issueTypes: List<CollaborationLabelDto> = emptyList(),
    discussionCategories: List<String> = emptyList(),
    onShowFilters: (() -> Unit)? = null,
    content: @Composable (actions: @Composable () -> Unit, searching: Boolean) -> Unit,
) {
    val common = LocalAppStrings.current.Common
    val enabled = requireNotNull(LocalAppPageHost.current).navigationEnabled
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var searching by remember { mutableStateOf(false) }
    var input by
        rememberSaveable(stateSaver = TextFieldValue.Saver) {
            mutableStateOf(TextFieldValue(filter.searchQuery))
        }
    var sheetVisible by remember { mutableStateOf(false) }
    val dismissSearch = {
        searching = false
        focus.clearFocus(force = true)
        keyboard?.hide()
        Unit
    }
    LaunchedEffect(input.text) {
        delay(200)
        onQueryChange(input.text)
    }
    // One instance for the life of the page: a fresh object per recomposition would invalidate
    // everything that reads the local, including the lazy list being composed.
    val latestOnShowFilters by rememberUpdatedState(onShowFilters)
    val openers =
        remember(focus, keyboard) {
            WorkListOpeners(
                search = { searching = true },
                filters = {
                    focus.clearFocus(force = true)
                    keyboard?.hide()
                    latestOnShowFilters?.invoke()
                    sheetVisible = true
                },
            )
        }
    AppBackHandler(enabled = searching && !sheetVisible, onBack = dismissSearch)
    PageSearchLayout(
        searching,
        input,
        { input = it },
        onQueryChange,
        dismissSearch,
        common.Search,
    ) {
        CompositionLocalProvider(LocalWorkListOpeners provides openers) {
            content(
                {
                    WorkListActions(
                        enabled,
                        onSearch = openers.search,
                        onShowFilterSheet = openers.filters,
                    )
                },
                searching,
            )
        }
    }
    WorkListFilterSheet(
        visible = sheetVisible,
        kind = kind,
        filter = filter,
        scopes = scopes,
        labels = labels,
        milestones = milestones,
        issueTypes = issueTypes,
        discussionCategories = discussionCategories,
        enabled = enabled,
        onDismiss = { sheetVisible = false },
        onApply = {
            onApply(it)
            sheetVisible = false
        },
    )
}
