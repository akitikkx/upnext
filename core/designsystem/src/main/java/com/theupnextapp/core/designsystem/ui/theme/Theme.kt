/*
 * MIT License
 *
 * Copyright (c) 2022 Ahmed Tikiwa
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.theupnextapp.core.designsystem.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.theupnextapp.domain.Theme

private val DarkColorTheme =
    darkColorScheme(
        primary = UpnextPrimaryGold,
        onPrimary = UpnextTextInverse,
        secondary = UpnextSecondarySlate,
        onSecondary = UpnextTextInverse,
        background = UpnextBackgroundDark,
        onBackground = UpnextTextPrimary,
        surface = UpnextSurfaceDark,
        onSurface = UpnextTextSecondary,
        surfaceVariant = UpnextSurfaceVariantDark,
        onSurfaceVariant = UpnextTextPrimary,
        tertiary = UpnextPrimaryGold,
    )

private val LightColorTheme =
    lightColorScheme(
        primary = Teal200,
        secondary = Purple200,
        tertiary = Teal700,
    )

val LocalReducedMotion = staticCompositionLocalOf { false }

val LocalHideSpoilers = staticCompositionLocalOf { false }

@Composable
fun UpnextTheme(
    themeState: Theme = Theme.SYSTEM,
    dynamicColor: Boolean = false,
    reducedMotion: Boolean = false,
    hideSpoilers: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme =
        when (themeState) {
            Theme.LIGHT -> false
            Theme.DARK -> true
            Theme.SYSTEM -> isSystemInDarkTheme()
        }

    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DarkColorTheme
            else -> LightColorTheme
        }

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalHideSpoilers provides hideSpoilers,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
