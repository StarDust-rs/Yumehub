package moe.yumeyuka.yumehub.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.yumeyucca.lucide.BookOpen
import io.github.yumeyucca.lucide.Check
import io.github.yumeyucca.lucide.ChevronDown
import io.github.yumeyucca.lucide.GitFork
import io.github.yumeyucca.lucide.Lucide
import io.github.yumeyucca.lucide.Search
import kotlinx.coroutines.CancellationException
import moe.yumeyuka.yumehub.core.model.GithubWebOrigin
import moe.yumeyuka.yumehub.data.repository.OwnerRepository
import moe.yumeyuka.yumehub.data.repository.ProfileCollectionsRepository
import moe.yumeyuka.yumehub.locale.LocalAppStrings
import moe.yumeyuka.yumehub.ui.component.AppIcon
import moe.yumeyuka.yumehub.ui.component.profileUrl
import moe.yumeyuka.yumehub.ui.platform.rememberPageLinkHandler
import org.koin.compose.koinInject

/**
 * The github.com "owner over repository" header: the owner opens its profile and the arrow beside
 * the repository name opens a list of the owner's other repositories to switch to.
 */
@Immutable data class RepositoryTitle(val owner: String, val name: String, val isFork: Boolean = false)

private val EyebrowStyleSize = 12.sp
private val ButtonShape = RoundedCornerShape(6.dp)
private val PopupShape = RoundedCornerShape(12.dp)
private val PopupMaxWidth = 320.dp
private val PopupMargin = 12.dp

@Composable
internal fun RepositoryHeaderTitle(title: RepositoryTitle, nameColor: Color) {
    val strings = LocalAppStrings.current.Repository
    val colors = GlasmioTheme.colors
    val open = rememberPageLinkHandler()
    var expanded by remember(title) { mutableStateOf(false) }
    Column {
        Text(
            text = title.owner,
            color = colors.secondaryContent,
            style =
                GlasmioTheme.typography.bodyLarge.copy(
                    fontSize = EyebrowStyleSize,
                    lineHeight = 16.sp,
                ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier.clickable(
                    onClickLabel = strings.OpenOwner(title.owner),
                    role = Role.Button,
                ) {
                    open(profileUrl(title.owner))
                },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (title.isFork) {
                AppIcon(
                    Lucide.GitFork,
                    contentDescription = null,
                    size = 14.dp,
                    tint = colors.secondaryContent,
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = title.name,
                color = nameColor,
                style =
                    GlasmioTheme.typography.bodyLarge.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.size(22.dp)
                    .clip(ButtonShape)
                    .border(1.dp, colors.separator, ButtonShape)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .semantics { contentDescription = strings.SwitchRepository },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    Lucide.ChevronDown,
                    modifier = Modifier.graphicsLayer { rotationZ = if (expanded) 180f else 0f },
                    contentDescription = null,
                    size = 14.dp,
                    tint = colors.secondaryContent,
                )
            }
        }
        if (expanded) {
            Popup(
                popupPositionProvider = BelowAnchorPositionProvider,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                RepositorySwitcher(title, onDismiss = { expanded = false })
            }
        }
    }
}

/** Under the title, left edges aligned, kept inside the window. */
private object BelowAnchorPositionProvider : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val margin = 12
        val farthest = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
        return IntOffset(anchorBounds.left.coerceIn(margin, farthest), anchorBounds.bottom + margin / 2)
    }
}

private sealed interface SwitcherLoad {
    data object Loading : SwitcherLoad

    data object Failed : SwitcherLoad

    data class Ready(val repositories: List<OwnerRepository>) : SwitcherLoad
}

