package studio.ai.wrestling_new.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import studio.ai.wrestling_new.R

val ObsidianBg = Color(0xFF090A0F)
val ObsidianSurface = Color(0xFF12151C)
val ObsidianBorder = Color(0xFF232733)
val LightBg = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightBorder = Color(0xFFE2E8F0)

const val DEFAULT_ACCENT_COLOR_ARGB: Long = 0xFFDC2626L

val CrimsonAccent = Color(0xFFDC2626)
val CrimsonBright = Color(0xFFEF4444)
val ChampionshipGold = Color(0xFFF59E0B)
val EmeraldAction = Color(0xFF10B981)
val SkyReply = Color(0xFF0EA5E9)
val MutedDarkText = Color(0xFFA1A1AA)
val MutedLightText = Color(0xFF64748B)

data class AccentPreset(val name: String, val argb: Long)

val AccentColorPresets = listOf(
    AccentPreset("أحمر الحلبة", 0xFFDC2626L),
    AccentPreset("ذهبي البطولة", 0xFFD97706L),
    AccentPreset("أزرق سماكداون", 0xFF2563EBL),
    AccentPreset("أخضر الزمرد", 0xFF059669L),
    AccentPreset("بنفسجي ملكي", 0xFF7C3AEDL),
    AccentPreset("سماوي كهربائي", 0xFF0891B2L),
    AccentPreset("برتقالي ناري", 0xFFEA580CL),
    AccentPreset("وردي جريء", 0xFFDB2777L)
)

data class AppAccentColors(
    val primary: Color,
    val bright: Color,
    val onPrimary: Color,
    val hex: String
)

fun contrastOnColor(bg: Color): Color =
    if (bg.luminance() > 0.45f) Color(0xFF090A0F) else Color.White

fun brightenAccentColor(color: Color, darkTheme: Boolean): Color =
    if (darkTheme) {
        if (color.luminance() < 0.35f) lerp(color, Color.White, 0.22f) else color
    } else {
        if (color.luminance() > 0.45f) lerp(color, Color.Black, 0.2f) else color
    }

fun colorToHex(color: Color): String {
    val rgb = color.toArgb() and 0x00FFFFFF
    return "#%06X".format(rgb)
}

fun parseHexColorOrNull(raw: String): Color? {
    val cleaned = raw.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val rgb = cleaned.toLongOrNull(16) ?: return null
    return Color((0xFF000000L or rgb).toInt())
}

val LocalAppAccent = staticCompositionLocalOf {
    AppAccentColors(
        primary = CrimsonAccent,
        bright = CrimsonBright,
        onPrimary = Color.White,
        hex = "#DC2626"
    )
}

val MaterialTheme.appAccent: AppAccentColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAppAccent.current

val WrestlingFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.ExtraBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Black)
)

private val DarkPalette = darkColorScheme(
    primary = CrimsonAccent,
    onPrimary = Color.White,
    secondary = ChampionshipGold,
    onSecondary = Color.Black,
    background = ObsidianBg,
    onBackground = Color(0xFFF4F4F5),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF1A1E28),
    onSurfaceVariant = MutedDarkText,
    outline = ObsidianBorder
)

private val LightPalette = lightColorScheme(
    primary = CrimsonAccent,
    onPrimary = Color.White,
    secondary = ChampionshipGold,
    onSecondary = Color.Black,
    background = LightBg,
    onBackground = Color(0xFF0F172A),
    surface = LightSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = MutedLightText,
    outline = LightBorder
)

private val WrestlingTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    displayMedium = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    displaySmall = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 29.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 29.sp
    ),
    titleMedium = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    titleSmall = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = WrestlingFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun WrestlingNewsTheme(
    darkTheme: Boolean = true,
    accentColorArgb: Long = DEFAULT_ACCENT_COLOR_ARGB,
    content: @Composable () -> Unit
) {
    val primary = Color(accentColorArgb.toInt())
    val onPrimary = contrastOnColor(primary)
    val bright = brightenAccentColor(primary, darkTheme)
    val accentColors = AppAccentColors(
        primary = primary,
        bright = bright,
        onPrimary = onPrimary,
        hex = colorToHex(primary)
    )
    val palette = if (darkTheme) {
        DarkPalette.copy(primary = primary, onPrimary = onPrimary)
    } else {
        LightPalette.copy(primary = primary, onPrimary = onPrimary)
    }

    CompositionLocalProvider(LocalAppAccent provides accentColors) {
        MaterialTheme(
            colorScheme = palette,
            typography = WrestlingTypography
        ) {
            ProvideTextStyle(
                value = TextStyle(fontFamily = WrestlingFontFamily),
                content = content
            )
        }
    }
}
