package ru.kumgk.schedule

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val ManropeFamily = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_semibold, FontWeight.Bold),
)

val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_semibold, FontWeight.Bold),
)

enum class AppPalette(
    val id: String,
    val title: String,
    val swatchColors: List<Color>,
) {
    BLUE("blue", "Синяя", listOf(Color(0xFF1F7AE0), Color(0xFF35C3F3), Color(0xFFA8ECFF))),
    TURQUOISE("turquoise", "Бирюзовая", listOf(Color(0xFF0FA3B1), Color(0xFF3EE6C4), Color(0xFFB8FFF0))),
    EMERALD("emerald", "Изумрудная", listOf(Color(0xFF1FA85C), Color(0xFF7BE36A), Color(0xFFE0FF9A))),
    VIOLET("violet", "Фиолетовая", listOf(Color(0xFF6C5CFF), Color(0xFFB36BFF), Color(0xFFFFB3F0))),
    SUNSET("sunset", "Закат", listOf(Color(0xFFFF4F7B), Color(0xFFFF8A3D), Color(0xFFFFD65C))),
    RASPBERRY("raspberry", "Малиновая", listOf(Color(0xFFE0287D), Color(0xFFFF6FAE), Color(0xFFFFC4E1)));

    companion object {
        fun fromId(id: String?): AppPalette = entries.firstOrNull { it.id == id } ?: BLUE
    }
}

@Immutable
data class KgkColors(
    val bg: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val text: Color,
    val textSecondary: Color,
    val textSoft: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentActiveBg: Color,
    val accentActiveText: Color,
    val pine: Color,
    val alert: Color,
    val alertSoft: Color,
    val border: Color,
    val borderSubtle: Color,
    val dashedBorder: Color,
    val primaryBtnBg: Color,
    val primaryBtnText: Color,
    val heroBg: Color,
    val wedge1: Color,
    val wedge2: Color,
    val wedge3: Color,
    val grad1: Color,
    val grad2: Color,
    val grad3: Color,
    val isDark: Boolean,
)

private data class WedgeTones(val w1: Color, val w2: Color, val w3: Color, val g1: Color, val g2: Color, val g3: Color)
private data class LightTones(val bg: Color, val soft: Color, val line: Color, val green: Color, val greenSoft: Color, val hero: Color)
private data class DarkTones(val bg: Color, val card: Color, val soft: Color, val line: Color, val green: Color, val greenSoft: Color, val hero: Color)