@Composable
private fun RepositorySwitcher(title: RepositoryTitle, onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    val colors = GlasmioTheme.colors
    val repository = koinInject<ProfileCollectionsRepository>()
    val open = rememberPageLinkHandler()
    var attempt by remember { mutableIntStateOf(0) }
    val load by
        produceState<SwitcherLoad>(SwitcherLoad.Loading, title.owner, attempt) {
            value = SwitcherLoad.Loading
            value =
                try {
                    SwitcherLoad.Ready(
                        repository.ownerRepositories(repository.account, title.owner),
                    )
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (error: Exception) {
                    SwitcherLoad.Failed
                }
        }
    var query by remember { mutableStateOf("") }
    val rows =
        remember(load, query, title) {
            val ready = (load as? SwitcherLoad.Ready)?.repositories.orEmpty()
            val term = query.trim()
            // The repository being viewed leads the list even before the owner's list arrives.
            val current =
                (ready.firstOrNull { it.name.equals(title.name, ignoreCase = true) }
                        ?: OwnerRepository(title.name, title.isFork, false, false))
                    .copy(name = title.name)
            (listOf(current) + ready.filterNot { it.name.equals(title.name, ignoreCase = true) })
                .filter { term.isEmpty() || it.name.contains(term, ignoreCase = true) }
        }

    val configuration = LocalConfiguration.current
    val width: Dp = minOf(PopupMaxWidth, (configuration.screenWidthDp.dp - PopupMargin * 2))
    val maxListHeight = (configuration.screenHeightDp * 0.4f).dp
    Column(
        Modifier.width(width)
            .shadow(8.dp, PopupShape)
            .clip(PopupShape)
            .background(colors.elevatedBackground)
            .border(1.dp, colors.separator, PopupShape),
    ) {
        Text(
            strings.Repository.SwitchRepository,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
            color = colors.content,
            style = GlasmioTheme.textStyles.body.copy(fontWeight = FontWeight.SemiBold),
        )
        SwitcherSearchField(
            query = query,
            onQueryChange = { query = it },
            placeholder = strings.Repository.SearchRepositories,
            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 10.dp),
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.separator))
        when {
            load is SwitcherLoad.Failed && rows.size <= 1 && query.isBlank() -> {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        strings.Repository.RepositoriesLoadFailed,
                        color = colors.secondaryContent,
                        style = GlasmioTheme.textStyles.footnote,
                    )
                    Text(
                        strings.Common.Retry,
                        modifier =
                            Modifier.clickable(role = Role.Button) { attempt++ }
                                .padding(top = 8.dp),
                        color = colors.accent,
                        style = GlasmioTheme.textStyles.footnote,
                    )
                }
                CurrentRow(title, onDismiss)
            }
            rows.isEmpty() ->
                Text(
                    strings.Repository.NoMatchingRepositories,
                    modifier = Modifier.padding(16.dp),
                    color = colors.secondaryContent,
                    style = GlasmioTheme.textStyles.footnote,
                )
            else ->
                LazyColumn(Modifier.heightIn(max = maxListHeight)) {
                    items(rows, key = { it.name.lowercase() }) { row ->
                        val isCurrent = row.name.equals(title.name, ignoreCase = true)
                        SwitcherRow(row, isCurrent) {
                            onDismiss()
                            if (!isCurrent) open("$GithubWebOrigin/${title.owner}/${row.name}")
                        }
                    }
                    if (load is SwitcherLoad.Loading) {
                        item(key = "loading") {
                            Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.accent,
                                )
                            }
                        }
                    }
                }
        }
    }
}

@Composable
private fun CurrentRow(title: RepositoryTitle, onDismiss: () -> Unit) {
    SwitcherRow(OwnerRepository(title.name, title.isFork, false, false), current = true) {
        onDismiss()
    }
}

@Composable
private fun SwitcherSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val focus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    // The field is attached to the popup window only once it has had a frame.
    LaunchedEffect(Unit) {
        withFrameNanos {}
        focus.requestFocus()
    }
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .border(if (focused) 2.dp else 1.dp, if (focused) colors.accent else colors.separator, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppIcon(
            Lucide.Search,
            contentDescription = null,
            size = 16.dp,
            tint = colors.secondaryContent,
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier =
                Modifier.weight(1f).focusRequester(focus).onFocusChanged { focused = it.isFocused },
            singleLine = true,
            textStyle = GlasmioTheme.textStyles.body.copy(color = colors.content),
            cursorBrush = SolidColor(colors.accent),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) {
                        Text(
                            placeholder,
                            color = colors.tertiaryContent,
                            style = GlasmioTheme.textStyles.body,
                        )
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun SwitcherRow(repository: OwnerRepository, current: Boolean, onClick: () -> Unit) {
    val colors = GlasmioTheme.colors
    Row(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            if (current) {
                AppIcon(Lucide.Check, contentDescription = null, size = 16.dp, tint = colors.content)
            }
        }
        AppIcon(
            if (repository.isFork) Lucide.GitFork else Lucide.BookOpen,
            contentDescription = null,
            size = 16.dp,
            tint = colors.secondaryContent,
        )
        Text(
            repository.name,
            modifier = Modifier.weight(1f),
            color = colors.content,
            style = GlasmioTheme.textStyles.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
