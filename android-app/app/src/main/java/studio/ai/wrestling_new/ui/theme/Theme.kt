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
    AccentPreset("أسود ملكي", 0xFF000000L),
    AccentPreset("أحمر الحلبة", 0xFFDC2626L),
    AccentPreset("ذهبي البطولة", 0xFFD97706L),
    AccentPreset("أزرق سماكداون", 0xFF2563EBL),
    AccentPreset("أخضر الزمرد", 0xFF059669L),
    AccentPreset("بنفسجي ملكي", 0xFF7C3AEDL),
    AccentPreset("سماوي كهربائي", 0xFF0891B2L),
    AccentPreset("برتقالي ناري", 0xFFEA580CL),
    AccentPreset("وردي جريء", 0xFFDB2777L)
)

enum class AppFontStyle(val wireValue: String, val label: String) {
    DEFAULT("default", "عصري متوازن"),
    DISPLAY("display", "رياضي بارز"),
    CLASSIC("classic", "كلاسيكي صحفي"),
    MONO("mono", "تقني رقمي");

    companion object {
        fun fromWire(value: String): AppFontStyle =
            entries.firstOrNull { it.wireValue == value } ?: DEFAULT
    }
}

enum class AppShapeStyle(val wireValue: String, val label: String) {
    ROUNDED("rounded", "ناعم قياسي"),
    SHARP("sharp", "حواف حادة"),
    PILL("pill", "دائري ناعم");

    companion object {
        fun fromWire(value: String): AppShapeStyle =
            entries.firstOrNull { it.wireValue == value } ?: ROUNDED
    }
}

enum class BottomNavStyle(val wireValue: String, val label: String) {
    GLASS("glass", "زجاجي شفاف"),
    SOLID("solid", "داكن/صلب"),
    ACCENT("accent", "بلون التطبيق");

    companion object {
        fun fromWire(value: String): BottomNavStyle =
            entries.firstOrNull { it.wireValue == value } ?: GLASS
    }
}

data class AppAccentColors(
    val primary: Color,
    val bright: Color,
    val onPrimary: Color,
    val border: Color,
    val isUltraDark: Boolean,
    val hex: String
)

data class AppAppearanceConfig(
    val fontStyle: AppFontStyle = AppFontStyle.DEFAULT,
    val shapeStyle: AppShapeStyle = AppShapeStyle.ROUNDED,
    val bottomNavStyle: BottomNavStyle = BottomNavStyle.GLASS,
    val showBottomBookmarks: Boolean = false
) {
    val buttonRadiusDp: Int
        get() = when (shapeStyle) {
            AppShapeStyle.SHARP -> 4
            AppShapeStyle.PILL -> 22
            AppShapeStyle.ROUNDED -> 10
        }

    val cardRadiusDp: Int
        get() = when (shapeStyle) {
            AppShapeStyle.SHARP -> 6
            AppShapeStyle.PILL -> 22
            AppShapeStyle.ROUNDED -> 16
        }
}

fun contrastOnColor(bg: Color): Color =
    if (bg.luminance() > 0.45f) Color(0xFF090A0F) else Color.White

fun brightenAccentColor(color: Color, darkTheme: Boolean): Color {
    val lum = color.luminance()
    return if (darkTheme) {
        when {
            lum < 0.08f -> Color(0xFFFAFAFA)
            lum < 0.35f -> lerp(color, Color.White, 0.24f)
            else -> color
        }
    } else {
        if (lum > 0.45f) lerp(color, Color.Black, 0.2f) else color
    }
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
        border = CrimsonAccent.copy(alpha = 0.45f),
        isUltraDark = false,
        hex = "#DC2626"
    )
}

val LocalAppAppearance = staticCompositionLocalOf {
    AppAppearanceConfig()
}

val MaterialTheme.appAccent: AppAccentColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAppAccent.current

val MaterialTheme.appAppearance: AppAppearanceConfig
    @Composable
    @ReadOnlyComposable
    get() = LocalAppAppearance.current

val WrestlingFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.ExtraBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Black)
)

fun resolveFontFamily(styleWire: String): FontFamily = when (styleWire) {
    "classic" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    "display" -> WrestlingFontFamily
    else -> WrestlingFontFamily
}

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

private fun buildTypography(fontFamily: FontFamily, isDisplay: Boolean): Typography {
    val titleWeight = if (isDisplay) FontWeight.ExtraBold else FontWeight.Bold
    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = titleWeight,
            fontSize = 32.sp,
            lineHeight = 40.sp
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = titleWeight,
            fontSize = 28.sp,
            lineHeight = 36.sp
        ),
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = titleWeight,
            fontSize = 24.sp,
            lineHeight = 32.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = titleWeight,
            fontSize = 24.sp,
            lineHeight = 32.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = titleWeight,
            fontSize = 21.sp,
            lineHeight = 29.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 26.sp
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = titleWeight,
            fontSize = 21.sp,
            lineHeight = 29.sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = titleWeight,
            fontSize = 16.sp,
            lineHeight = 24.sp
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 24.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 22.sp
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 18.sp
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontFeatureSettings = "tnum"
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            fontFeatureSettings = "tnum"
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontFeatureSettings = "tnum"
        )
    )
}

@Composable
fun WrestlingNewsTheme(
    darkTheme: Boolean = true,
    accentColorArgb: Long = DEFAULT_ACCENT_COLOR_ARGB,
    appearance: AppAppearanceConfig = AppAppearanceConfig(),
    content: @Composable () -> Unit
) {
    val primary = Color(accentColorArgb.toInt())
    val isUltraDark = primary.luminance() < 0.08f
    val onPrimary = contrastOnColor(primary)
    val bright = brightenAccentColor(primary, darkTheme)
    val border = if (isUltraDark) {
        if (darkTheme) Color(0xFF3F3F46) else Color(0xFF18181B)
    } else {
        primary.copy(alpha = 0.45f)
    }
    val accentColors = AppAccentColors(
        primary = primary,
        bright = bright,
        onPrimary = onPrimary,
        border = border,
        isUltraDark = isUltraDark,
        hex = colorToHex(primary)
    )
    val palette = if (darkTheme) {
        DarkPalette.copy(primary = primary, onPrimary = onPrimary)
    } else {
        LightPalette.copy(primary = primary, onPrimary = onPrimary)
    }
    val fontFamily = resolveFontFamily(appearance.fontStyle.wireValue)
    val typography = buildTypography(fontFamily, appearance.fontStyle == AppFontStyle.DISPLAY)

    CompositionLocalProvider(
        LocalAppAccent provides accentColors,
        LocalAppAppearance provides appearance
    ) {
        MaterialTheme(
            colorScheme = palette,
            typography = typography
        ) {
            ProvideTextStyle(
                value = TextStyle(fontFamily = fontFamily),
                content = content
            )
        }
    }
}
