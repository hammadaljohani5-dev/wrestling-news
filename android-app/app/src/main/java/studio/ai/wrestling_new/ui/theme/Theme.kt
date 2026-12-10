package studio.ai.wrestling_new.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ObsidianBg = Color(0xFF0A0B0E)
val ObsidianSurface = Color(0xFF12141A)
val ObsidianBorder = Color(0xFF27272A)
val LightBg = Color(0xFFFAFAFA)
val LightSurface = Color(0xFFFFFFFF)
val LightBorder = Color(0xFFE4E4E7)

val CrimsonAccent = Color(0xFFDC2626)
val CrimsonBright = Color(0xFFEF4444)
val ChampionshipGold = Color(0xFFF59E0B)
val EmeraldAction = Color(0xFF10B981)
val SkyReply = Color(0xFF0EA5E9)
val MutedDarkText = Color(0xFFA1A1AA)
val MutedLightText = Color(0xFF71717A)

private val DarkPalette = darkColorScheme(
    primary = CrimsonAccent,
    onPrimary = Color.White,
    secondary = ChampionshipGold,
    onSecondary = Color.Black,
    background = ObsidianBg,
    onBackground = Color(0xFFF4F4F5),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF181B22),
    onSurfaceVariant = MutedDarkText,
    outline = ObsidianBorder
)

private val LightPalette = lightColorScheme(
    primary = CrimsonAccent,
    onPrimary = Color.White,
    secondary = ChampionshipGold,
    onSecondary = Color.Black,
    background = LightBg,
    onBackground = Color(0xFF18181B),
    surface = LightSurface,
    onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFF4F4F5),
    onSurfaceVariant = MutedLightText,
    outline = LightBorder
)

private val WrestlingTypography = Typography(
    titleLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun WrestlingNewsTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkPalette else LightPalette,
        typography = WrestlingTypography,
        content = content
    )
}
