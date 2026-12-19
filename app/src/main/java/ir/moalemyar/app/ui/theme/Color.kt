package ir.moalemyar.app.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class CardColorTheme(
    val code: String,
    val persianTitle: String,
    val description: String,
    val primary: Color,
    val mid: Color,
    val secondary: Color,
    val previewSwatch: Color
) {
    MINT_WHITE(
        code = "mint_white",
        persianTitle = "سفید نعنایی",
        description = "روشن، تمیز و شاداب (پیش‌فرض)",
        primary = Color(0xFFFAFDFB),
        mid = Color(0xFFF3F9F7),
        secondary = Color(0xFFE5F2EE),
        previewSwatch = Color(0xFFD2ECE4)
    ),
    WARM_IVORY(
        code = "warm_ivory",
        persianTitle = "عاجی طلایی",
        description = "گرم و کتابی، هماهنگ با حاشیه طلایی",
        primary = Color(0xFFFFFCF3),
        mid = Color(0xFFFCF6E6),
        secondary = Color(0xFFF5EBD2),
        previewSwatch = Color(0xFFF2DCAC)
    ),
    ICE_BLUE(
        code = "ice_blue",
        persianTitle = "آبی آسمانی یخی",
        description = "خنک، آرام‌بخش و منظم",
        primary = Color(0xFFF7FBFF),
        mid = Color(0xFFEEF6FE),
        secondary = Color(0xFFDFEEFC),
        previewSwatch = Color(0xFFC7E1FA)
    ),
    PEARL_LAVENDER(
        code = "pearl_lavender",
        persianTitle = "یاسی مرواریدی",
        description = "لطیف، مدرن و چشم‌نواز",
        primary = Color(0xFFFBF8FF),
        mid = Color(0xFFF5EEFE),
        secondary = Color(0xFFEBE0FA),
        previewSwatch = Color(0xFFDCC7FA)
    ),
    SILVER_MIST(
        code = "silver_mist",
        persianTitle = "طوسی نقره‌ای",
        description = "خنثی، مینیمال و رسمی",
        primary = Color(0xFFFAFAFC),
        mid = Color(0xFFF2F4F7),
        secondary = Color(0xFFE5E9EE),
        previewSwatch = Color(0xFFD1D8E0)
    );

    companion object {
        fun fromCode(code: String?): CardColorTheme =
            entries.firstOrNull { it.code == code } ?: MINT_WHITE
    }
}

/**
 * Emerald Gold palette tuned to the supplied Moalem-Yar reference:
 * deep petrol teal, rich emerald/turquoise, warm ivory and champagne gold.
 */
object MoalemYarColors {
    var currentCardTheme by mutableStateOf(CardColorTheme.MINT_WHITE)
        private set

    fun setCardTheme(theme: CardColorTheme) {
        currentCardTheme = theme
    }

    fun setCardThemeByCode(code: String?) {
        currentCardTheme = CardColorTheme.fromCode(code)
    }

    // Main identity: deep teal and emerald
    val Forest = Color(0xFF064B43)
    val ForestDeep = Color(0xFF002F2D)
    val Emerald = Color(0xFF007565)
    val EmeraldLight = Color(0xFF008D78)
    val Turquoise = Color(0xFF00A99A)
    val TurquoiseLight = Color(0xFF35C3AD)
    val Jade = Color(0xFF23866F)

    // Restrained warm metallic accents
    val Gold = Color(0xFFE7B94F)
    val GoldLight = Color(0xFFFFE6A3)
    val GoldDeep = Color(0xFFB9822F)

    // Light ink for dark emerald surfaces (kept high-contrast regardless of card theme)
    val Ivory = Color(0xFFF3F9F7)

    // Reactive card surfaces driven by the selected CardColorTheme
    val IvoryLight: Color get() = currentCardTheme.primary
    val Cream: Color get() = currentCardTheme.secondary

    // Text and separators
    val Ink = Color(0xFF10221E)
    val MutedInk = Color(0xFF4B665D)
    val OnDark = Color(0xFFF5FAF8)
    val DividerGold = Color(0x88E7B94F)
}
