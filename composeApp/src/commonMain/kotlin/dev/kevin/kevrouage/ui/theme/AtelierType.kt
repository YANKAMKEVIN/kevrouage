package dev.kevin.kevrouage.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevrouage.resources.Res
import dev.kevin.kevrouage.resources.black_ops_one_regular
import dev.kevin.kevrouage.resources.nunito_bold
import dev.kevin.kevrouage.resources.nunito_extrabold
import dev.kevin.kevrouage.resources.nunito_regular
import dev.kevin.kit.ui.i18n.scriptAware
import org.jetbrains.compose.resources.Font

/**
 * Typographie : Black Ops One, la lettre au pochoir des caisses et des plaques d'atelier, pour les titres,
 * les boutons et les chiffres ; Nunito pour le texte courant. Par défaut tout s'écrit au graphite, sur le
 * calque ; ce qui se pose sur l'acier ou le bois passe au calque avec [onSteel].
 */
@Immutable
data class AtelierTypography(
    /** Titres d'émotion (victoire, échec) et nom du jeu sur sa plaque. */
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

@Composable
fun atelierTypography(): AtelierTypography {
    val stencilLatin = FontFamily(Font(Res.font.black_ops_one_regular, FontWeight.Normal))
    val sansLatin =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    val stencil = scriptAware(stencilLatin)
    val sans = scriptAware(sansLatin)
    // Hors de l'écriture latine, la police du système prend le relais : elle a besoin de son gras.
    val stencilWeight = if (stencil == stencilLatin) FontWeight.Normal else FontWeight.Bold

    fun stencil(
        size: Int,
        line: Int,
        color: Color = EtabliColors.Graphite,
    ) = TextStyle(fontFamily = stencil, fontWeight = stencilWeight, fontSize = size.sp, lineHeight = line.sp, color = color)

    fun sans(
        weight: FontWeight,
        size: Int,
        line: Int,
        color: Color,
    ) = TextStyle(fontFamily = sans, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, color = color)
    return AtelierTypography(
        display = stencil(34, 38),
        title = stencil(26, 30),
        heading = stencil(18, 22),
        button = stencil(22, 24),
        number = stencil(18, 20),
        body = sans(FontWeight.Normal, 16, 22, EtabliColors.Graphite),
        bodyStrong = sans(FontWeight.ExtraBold, 16, 22, EtabliColors.Graphite),
        label = sans(FontWeight.Bold, 13, 16, EtabliColors.GraphiteSoft),
        caption = sans(FontWeight.Normal, 12, 15, EtabliColors.GraphiteSoft),
    )
}

/** Le même style, écrit au calque sur l'acier ou le bois ([soft] : calque passé, pour le secondaire). */
fun TextStyle.onSteel(soft: Boolean = false): TextStyle = copy(color = if (soft) EtabliColors.TracingFaded else EtabliColors.Tracing)

val LocalAtelierTypography = staticCompositionLocalOf<AtelierTypography> { error("AtelierTheme absent") }
