package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = MintPill,
    onPrimaryContainer = MintAccentText,
    secondary = EmeraldBright,
    onSecondary = Color.White,
    secondaryContainer = MintSoft,
    onSecondaryContainer = InkPrimary,
    tertiary = ReadTickBlue,
    onTertiary = Color.White,
    background = LightSurface,
    onBackground = InkPrimary,
    surface = LightSurface,
    onSurface = InkPrimary,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightOutline,
    outline = LightOutline,
    outlineVariant = LightSurfaceHigh,
    error = MissedCallRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = DarkBackground,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = MintSoft,
    secondary = OnlineGreen,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = DarkInkPrimary,
    tertiary = ReadTickBlue,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkOutline,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceContainer,
    error = Color(0xFFF28B82),
    onError = DarkBackground
)

@Immutable
data class ChatPalette(
    val outgoingBubble: Color,
    val incomingBubble: Color,
    val bubbleText: Color,
    val bubbleMeta: Color,
    val readTick: Color,
    val unreadBadge: Color,
    val wallpaperBase: Color,
    val wallpaperOverlayAlpha: Float,
    val guestBannerBg: Color,
    val guestBannerContent: Color,
    val onlineDot: Color,
    val brandTitle: Color,
    val divider: Color
)

private val LightChatPalette = ChatPalette(
    outgoingBubble = MintSoft,
    incomingBubble = LightSurface,
    bubbleText = InkPrimary,
    bubbleMeta = InkSecondary,
    readTick = ReadTickBlue,
    unreadBadge = EmeraldBright,
    wallpaperBase = LightWallpaperBase,
    wallpaperOverlayAlpha = 0.0f,
    guestBannerBg = GuestAmberBgLight,
    guestBannerContent = GuestAmber,
    onlineDot = OnlineGreen,
    brandTitle = EmeraldPrimary,
    divider = LightSurfaceHigh
)

private val DarkChatPalette = ChatPalette(
    outgoingBubble = EmeraldDarkContainer,
    incomingBubble = DarkSurfaceContainer,
    bubbleText = DarkInkPrimary,
    bubbleMeta = DarkInkSecondary,
    readTick = ReadTickBlue,
    unreadBadge = EmeraldBright,
    wallpaperBase = DarkBackground,
    wallpaperOverlayAlpha = 0.88f,
    guestBannerBg = GuestAmberBgDark,
    guestBannerContent = Color(0xFFFCD34D),
    onlineDot = OnlineGreen,
    brandTitle = DarkInkPrimary,
    divider = DarkSurfaceContainer
)

val LocalChatPalette = staticCompositionLocalOf { LightChatPalette }

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun WhatsAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val chatPalette = if (darkTheme) DarkChatPalette else LightChatPalette

    CompositionLocalProvider(LocalChatPalette provides chatPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