private fun paletteColors(palette: AppPalette, dark: Boolean): KgkColors {
    val (w1, w2, w3, g1, g2, g3) = when (palette) {
        AppPalette.BLUE -> WedgeTones(
            Color(0xFF05438F), Color(0xFF0A6CC2), Color(0xFF35C3F3),
            Color(0xFF1F7AE0), Color(0xFF35C3F3), Color(0xFFA8ECFF),
        )
        AppPalette.TURQUOISE -> WedgeTones(
            Color(0xFF04606E), Color(0xFF0B8F98), Color(0xFF4FE0D6),
            Color(0xFF0FA3B1), Color(0xFF3EE6C4), Color(0xFFB8FFF0),
        )
        AppPalette.EMERALD -> WedgeTones(
            Color(0xFF14603A), Color(0xFF23894F), Color(0xFF6EE79A),
            Color(0xFF1FA85C), Color(0xFF7BE36A), Color(0xFFE0FF9A),
        )
        AppPalette.VIOLET -> WedgeTones(
            Color(0xFF3D248F), Color(0xFF6A45D6), Color(0xFFBDA6FF),
            Color(0xFF6C5CFF), Color(0xFFB36BFF), Color(0xFFFFB3F0),
        )
        AppPalette.SUNSET -> WedgeTones(
            Color(0xFF8F2D4A), Color(0xFFE0603A), Color(0xFFFFC163),
            Color(0xFFFF4F7B), Color(0xFFFF8A3D), Color(0xFFFFD65C),
        )
        AppPalette.RASPBERRY -> WedgeTones(
            Color(0xFF7D1650), Color(0xFFC42A73), Color(0xFFFF9CC8),
            Color(0xFFE0287D), Color(0xFFFF6FAE), Color(0xFFFFC4E1),
        )
    }

    return if (!dark) {
        val (bg, soft, line, green, greenSoft, hero) = when (palette) {
            AppPalette.BLUE -> LightTones(Color(0xFFEAF0F6), Color(0xFFD9E3ED), Color(0xFFC8D5E2), Color(0xFF0A62B5), Color(0xFFDFEBF5), Color(0xFF16294A))
            AppPalette.TURQUOISE -> LightTones(Color(0xFFEAF0F3), Color(0xFFD9E4E8), Color(0xFFC6D6DC), Color(0xFF00707A), Color(0xFFDEECEE), Color(0xFF0E3138))
            AppPalette.EMERALD -> LightTones(Color(0xFFEBF0F0), Color(0xFFDBE5E3), Color(0xFFC9D7D6), Color(0xFF197342), Color(0xFFE1EDE6), Color(0xFF12291D))
            AppPalette.VIOLET -> LightTones(Color(0xFFEFEDF7), Color(0xFFE1DFEF), Color(0xFFD1D0E5), Color(0xFF6236C9), Color(0xFFEBE5F8), Color(0xFF221A48))
            AppPalette.SUNSET -> LightTones(Color(0xFFF3EEED), Color(0xFFE9E1DE), Color(0xFFDAD2D0), Color(0xFFB3470F), Color(0xFFF5E7E0), Color(0xFF3A1D24))
            AppPalette.RASPBERRY -> LightTones(Color(0xFFF2ECF1), Color(0xFFE8DDE6), Color(0xFFDACDD9), Color(0xFFAD1D62), Color(0xFFF4E2EB), Color(0xFF38142C))
        }
        val ink = Color(0xFF14223C)
        val mute = Color(0xFF52607A)
        KgkColors(
            bg = bg,
            surface = Color(0xFFFFFFFF),
            surfaceMuted = soft,
            text = ink,
            textSecondary = mute,
            textSoft = ink,
            accent = green,
            accentSoft = greenSoft,
            accentActiveBg = green,
            accentActiveText = Color(0xFFFFFFFF),
            pine = green,
            alert = Color(0xFFB5050B),
            alertSoft = Color(0xFFFBE5E4),
            border = line,
            borderSubtle = line,
            dashedBorder = line,
            primaryBtnBg = ink,
            primaryBtnText = bg,
            heroBg = hero,
            wedge1 = w1,
            wedge2 = w2,
            wedge3 = w3,
            grad1 = g1,
            grad2 = g2,
            grad3 = g3,
            isDark = false,
        )
    } else {
        val (bg, card, soft, line, green, greenSoft, hero) = when (palette) {
            AppPalette.BLUE -> DarkTones(Color(0xFF0C131B), Color(0xFF17222F), Color(0xFF213043), Color(0xFF2C3D51), Color(0xFF4FB4F5), Color(0xFF1E374E), Color(0xFF162541))
            AppPalette.TURQUOISE -> DarkTones(Color(0xFF0B141A), Color(0xFF16232E), Color(0xFF203340), Color(0xFF2A404E), Color(0xFF3FD5D0), Color(0xFF1B3E46), Color(0xFF102B34))
            AppPalette.EMERALD -> DarkTones(Color(0xFF0C1417), Color(0xFF18232A), Color(0xFF22333A), Color(0xFF2E4046), Color(0xFF5FD089), Color(0xFF213D38), Color(0xFF12251F))
            AppPalette.VIOLET -> DarkTones(Color(0xFF10121B), Color(0xFF1C2030), Color(0xFF292F43), Color(0xFF363B52), Color(0xFFB39CFF), Color(0xFF323250), Color(0xFF1E1A40))
            AppPalette.SUNSET -> DarkTones(Color(0xFF131215), Color(0xFF202128), Color(0xFF2F2F37), Color(0xFF3E3B43), Color(0xFFFFA066), Color(0xFF413331), Color(0xFF301C24))
            AppPalette.RASPBERRY -> DarkTones(Color(0xFF131119), Color(0xFF201F2C), Color(0xFF2F2D3E), Color(0xFF3E384B), Color(0xFFFF85B8), Color(0xFF412E42), Color(0xFF2F162A))
        }
        val ink = Color(0xFFEAF1FB)
        val mute = Color(0xFF95A5C0)
        KgkColors(
            bg = bg,
            surface = card,
            surfaceMuted = soft,
            text = ink,
            textSecondary = mute,
            textSoft = ink,
            accent = green,
            accentSoft = greenSoft,
            accentActiveBg = green,
            accentActiveText = Color(0xFF07101A),
            pine = green,
            alert = Color(0xFFFF827C),
            alertSoft = Color(0xFF341A19),
            border = line,
            borderSubtle = line,
            dashedBorder = line,
            primaryBtnBg = ink,
            primaryBtnText = bg,
            heroBg = hero,
            wedge1 = w1,
            wedge2 = w2,
            wedge3 = w3,
            grad1 = g1,
            grad2 = g2,
            grad3 = g3,
            isDark = true,
        )
    }
}

val LightKgkColors = paletteColors(AppPalette.BLUE, dark = false)
val DarkKgkColors = paletteColors(AppPalette.BLUE, dark = true)

val LocalKgkColors = staticCompositionLocalOf { LightKgkColors }

private val EditorialTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ManropeFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 48.sp,
        lineHeight = 50.sp,
        letterSpacing = (-1.2).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = ManropeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = ManropeFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = ManropeFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun KgkTheme(
    darkTheme: Boolean,
    appPalette: AppPalette = AppPalette.BLUE,
    hasCustomBg: Boolean = false,
    content: @Composable () -> Unit,
) {
    val basePalette = paletteColors(appPalette, darkTheme)
    val palette = if (hasCustomBg) {
        if (darkTheme) {
            basePalette.copy(
                surface = basePalette.surface.copy(alpha = 0.88f),
                surfaceMuted = basePalette.surfaceMuted.copy(alpha = 0.88f),
            )
        } else {
            basePalette.copy(
                surface = basePalette.surface.copy(alpha = 0.90f),
                surfaceMuted = basePalette.surfaceMuted.copy(alpha = 0.90f),
            )
        }
    } else {
        basePalette
    }
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            secondary = palette.pine,
            background = palette.bg,
            surface = palette.surface,
            onBackground = palette.text,
            onSurface = palette.text,
            outline = palette.border,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            secondary = palette.pine,
            background = palette.bg,
            surface = palette.surface,
            onBackground = palette.text,
            onSurface = palette.text,
            outline = palette.border,
        )
    }

    CompositionLocalProvider(LocalKgkColors provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = EditorialTypography,
            content = content,
        )
    }
}

fun Modifier.dashedRoundedBorder(
    color: Color,
    radius: Dp = 16.dp,
    strokeWidth: Dp = 1.dp,
): Modifier = drawBehind {
    val stroke = Stroke(
        width = strokeWidth.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()), 0f),
    )
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
        style = stroke,
    )
}
