package com.scttech.android.kotlin.openmartialarts.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
        // Selected tab labels use this, so it follows the primary color rather than staying Material's.
        secondary = secondary ?: primary,
        onSecondary = contentColorFor(secondary ?: primary),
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

/** The school's top bar color, or null when the bar matches the page. */
private val LocalBarColor = staticCompositionLocalOf<Color?> { null }

/** The brand header stays the same in dark mode unless the school says otherwise. */
fun School.barColorFor(dark: Boolean): Color? =
    (darkColors.barColor.takeIf { dark } ?: barColor)?.let(::parseColor)

/** For anything on the top bar that would otherwise be in the primary color, which may be the bar's own. */
@Composable
fun barAccentColor(): Color = LocalBarColor.current?.let(::contentColorFor) ?: MaterialTheme.colorScheme.primary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun schoolTopBarColors(): TopAppBarColors {
    val bar = LocalBarColor.current ?: return TopAppBarDefaults.topAppBarColors()
    val content = contentColorFor(bar)
    return TopAppBarDefaults.topAppBarColors(
        containerColor = bar,
        scrolledContainerColor = bar,
        navigationIconContentColor = content,
        titleContentColor = content,
        actionIconContentColor = content,
    )
}

/** The school's own font from the pack, with its bold if there is one; else the standard type. */
@Composable
private fun schoolTypography(): Typography {
    val assets = LocalContext.current.assets
    return remember(assets) {
        val files = assets.list("").orEmpty()
        val fonts = listOf("font.ttf" to FontWeight.Normal, "font-bold.ttf" to FontWeight.Bold)
            .filter { (file, _) -> file in files }
            .map { (file, weight) -> Font(file, assets, weight) }
        if (fonts.isEmpty()) Typography() else Typography().inFont(FontFamily(fonts))
    }
}

private fun Typography.inFont(family: FontFamily): Typography {
    fun TextStyle.inFamily() = copy(fontFamily = family)
    return copy(
        displayLarge = displayLarge.inFamily(),
        displayMedium = displayMedium.inFamily(),
        displaySmall = displaySmall.inFamily(),
        headlineLarge = headlineLarge.inFamily(),
        headlineMedium = headlineMedium.inFamily(),
        headlineSmall = headlineSmall.inFamily(),
        titleLarge = titleLarge.inFamily(),
        titleMedium = titleMedium.inFamily(),
        titleSmall = titleSmall.inFamily(),
        bodyLarge = bodyLarge.inFamily(),
        bodyMedium = bodyMedium.inFamily(),
        bodySmall = bodySmall.inFamily(),
        labelLarge = labelLarge.inFamily(),
        labelMedium = labelMedium.inFamily(),
        labelSmall = labelSmall.inFamily(),
    )
}

/** A Material theme built around the school's colors, or the standard one until they've been read. */
@Composable
fun SchoolTheme(school: School?, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = school?.isDark(systemDark) ?: systemDark
    val bar = school?.barColorFor(dark)
    val scheme = when {
        school != null -> schoolColors(school, dark)
        systemDark -> darkColorScheme()
        else -> lightColorScheme()
    }
    // The status bar sits on the top bar, the navigation bar on the page.
    SystemBarIcons(statusOnLight = (bar ?: scheme.background).isLight, navigationOnLight = scheme.background.isLight)
    CompositionLocalProvider(LocalBarColor provides bar) {
        MaterialTheme(colorScheme = scheme, typography = schoolTypography(), content = content)
    }
}

/** Keeps the status and navigation bar icons visible when the app's colors differ from the phone's. */
@Composable
private fun SystemBarIcons(statusOnLight: Boolean, navigationOnLight: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    SideEffect {
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = statusOnLight
            isAppearanceLightNavigationBars = navigationOnLight
        }
    }
}
