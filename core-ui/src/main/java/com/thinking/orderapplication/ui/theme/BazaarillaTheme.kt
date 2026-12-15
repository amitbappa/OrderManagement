package com.thinking.orderapplication.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Semantic design tokens shared by approved Customer UI surfaces. */
object BazaarillaDesign {
    val brandOrange = Color(0xFFEA580C)
    val primaryAction = Color(0xFFC2410C)
    val background = Color(0xFFFAF9F6)
    val cardSurface = Color.White
    val selectedSurface = Color(0xFFFFF1E6)
    val primaryText = Color(0xFF1F2937)
    val secondaryText = Color(0xFF4B5563)
    val border = Color(0xFFE5E7EB)
    val neutralSurface = Color(0xFFF3F4F6)
    val statusError = Color(0xFFB91C1C)
    val marketSupportingSurface = Color(0xFFF0F6EA)
    val spacingExtraSmall = 4.dp
    val spacingSmall = 8.dp
    val spacingMedium = 12.dp
    val screenInset = 16.dp
    val cardShape = RoundedCornerShape(16.dp)
    val controlShape = RoundedCornerShape(12.dp)
    val compactIconSize = 20.dp
    val iconSize = 24.dp
    val touchTarget = 48.dp
    val priceSize = 18.sp
    val statusSuccess = Color(0xFF166534)
}

private val BazaarillaLightColors = lightColorScheme(
    primary = BazaarillaDesign.primaryAction,
    onPrimary = Color.White,
    primaryContainer = BazaarillaDesign.selectedSurface,
    onPrimaryContainer = BazaarillaDesign.primaryAction,
    secondary = BazaarillaDesign.secondaryText,
    onSecondary = Color.White,
    secondaryContainer = BazaarillaDesign.neutralSurface,
    onSecondaryContainer = BazaarillaDesign.primaryText,
    background = BazaarillaDesign.background,
    onBackground = BazaarillaDesign.primaryText,
    surface = BazaarillaDesign.cardSurface,
    onSurface = BazaarillaDesign.primaryText,
    surfaceVariant = BazaarillaDesign.neutralSurface,
    onSurfaceVariant = BazaarillaDesign.secondaryText,
    surfaceContainerLow = BazaarillaDesign.background,
    surfaceContainer = BazaarillaDesign.neutralSurface,
    outline = BazaarillaDesign.secondaryText,
    outlineVariant = BazaarillaDesign.border,
    error = BazaarillaDesign.statusError,
    onError = Color.White,
)

@Composable
fun BazaarillaTheme(enabled: Boolean = true, content: @Composable () -> Unit) {
    if (!enabled) {
        content()
        return
    }
    val typography = MaterialTheme.typography
    MaterialTheme(
        colorScheme = BazaarillaLightColors,
        typography = typography.copy(
            headlineSmall = typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
            titleLarge = typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
            titleMedium = typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
            bodyMedium = typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp),
            labelLarge = typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
            labelMedium = typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
            labelSmall = typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        ),
        content = content,
    )
}
