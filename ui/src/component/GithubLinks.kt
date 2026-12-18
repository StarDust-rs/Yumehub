package moe.yumeyuka.yumehub.ui.component

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import moe.yumeyuka.yumehub.core.model.GithubWebOrigin
import moe.yumeyuka.yumehub.ui.platform.rememberPageLinkHandler

/** github.com page of a user or organization. */
fun profileUrl(login: String): String = "$GithubWebOrigin/$login"

/** github.com page of a repository. */
fun repositoryUrl(owner: String, name: String): String = "$GithubWebOrigin/$owner/$name"

/** Makes a user, organization or repository name open its page, like the links on github.com. */
@Composable
fun Modifier.openOnClick(url: String?, enabled: Boolean = true): Modifier {
    if (url == null) return this
    val open = rememberPageLinkHandler()
    return clickable(enabled = enabled, role = Role.Button) { open(url) }
}

/** A name that behaves like a github.com link: bold, one line, opens [url] when tapped. */
@Composable
fun GithubLinkText(
    text: String,
    url: String?,
    modifier: Modifier = Modifier,
    color: Color = GlasmioTheme.colors.content,
    fontSize: TextUnit = 14.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
) {
    Text(
        text,
        modifier = modifier.openOnClick(url),
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private class LinkSpan(val start: Int, val end: Int, val url: String)

/**
 * [text] with each name in [links] (name to url, in reading order) bold and tappable on its own,
 * like the author and repository in a github.com list row or timeline. A tap is matched to a name
 * by hit-testing the text layout, so no link composables are added to every row. A tap that misses
 * every name goes to [onTap].
 */
@Composable
fun LinkedText(
    text: String,
    links: List<Pair<String?, String?>>,
    modifier: Modifier = Modifier,
    style: TextStyle,
    color: Color,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    onTap: (() -> Unit)? = null,
) {
    val open = rememberPageLinkHandler()
    val latestOnTap = rememberUpdatedState(onTap)
    val layout = remember { arrayOfNulls<TextLayoutResult>(1) }
    val spans =
        remember(text, links) {
            val found = mutableListOf<LinkSpan>()
            var from = 0
            for ((name, url) in links) {
                if (name.isNullOrEmpty() || url == null) continue
                val start = text.indexOf(name, from)
                if (start < 0) continue
                from = start + name.length
                found += LinkSpan(start, from, url)
            }
            found
        }
    val styled =
        remember(text, spans) {
            buildAnnotatedString {
                append(text)
                spans.forEach { addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), it.start, it.end) }
            }
        }
    Text(
        styled,
        modifier =
            modifier.pointerInput(spans) {
                detectTapGestures { position ->
                    val offset = layout[0]?.getOffsetForPosition(position)
                    val hit = offset?.let { at -> spans.firstOrNull { at >= it.start && at < it.end } }
                    if (hit != null) open(hit.url) else latestOnTap.value?.invoke()
                }
            },
        color = color,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        style = style,
        onTextLayout = { layout[0] = it },
    )
}
