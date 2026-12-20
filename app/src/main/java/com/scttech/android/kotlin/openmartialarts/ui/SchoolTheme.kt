package com.scttech.android.kotlin.openmartialarts.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.scttech.android.kotlin.openmartialarts.model.Appearance
import com.scttech.android.kotlin.openmartialarts.model.School

private const val OPAQUE = 0xFF000000
private const val HEX = 16

/** [hex] is "#RRGGBB", which school.json is checked for. */
fun parseColor(hex: String): Color = Color(OPAQUE or hex.removePrefix("#").toLong(HEX))

private const val CONTAINER_TINT = 0.25f
private const val DARK_LIGHTEN = 0.5f

/** Where black text starts to stand out more than white does. */
private const val LIGHT_THRESHOLD = 0.179f

/** How far each kind of panel is shaded from the background toward the text color. */
private const val SHADE_LOW = 0.03f
private const val SHADE = 0.06f
private const val SHADE_HIGH = 0.09f
private const val SHADE_HIGHEST = 0.12f

private val Color.isLight: Boolean get() = luminance() > LIGHT_THRESHOLD

private fun contentColorFor(background: Color): Color = if (background.isLight) Color.Black else Color.White

/** Whether the app should be dark, given whether the phone is. */
fun School.isDark(systemDark: Boolean): Boolean = when (appearance) {
    Appearance.LIGHT -> false
    Appearance.DARK -> true
    else -> systemDark
}

/** The Material colors with the school's laid over them. */
fun schoolColors(school: School, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val own = school.darkColors.takeIf { dark }
    // A dark color that isn't given is a paler version of the light one, so it shows up.
    fun accent(forDark: String?, forLight: String): Color = when {
        forDark != null -> parseColor(forDark)
        dark -> lerp(parseColor(forLight), Color.White, DARK_LIGHTEN)
        else -> parseColor(forLight)
    }
    // A light background would defeat dark mode, so there's no borrowing this one.
    val background = if (dark) own?.backgroundColor else school.backgroundColor
    val painted = background?.let { base.withBackground(parseColor(it)) } ?: base
    val primary = accent(own?.primaryColor, school.primaryColor)
    val secondary = school.secondaryColor?.let { accent(own?.secondaryColor, it) }
        ?: own?.secondaryColor?.let(::parseColor)
    return painted.withAccents(primary, secondary)
}

private fun ColorScheme.withAccents(primary: Color, secondary: Color?): ColorScheme {
    val container = (secondary ?: primary).copy(alpha = CONTAINER_TINT).compositeOver(surface)
    return copy(
        primary = primary,
        onPrimary = contentColorFor(primary),
        secondary = secondary ?: this.secondary,
        onSecondary = secondary?.let(::contentColorFor) ?: onSecondary,
        secondaryContainer = container,
        onSecondaryContainer = contentColorFor(container),
    )
}

/** Repaints the page, and the bars, cards and dialogs on it, with text that can be read against them. */
private fun ColorScheme.withBackground(color: Color): ColorScheme {
    val text = contentColorFor(color)
    fun shade(amount: Float) = lerp(color, text, amount)
    return copy(
        background = color,
        onBackground = text,
        surface = color,
        onSurface = text,
        surfaceVariant = shade(SHADE_HIGH),
        onSurfaceVariant = text,
        surfaceContainerLowest = color,
        surfaceContainerLow = shade(SHADE_LOW),
        surfaceContainer = shade(SHADE),
        surfaceContainerHigh = shade(SHADE_HIGH),
        surfaceContainerHighest = shade(SHADE_HIGHEST),
    )
}

/** A Material theme built around the school's colors, or the standard one until they've been read. */
@Composable
fun SchoolTheme(school: School?, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val scheme = when {
        school != null -> schoolColors(school, school.isDark(systemDark))
        systemDark -> darkColorScheme()
        else -> lightColorScheme()
    }
    SystemBarIcons(onLight = scheme.background.isLight)
    MaterialTheme(colorScheme = scheme, content = content)
}

/** Keeps the status and navigation bar icons visible when the app's colors differ from the phone's. */
@Composable
private fun SystemBarIcons(onLight: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    SideEffect {
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = onLight
            isAppearanceLightNavigationBars = onLight
        }
    }
}
