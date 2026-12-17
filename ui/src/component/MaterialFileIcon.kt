package moe.yumeyuka.yumehub.ui.component

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.panpf.sketch.AsyncImage
import io.github.neoruaa.glasmio.core.GlasmioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * File and folder icons from the Material Icon Theme (MIT, https://github.com/material-extensions/vscode-material-icon-theme),
 * the same set the "Material Icons for GitHub" extension draws. The SVGs and the lookup table
 * ship in assets/material-icons.
 */
private class MaterialIconTables(
    val fileNames: Map<String, String>,
    val extensions: Map<String, String>,
    val folders: Map<String, String>,
    val lightFileNames: Map<String, String>,
    val lightExtensions: Map<String, String>,
    val lightFolders: Map<String, String>,
    val defaultFile: String,
    val defaultFolder: String,
)

@Volatile private var cachedTables: MaterialIconTables? = null

private fun materialIconTables(context: Context): MaterialIconTables =
    cachedTables
        ?: synchronized(MaterialIconTables::class.java) {
            cachedTables ?: loadTables(context.applicationContext).also { cachedTables = it }
        }

private fun loadTables(context: Context): MaterialIconTables {
    val maps = HashMap<Char, HashMap<String, String>>()
    context.assets.open("material-icons/map.tsv").bufferedReader().useLines { lines ->
        for (line in lines) {
            val first = line.indexOf('\t')
            val second = line.indexOf('\t', first + 1)
            if (first != 1 || second < 0) continue
            maps.getOrPut(line[0]) { HashMap() }
                .putIfAbsent(line.substring(2, second), line.substring(second + 1))
        }
    }
    val fixed = maps['x'].orEmpty()
    return MaterialIconTables(
        fileNames = maps['f'].orEmpty(),
        extensions = maps['e'].orEmpty(),
        folders = maps['d'].orEmpty(),
        lightFileNames = maps['F'].orEmpty(),
        lightExtensions = maps['E'].orEmpty(),
        lightFolders = maps['D'].orEmpty(),
        defaultFile = fixed["file"] ?: "file",
        defaultFolder = fixed["folder"] ?: "folder",
    )
}

private fun MaterialIconTables.fileIcon(name: String, light: Boolean): String {
    val lower = name.lowercase()
    if (light) lightFileNames[lower]?.let { return it }
    fileNames[lower]?.let { return it }
    // Longest extension first: "a.test.ts" tries "test.ts" before "ts".
    var dot = lower.indexOf('.')
    while (dot >= 0 && dot < lower.length - 1) {
        val extension = lower.substring(dot + 1)
        if (light) lightExtensions[extension]?.let { return it }
        extensions[extension]?.let { return it }
        dot = lower.indexOf('.', dot + 1)
    }
    return defaultFile
}

private fun MaterialIconTables.folderIcon(path: String, light: Boolean): String {
    val trim = charArrayOf('.', '_', '-', '/')
    val full = path.lowercase().trim(*trim)
    val base = full.substringAfterLast('/').trim(*trim)
    for (key in listOf(full, base)) {
        if (light) lightFolders[key]?.let { return it }
        folders[key]?.let { return it }
    }
    return defaultFolder
}

/** The Material Icon Theme icon for a file or folder; [path] lets nested names like .github/workflows match. */
@Composable
fun MaterialFileIcon(
    name: String,
    directory: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    path: String? = null,
) {
    val context = LocalContext.current
    val light = !GlasmioTheme.colors.isDark
    val tables by
        produceState(cachedTables) {
            if (value == null)
                value = withContext(Dispatchers.IO) { materialIconTables(context) }
        }
    val loaded = tables
    if (loaded == null) {
        Spacer(modifier.size(size))
        return
    }
    val icon =
        remember(loaded, name, directory, path, light) {
            if (directory) loaded.folderIcon(path ?: name, light) else loaded.fileIcon(name, light)
        }
    AsyncImage(
        uri = "file:///android_asset/material-icons/$icon.svg",
        contentDescription = null,
        modifier = modifier.size(size),
    )
}
