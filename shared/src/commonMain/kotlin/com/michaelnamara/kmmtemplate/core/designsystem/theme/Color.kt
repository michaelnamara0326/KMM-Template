package com.michaelnamara.kmmtemplate.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// 換品牌色時只要改這裡。可用 Material Theme Builder 產生整組色票。
private val Primary = Color(0xFF3F5AA9)
private val OnPrimary = Color(0xFFFFFFFF)
private val PrimaryContainer = Color(0xFFDCE1FF)
private val OnPrimaryContainer = Color(0xFF00164E)
private val Secondary = Color(0xFF595D72)
private val Tertiary = Color(0xFF75546F)

private val PrimaryDark = Color(0xFFB5C4FF)
private val OnPrimaryDark = Color(0xFF00287D)
private val PrimaryContainerDark = Color(0xFF24418F)
private val OnPrimaryContainerDark = Color(0xFFDCE1FF)
private val SecondaryDark = Color(0xFFC2C5DD)
private val TertiaryDark = Color(0xFFE3BADA)

internal val LightColors = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = Secondary,
    tertiary = Tertiary,
)

internal val DarkColors = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    tertiary = TertiaryDark,
)
