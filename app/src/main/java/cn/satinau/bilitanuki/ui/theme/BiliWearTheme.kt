package cn.satinau.bilitanuki.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.dynamicColorScheme

/**
 * BiliTanuki MD3E 主题：
 * - Wear OS 6 (API 36+) 优先启用系统动态取色 dynamicColorScheme()
 * - 默认回退为 Bilibili 樱花粉高对比度 OLED 暗色 MD3E 色板
 */
val BiliExpressiveColorScheme = ColorScheme(
    primary = Color(0xFFFFB1C8),
    primaryDim = Color(0xFFFF7DA6),
    primaryContainer = Color(0xFF7B2949),
    onPrimary = Color(0xFF5E1133),
    onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = Color(0xFF8CD0FF),
    secondaryDim = Color(0xFF5EB8F5),
    secondaryContainer = Color(0xFF004C6D),
    onSecondary = Color(0xFF00354E),
    onSecondaryContainer = Color(0xFFC9E6FF),
    tertiary = Color(0xFFFFB95C),
    tertiaryDim = Color(0xFFE09B3D),
    tertiaryContainer = Color(0xFF633F00),
    onTertiary = Color(0xFF452B00),
    onTertiaryContainer = Color(0xFFFFDDB3),
    surfaceContainerLow = Color(0xFF151316),
    surfaceContainer = Color(0xFF1E1B1F),
    surfaceContainerHigh = Color(0xFF2B262C),
    onSurface = Color(0xFFECE0E4),
    onSurfaceVariant = Color(0xFFD5C2C8),
    outline = Color(0xFF9E8C92),
    outlineVariant = Color(0xFF514348),
    background = Color(0xFF000000),
    onBackground = Color(0xFFECE0E4),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun BiliWearTheme(
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = remember(context, useDynamicColor) {
        if (useDynamicColor) {
            runCatching { dynamicColorScheme(context) }.getOrNull() ?: BiliExpressiveColorScheme
        } else {
            BiliExpressiveColorScheme
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
