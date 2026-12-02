package app.kese.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Material 3 renk şemasında karşılığı olmayan, uygulamaya özel anlamsal renkler. */
@Immutable
data class KeseColors(
    val income: Color,
    val pending: Color,
    val pendingContainer: Color,
)

private val LightKese = KeseColors(LightTokens.Income, LightTokens.Pending, LightTokens.PendingContainer)
private val DarkKese = KeseColors(DarkTokens.Income, DarkTokens.Pending, DarkTokens.PendingContainer)

val LocalKeseColors = staticCompositionLocalOf { LightKese }

private val LightScheme = lightColorScheme(
    primary = LightTokens.Primary,
    onPrimary = LightTokens.OnPrimary,
    primaryContainer = LightTokens.PrimaryContainer,
    onPrimaryContainer = LightTokens.OnPrimaryContainer,
    secondaryContainer = LightTokens.PrimaryContainer,
    onSecondaryContainer = LightTokens.OnPrimaryContainer,
    background = LightTokens.Background,
    onBackground = LightTokens.OnSurface,
    surface = LightTokens.Surface,
    onSurface = LightTokens.OnSurface,
    surfaceVariant = LightTokens.SurfaceVariant,
    onSurfaceVariant = LightTokens.OnSurfaceVariant,
    surfaceContainer = LightTokens.Surface,
    outline = LightTokens.Outline,
    outlineVariant = LightTokens.Outline,
    error = LightTokens.Error,
)

private val DarkScheme = darkColorScheme(
    primary = DarkTokens.Primary,
    onPrimary = DarkTokens.OnPrimary,
    primaryContainer = DarkTokens.PrimaryContainer,
    onPrimaryContainer = DarkTokens.OnPrimaryContainer,
    secondaryContainer = DarkTokens.PrimaryContainer,
    onSecondaryContainer = DarkTokens.OnPrimaryContainer,
    background = DarkTokens.Background,
    onBackground = DarkTokens.OnSurface,
    surface = DarkTokens.Surface,
    onSurface = DarkTokens.OnSurface,
    surfaceVariant = DarkTokens.SurfaceVariant,
    onSurfaceVariant = DarkTokens.OnSurfaceVariant,
    surfaceContainer = DarkTokens.Surface,
    outline = DarkTokens.Outline,
    outlineVariant = DarkTokens.Outline,
    error = DarkTokens.Error,
)

private val KeseShapes = Shapes(
    small = RoundedCornerShape(11.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

private val KeseTypography = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Tutarlar için: sabit genişlikli rakamlar, sağa hizalı listelerde kaymaz. */
val AmountTextStyle = TextStyle(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")

@Composable
fun KeseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalKeseColors provides if (darkTheme) DarkKese else LightKese) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = KeseTypography,
            shapes = KeseShapes,
            content = content,
        )
    }
}

object Kese {
    val colors: KeseColors
        @Composable get() = LocalKeseColors.current
}
