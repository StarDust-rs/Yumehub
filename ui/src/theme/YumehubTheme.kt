package moe.yumeyuka.yumehub.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlassColors
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.core.LocalGlassContentColor
import io.github.neoruaa.glasmio.core.LocalGroupedListIconColor
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider
import moe.yumeyuka.yumehub.data.storage.mmkv.DefaultAccentColorArgb
import moe.yumeyuka.yumehub.locale.ProvideAppStrings
import moe.yumeyuka.yumehub.ui.component.AppIconResolver
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

/** Accent seeds offered in 设置 → 强调色 (GitHub blue + iOS palette). */
val AccentPalette: List<Color> =
    listOf(
        Color(DefaultAccentColorArgb),
        Color(0xFF0A84FF),
        Color(0xFF30D158),
        Color(0xFF64D2FF),
        Color(0xFFBF5AF2),
        Color(0xFFFF375F),
        Color(0xFFFF9F0A),
        Color(0xFFFFD60A),
        Color(0xFF8E8E93),
    )

internal val LocalTopBarBlurEnabled = compositionLocalOf { false }

@Composable
fun detailTitleStyle(weight: FontWeight): TextStyle =
    GlasmioTheme.typography.headlineLarge.copy(
        fontSize = 22.sp,
        lineHeight = 32.sp,
        fontWeight = weight,
    )

@Composable
fun YumehubTheme(
    isDark: Boolean = isSystemInDarkTheme(),
    accent: Color = Color(DefaultAccentColorArgb),
    liquidGlassEnabled: Boolean = false,
    reduceTransparency: Boolean = false,
    topBarBlurEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    ProvideAppStrings {
        val animatedAccent by
            animateColorAsState(accent, tween(durationMillis = 420), label = "accent")
        val colorScheme =
            remember(isDark, animatedAccent) { primerColorScheme(isDark, animatedAccent) }
        GlasmioTheme(
            isDark = isDark,
            colorScheme = colorScheme,
            colors =
                remember(isDark, animatedAccent) { primerGlassColors(isDark, animatedAccent) },
            appearance =
                GlassAppearance(
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceTransparency = reduceTransparency,
                ),
        ) {
            val glassColors = GlasmioTheme.colors
            val miuixColors =
                remember(isDark, glassColors) {
                    val base = if (isDark) miuixDarkColorScheme() else miuixLightColorScheme()
                    base.copy(
                        primary = glassColors.accent,
                        background = glassColors.groupedBackground,
                        onBackground = glassColors.content,
                        surface = glassColors.elevatedBackground,
                        onSurface = glassColors.content,
                        onSurfaceVariantSummary = glassColors.secondaryContent,
                    )
                }
            MiuixTheme(colors = miuixColors) {
                CompositionLocalProvider(LocalTopBarBlurEnabled provides topBarBlurEnabled) {
                    GlasmioIconProvider(
                        resolver = AppIconResolver,
                        defaultTint = {
                            LocalGroupedListIconColor.current
                                ?: LocalGlassContentColor.current
                                ?: LocalGlassColors.current.content
                        },
                        content = content,
                    )
                }
            }
        }
    }
}

fun readableForeground(preferred: Color, background: Color, fallback: Color): Color {
    val opaque = preferred.copy(alpha = 1f)
    val backgroundLuminance = background.luminance()
    fun hasTextContrast(color: Color): Boolean {
        val foregroundLuminance = color.luminance()
        val lighter = maxOf(foregroundLuminance, backgroundLuminance)
        val darker = minOf(foregroundLuminance, backgroundLuminance)
        return (lighter + 0.05f) / (darker + 0.05f) >= 4.5f
    }
    if (hasTextContrast(opaque)) return opaque

    // 尽量保留强调色，只混入足以满足正文对比度的前景色。
    var lower = 0f
    var upper = 1f
    repeat(8) {
        val fraction = (lower + upper) / 2
        if (hasTextContrast(lerp(opaque, fallback, fraction))) upper = fraction
        else lower = fraction
    }
    return lerp(opaque, fallback, upper)
}

/** GitHub Primer neutrals, as used by github.com; only the accent follows the user's choice. */
private fun primerGlassColors(isDark: Boolean, accent: Color): GlassColors =
    defaultGlassColors(isDark, accent)
        .copy(
            content = if (isDark) Color(0xFFF0F6FC) else Color(0xFF1F2328),
            secondaryContent = if (isDark) Color(0xFF9198A1) else Color(0xFF59636E),
            tertiaryContent = if (isDark) Color(0xFF656C76) else Color(0xFF818B98),
            groupedBackground = if (isDark) Color(0xFF0D1117) else Color.White,
            elevatedBackground = if (isDark) Color(0xFF151B23) else Color(0xFFF6F8FA),
            separator = if (isDark) Color(0xFF3D444D) else Color(0xFFD1D9E0),
            destructive = if (isDark) Color(0xFFF85149) else Color(0xFFCF222E),
        )

private fun primerColorScheme(
    isDark: Boolean,
    accent: Color,
): ColorScheme {
    val surface = if (isDark) Color(0xFF0D1117) else Color.White
    val accentLuminance = accent.compositeOver(surface).luminance()
    val blackContrast = (accentLuminance + 0.05f) / 0.05f
    val whiteContrast = 1.05f / (accentLuminance + 0.05f)
    // github.com keeps white labels on its blue buttons.
    val onAccent =
        if (accent == Color(DefaultAccentColorArgb) || whiteContrast > blackContrast) Color.White
        else Color.Black
    return if (isDark) {
        val mutedSurface = Color(0xFF151B23)
        val raisedSurface = Color(0xFF212830)
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.26f),
            onPrimaryContainer = accent,
            background = surface,
            onBackground = Color(0xFFF0F6FC),
            surface = surface,
            onSurface = Color(0xFFF0F6FC),
            surfaceVariant = mutedSurface,
            onSurfaceVariant = Color(0xFF9198A1),
            surfaceDim = surface,
            surfaceBright = raisedSurface,
            surfaceContainerLowest = surface,
            surfaceContainerLow = mutedSurface,
            surfaceContainer = mutedSurface,
            surfaceContainerHigh = raisedSurface,
            surfaceContainerHighest = Color(0xFF262C36),
            outline = Color(0xFF656C76),
            outlineVariant = Color(0xFF3D444D),
            error = Color(0xFFF85149),
        )
    } else {
        val mutedSurface = Color(0xFFF6F8FA)
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.16f),
            onPrimaryContainer = accent,
            background = surface,
            onBackground = Color(0xFF1F2328),
            surface = surface,
            onSurface = Color(0xFF1F2328),
            surfaceVariant = mutedSurface,
            onSurfaceVariant = Color(0xFF59636E),
            surfaceContainerLowest = surface,
            surfaceContainerLow = mutedSurface,
            surfaceContainer = mutedSurface,
            surfaceContainerHigh = Color(0xFFEFF2F5),
            surfaceContainerHighest = Color(0xFFE6EAEF),
            outline = Color(0xFF818B98),
            outlineVariant = Color(0xFFD1D9E0),
            error = Color(0xFFCF222E),
        )
    }
}
