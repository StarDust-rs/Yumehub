package moe.yumeyuka.yumehub.ui.platform

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import moe.yumeyuka.yumehub.data.browser.openExternalUri
import moe.yumeyuka.yumehub.locale.LocalAppStrings

@Composable
fun rememberExternalUriHandler(): (String) -> Unit {
    val open = rememberExternalUriOpener()
    return remember(open) { { url -> open(url) } }
}

/** Returns whether the external activity was launched, reporting a failed launch once. */
@Composable
fun rememberExternalUriOpener(): (String) -> Boolean {
    val context = LocalContext.current
    val failureMessage = LocalAppStrings.current.Common.ExternalLinkOpenFailed
    return remember(context, failureMessage) {
        { url ->
            val opened = openExternalUri(context, url)
            if (!opened) {
                Toast.makeText(context, failureMessage, Toast.LENGTH_SHORT).show()
            }
            opened
        }
    }
}
