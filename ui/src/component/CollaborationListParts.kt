package moe.yumeyuka.yumehub.ui.component

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.LoadState
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import java.io.IOException
import kotlinx.serialization.SerializationException
import moe.yumeyuka.yumehub.data.repository.GithubPageException
import moe.yumeyuka.yumehub.data.repository.RevalidationState
import moe.yumeyuka.yumehub.data.repository.invalidatesCachedContent
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.navigation.LocalAppPageHost
import retrofit2.HttpException

/** 分页列表共用的空态尾项，供各 feature 的列表直接复用。 */
fun LazyListScope.collaborationPagingStatus(
    slots: PagingSlots<*>,
    title: String,
    emptyPlaceholder: Boolean = true,
    emptyMessage: String? = null,
    emptyScene: EmptyScene = EmptyScene.Inbox,
    emptyVerticalBias: Float = -0.1f,
    showRetryFooter: Boolean = true,
    onRetryPaging: (() -> Unit)? = null,
) {
    val refreshError = (slots.items.loadState.refresh as? LoadState.Error)?.error
    val failure = slots.accessDeniedError ?: refreshError
    if (emptyPlaceholder && slots.snapshot.isEmpty() && (slots.isEmptyResult || failure != null)) {
        item(key = "collaboration-page-empty") {
            if (failure != null) {
                val validationError = (slots.revalidation as? RevalidationState.Failed)?.error
                ReadFailureState(
                    offline = failure.isEmptyStateNetworkFailure(),
                    message = LocalAppStrings.current.Activity.LoadFailed,
                    retry =
                        when {
                            validationError === failure -> slots.retryRevalidation
                            failure.invalidatesCachedContent() -> slots.items::refresh
                            else -> onRetryPaging ?: slots.items::retry
                        },
                    modifier = Modifier.fillParentMaxHeight(),
                    scene = emptyScene,
                    verticalBias = emptyVerticalBias,
                )
            } else {
                EmptyState(
                    scene = emptyScene,
                    title = emptyMessage ?: LocalAppStrings.current.Profile.CollectionEmpty(title),
                    modifier = Modifier.fillParentMaxHeight(),
                    verticalBias = emptyVerticalBias,
                )
            }
        }
    }
    if (showRetryFooter) pagingRetryFooter(slots, onRetryPaging = onRetryPaging)
}

/** The paging retry keeps the failed load's key; cache revalidation is a separate operation. */
fun LazyListScope.pagingRetryFooter(
    slots: PagingSlots<*>,
    revalidation: RevalidationState = slots.revalidation,
    onRetryRevalidation: (() -> Unit)? = slots.retryRevalidation,
    key: String = "paging-retry",
    includeLoadErrors: Boolean = true,
    onRetryPaging: (() -> Unit)? = null,
) {
    if (slots.accessDeniedError != null) return
    val loads = slots.items.loadState
    val loadFailed =
        includeLoadErrors &&
            slots.snapshot.isNotEmpty() &&
            (loads.refresh is LoadState.Error ||
                loads.append is LoadState.Error ||
                loads.prepend is LoadState.Error)
    if (loadFailed) {
        item(key = "$key:load") {
            pagingStatusRow(
                LocalAppStrings.current.Activity.LoadFailed,
                onRetryPaging ?: slots.items::retry,
            )
        }
    }
    // A footer status needs readable rows to keep, and one surface per failure is enough.
    if (slots.snapshot.isEmpty() || loadFailed) return
    when (revalidation) {
        RevalidationState.Idle -> Unit
        RevalidationState.Checking ->
            item(key = "$key:revalidation") {
                pagingStatusRow(LocalAppStrings.current.Common.CacheSyncing)
            }
        is RevalidationState.Failed ->
            if (!revalidation.error.invalidatesCachedContent()) {
                item(key = "$key:revalidation") {
                    pagingStatusRow(
                        LocalAppStrings.current.Common.CacheSyncFailed,
                        onRetryRevalidation,
                    )
                }
            }
    }
}

@Composable
private fun pagingStatusRow(message: String, retry: (() -> Unit)? = null) {
    val host = LocalAppPageHost.current
    val enabled = host == null || (host.isCurrent && host.navigationEnabled)
    GlasmioGroupedList {
        GlasmioListRow(
            title = message,
            detail = retry?.let { LocalAppStrings.current.Common.Retry },
            showDisclosure = false,
            showTopSeparator = false,
            enabled = retry == null || enabled,
            onClick = retry?.takeIf { enabled },
        )
    }
}

fun Throwable.isEmptyStateNetworkFailure(): Boolean {
    var error: Throwable? = this
    while (error != null) {
        when (error) {
            is HttpException,
            is SerializationException,
            is kotlinx.coroutines.CancellationException -> return false
            is IOException -> return true
        }
        error = error.cause
    }
    return false
}

/** 统一的错误文案映射，网络与 GitHub 状态码都归到这里。 */
fun collaborationErrorMessage(error: Throwable): String =
    when (error) {
        is HttpException ->
            when (error.code()) {
                401 -> "会话已失效，请重新登录"
                403,
                429 -> "GitHub 拒绝请求，请检查权限或稍后重试"
                404 -> "找不到该内容，或当前账号无权访问"
                422 -> "GitHub 未接受该操作，请检查内容和当前状态"
                else -> "GitHub 请求失败（HTTP ${error.code()}）"
            }
        is IOException -> "网络连接失败，请检查网络后重试"
        is SerializationException -> "无法解析 GitHub 返回的数据"
        is GithubPageException -> {
            val message = error.message.orEmpty()
            when {
                message.contains("rate limit", ignoreCase = true) -> "GitHub 请求过于频繁，请稍后重试"
                message.contains("Bad credentials", ignoreCase = true) -> "会话已失效，请重新登录"
                else -> "GitHub 请求失败，请稍后重试"
            }
        }
        else -> "操作失败，请稍后重试"
    }
