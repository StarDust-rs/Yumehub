package moe.yumeyuka.yumehub.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
