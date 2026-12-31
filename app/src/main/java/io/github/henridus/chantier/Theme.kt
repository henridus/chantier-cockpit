package io.github.henridus.chantier

// Colours and type, light and dark.

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
)

data class Palette(
    val sombre: Boolean,
    val bleu: Color, val bleuVif: Color, val bleuFonce: Color, val bleuPale: Color,
    val encre: Color, val texte: Color, val gravier: Color, val trait: Color, val carte: Color,
    val verre: Color, val bordVerre: Color, val fond1: Color, val fond2: Color, val fond3: Color,
    val degrade1: Color, val degrade2: Color,
    val rouge: Color, val rougePale: Color, val orange: Color, val orangePale: Color, val vert: Color, val vertPale: Color,
    val bouton: Color, val surBouton: Color, val conseil: Color, val surConseil: Color,
)

val PaletteClaire = Palette(
    sombre = false,
    bleu = Color(0xFF0079C3), bleuVif = Color(0xFF1180C8), bleuFonce = Color(0xFF005A92), bleuPale = Color(0xFFE5F1F9),
    encre = Color(0xFF18232D), texte = Color(0xFF33424F), gravier = Color(0xFF66727E), trait = Color(0xFFD9E0E5), carte = Color.White,
    verre = Color(0xA8FFFFFF), bordVerre = Color(0x1F004880), fond1 = Color(0xFFEAF2F9), fond2 = Color(0xFFDFEAF5), fond3 = Color(0xFFF5F9FD),
    degrade1 = Color(0xFF0079C3), degrade2 = Color(0xFF0A9BC0),
    rouge = Color(0xFFB42318), rougePale = Color(0xFFFBE9E7), orange = Color(0xFFC95D07), orangePale = Color(0xFFFCEBDD),
    vert = Color(0xFF2B7A4B), vertPale = Color(0xFFE3F2E9),
    bouton = Color(0xFF18232D), surBouton = Color.White, conseil = Color(0xFFDCEBF6), surConseil = Color(0xFF005A92),
)

val PaletteSombre = Palette(
    sombre = true,
    bleu = Color(0xFF3FA0E0), bleuVif = Color(0xFF5BB0EA), bleuFonce = Color(0xFF8CC8F0), bleuPale = Color(0xFF0F2A3D),
    encre = Color(0xFFEEF3F7), texte = Color(0xFFCFD8E0), gravier = Color(0xFF93A1AD), trait = Color(0xFF2A3642), carte = Color(0xFF16202A),
    verre = Color(0x14FFFFFF), bordVerre = Color(0x268CC8F0), fond1 = Color(0xFF0B121A), fond2 = Color(0xFF0E1A26), fond3 = Color(0xFF0A1520),
    degrade1 = Color(0xFF005A92), degrade2 = Color(0xFF0A7FA0),
    rouge = Color(0xFFF47066), rougePale = Color(0xFF331815), orange = Color(0xFFF08A3C), orangePale = Color(0xFF33210F),
    vert = Color(0xFF5CC48A), vertPale = Color(0xFF12291C),
    bouton = Color(0xFFEEF3F7), surBouton = Color(0xFF0B121A), conseil = Color(0xFF0F2A3D), surConseil = Color(0xFF8CC8F0),
)

val LocalPalette = staticCompositionLocalOf { PaletteClaire }

object Charte {
    val p: Palette @Composable get() = LocalPalette.current

    @Composable
    fun couleurModule(id: String): Color = when (id) {
        "prospection" -> p.bleu; "pub" -> p.orange; "gestion" -> p.vert; "ia" -> Color(0xFF5B4BD6); else -> p.gravier
    }

    @Composable
    fun couleurCategorie(c: String): Color = when (c) {
        "Machine" -> Color(0xFF4A5A6A); "Publicité" -> p.orange; "Prospection" -> p.bleu; "Gestion" -> p.vert
        "Agents" -> Color(0xFF5B4BD6); else -> p.gravier
    }
}

private fun typo(p: Palette) = Typography(
    headlineLarge = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 27.sp, lineHeight = 33.sp, color = p.encre),
    headlineMedium = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, color = p.encre),
    titleLarge = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp, color = p.encre),
    titleMedium = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, color = p.encre),
    titleSmall = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp, color = p.encre),
    bodyLarge = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, color = p.texte),
    bodyMedium = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp, color = p.texte),
    bodySmall = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 18.sp, color = p.gravier),
    labelLarge = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.8.sp),
)

@Composable
fun ThemeApp(content: @Composable () -> Unit) {
    val p = if (isSystemInDarkTheme()) PaletteSombre else PaletteClaire
    val schema = if (p.sombre) darkColorScheme(
        primary = p.bleu, onPrimary = p.surBouton, secondary = p.bleuFonce, error = p.rouge,
        background = p.fond1, surface = p.carte, surfaceVariant = p.bleuPale, onBackground = p.encre, onSurface = p.encre,
        onSurfaceVariant = p.gravier, outline = p.trait, outlineVariant = p.trait,
    ) else lightColorScheme(
        primary = p.bleu, onPrimary = Color.White, secondary = p.bleuFonce, error = p.rouge,
        background = p.fond1, surface = p.carte, surfaceVariant = p.bleuPale, onBackground = p.encre, onSurface = p.encre,
        onSurfaceVariant = p.gravier, outline = p.trait, outlineVariant = p.trait,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = schema, typography = typo(p), content = content)
    }
}
