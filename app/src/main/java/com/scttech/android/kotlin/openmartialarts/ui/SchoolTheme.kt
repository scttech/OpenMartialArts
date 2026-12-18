package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.core.graphics.toColorInt

fun parseColor(hex: String): Color = Color(hex.toColorInt())

private const val CONTAINER_TINT = 0.25f
private const val DARK_LIGHTEN = 0.5f
private const val LIGHT_THRESHOLD = 0.4f

private fun contentColorFor(background: Color): Color =
    if (background.luminance() > LIGHT_THRESHOLD) Color.Black else Color.White

/** A Material theme built around the school's primary color. */
@Composable
fun SchoolTheme(primaryColor: String?, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = if (primaryColor == null) {
        base
    } else {
        val brand = parseColor(primaryColor)
        val primary = if (dark) lerp(brand, Color.White, DARK_LIGHTEN) else brand
        val container = primary.copy(alpha = CONTAINER_TINT).compositeOver(base.surface)
        base.copy(
            primary = primary,
            onPrimary = contentColorFor(primary),
            secondaryContainer = container,
            onSecondaryContainer = base.onSurface,
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
