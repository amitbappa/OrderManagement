package com.thinking.orderapplication.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** V1.0 presentation tokens shared by approved Customer UI surfaces. */
object BazaarillaDesign {
    val primaryAction = Color(0xFFC2410C)
    val spacingSmall = 8.dp
    val spacingMedium = 12.dp
    val screenInset = 16.dp
    val cardShape = RoundedCornerShape(16.dp)
    val controlShape = RoundedCornerShape(12.dp)
    val iconSize = 24.dp
    val touchTarget = 48.dp
    val statusSuccess = Color(0xFF166534)
}

private val BazaarillaLightColors = lightColorScheme(
    primary = BazaarillaDesign.primaryAction,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF1E6),
    onPrimaryContainer = Color(0xFFC2410C),
    secondary = Color(0xFF4B5563),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3F4F6),
    onSecondaryContainer = Color(0xFF1F2937),
    background = Color(0xFFFAF9F6),
    onBackground = Color(0xFF1F2937),
    surface = Color.White,
    onSurface = Color(0xFF1F2937),
    surfaceVariant = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFF4B5563),
    surfaceContainerLow = Color(0xFFFAF9F6),
    surfaceContainer = Color(0xFFF3F4F6),
    outline = Color(0xFF4B5563),
    outlineVariant = Color(0xFFE5E7EB),
    error = Color(0xFFB91C1C),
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
        ),
        content = content,
    )
}
