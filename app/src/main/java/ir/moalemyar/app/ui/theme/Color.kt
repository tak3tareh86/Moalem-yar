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
    val previewSwatch: Color,
    val matchingAppThemeCode: String
) {
    MINT_WHITE(
        code = "mint_white",
        persianTitle = "سبز نعنایی زمردی (پیش‌فرض)",
        description = "هماهنگ با تم سبز زمردی — روشن و شاداب",
        primary = Color(0xFFF8FCFA),
        mid = Color(0xFFEEF7F4),
        secondary = Color(0xFFDCEEE7),
        previewSwatch = Color(0xFFB9DFD2),
        matchingAppThemeCode = "emerald_gold"
    ),
    ICE_BLUE(
        code = "ice_blue",
        persianTitle = "آبی یاقوتی یخی",
        description = "هماهنگ با تم سرمه‌ای آکادمیک — رسمی و آرام",
        primary = Color(0xFFF5F8FC),
        mid = Color(0xFFE9F0F8),
        secondary = Color(0xFFD5E3F2),
        previewSwatch = Color(0xFFB1C9E4),
        matchingAppThemeCode = "royal_navy"
    ),
    PEARL_LAVENDER(
        code = "pearl_lavender",
        persianTitle = "یاسی ارغوانی مرواریدی",
        description = "هماهنگ با تم بنفش یاقوتی مدرن — لطیف و شیک",
        primary = Color(0xFFFAF6FC),
        mid = Color(0xFFF1EAF7),
        secondary = Color(0xFFE3D6F0),
        previewSwatch = Color(0xFFCAB4E2),
        matchingAppThemeCode = "academic_plum"
    ),
    WARM_IVORY(
        code = "warm_ivory",
        persianTitle = "گلبهی زرشکی لطیف",
        description = "هماهنگ با تم زرشکی کتابخانه — گرم و کتابی",
        primary = Color(0xFFFCF7F8),
        mid = Color(0xFFF6ECEF),
        secondary = Color(0xFFECDAE0),
        previewSwatch = Color(0xFFDCBAC5),
        matchingAppThemeCode = "burgundy_classic"
    ),
    SILVER_MIST(
        code = "silver_mist",
        persianTitle = "فیروزه‌ای سربی روشن",
        description = "هماهنگ با تم آبی نفتی و فیروزه‌ای — خنک و کم‌خستگی",
        primary = Color(0xFFF4FAFB),
        mid = Color(0xFFE8F3F5),
        secondary = Color(0xFFD5E8EC),
        previewSwatch = Color(0xFFB0D3DA),
        matchingAppThemeCode = "slate_ocean"
    );

    fun matchingAppTheme(): AppColorTheme = AppColorTheme.fromCode(matchingAppThemeCode)

    companion object {
        fun fromCode(code: String?): CardColorTheme =
            entries.firstOrNull { it.code == code } ?: MINT_WHITE

        fun forAppTheme(appTheme: AppColorTheme): CardColorTheme =
            entries.firstOrNull { it.matchingAppThemeCode == appTheme.code } ?: MINT_WHITE
    }
}

enum class AppColorTheme(
    val code: String,
    val persianTitle: String,
    val description: String,
    val forest: Color,
    val forestDeep: Color,
    val emerald: Color,
    val emeraldLight: Color,
    val turquoise: Color,
    val turquoiseLight: Color,
    val jade: Color,
    val gold: Color,
    val goldLight: Color,
    val goldDeep: Color,
    val ivory: Color,
    val ink: Color,
    val mutedInk: Color,
    val onDark: Color,
    val dividerGold: Color,
    val nocturnalStops: List<Color>,
    val swatchColors: List<Color>
) {
    EMERALD_GOLD(
        code = "emerald_gold",
        persianTitle = "سبز زمردی (پیش‌فرض)",
        description = "زمردی عمیق و طلایی اصیل معلم‌یار",
        forest = Color(0xFF064B43),
        forestDeep = Color(0xFF002F2D),
        emerald = Color(0xFF007565),
        emeraldLight = Color(0xFF008D78),
        turquoise = Color(0xFF00A99A),
        turquoiseLight = Color(0xFF35C3AD),
        jade = Color(0xFF23866F),
        gold = Color(0xFFE7B94F),
        goldLight = Color(0xFFFFE6A3),
        goldDeep = Color(0xFFB9822F),
        ivory = Color(0xFFF3F9F7),
        ink = Color(0xFF10221E),
        mutedInk = Color(0xFF4B665D),
        onDark = Color(0xFFF5FAF8),
        dividerGold = Color(0x88E7B94F),
        nocturnalStops = listOf(
            Color(0xFF011212),
            Color(0xFF042220),
            Color(0xFF07312C),
            Color(0xFF021615)
        ),
        swatchColors = listOf(Color(0xFF002F2D), Color(0xFF007565), Color(0xFF00A99A), Color(0xFFE7B94F))
    ),
    ROYAL_NAVY(
        code = "royal_navy",
        persianTitle = "سرمه‌ای آکادمیک",
        description = "یاقوتی کبود و کهربایی، رسمی و آرام برای مطالعه",
        forest = Color(0xFF102A43),
        forestDeep = Color(0xFF091929),
        emerald = Color(0xFF1E4E79),
        emeraldLight = Color(0xFF2B6CB0),
        turquoise = Color(0xFF3B82A6),
        turquoiseLight = Color(0xFF63B3ED),
        jade = Color(0xFF2C6E91),
        gold = Color(0xFFE6B34B),
        goldLight = Color(0xFFFFE4A3),
        goldDeep = Color(0xFFB88424),
        ivory = Color(0xFFF2F6FA),
        ink = Color(0xFF0F1E2E),
        mutedInk = Color(0xFF486581),
        onDark = Color(0xFFF4F8FC),
        dividerGold = Color(0x88E6B34B),
        nocturnalStops = listOf(
            Color(0xFF050C14),
            Color(0xFF0A1A2B),
            Color(0xFF112942),
            Color(0xFF06101B)
        ),
        swatchColors = listOf(Color(0xFF091929), Color(0xFF1E4E79), Color(0xFF3B82A6), Color(0xFFE6B34B))
    ),
    ACADEMIC_PLUM(
        code = "academic_plum",
        persianTitle = "بنفش یاقوتی مدرن",
        description = "نیلی و ارغوانی با رزگلد ملایم، خلاقانه و شیک",
        forest = Color(0xFF31214F),
        forestDeep = Color(0xFF1E1336),
        emerald = Color(0xFF523683),
        emeraldLight = Color(0xFF6B46A8),
        turquoise = Color(0xFF8561C5),
        turquoiseLight = Color(0xFFB294E6),
        jade = Color(0xFF5E4392),
        gold = Color(0xFFE8B872),
        goldLight = Color(0xFFFFE6C2),
        goldDeep = Color(0xFFBA8341),
        ivory = Color(0xFFF6F3FA),
        ink = Color(0xFF1F1633),
        mutedInk = Color(0xFF5A4B78),
        onDark = Color(0xFFF8F5FC),
        dividerGold = Color(0x88E8B872),
        nocturnalStops = listOf(
            Color(0xFF0E091A),
            Color(0xFF18102C),
            Color(0xFF251942),
            Color(0xFF110B1F)
        ),
        swatchColors = listOf(Color(0xFF1E1336), Color(0xFF523683), Color(0xFF8561C5), Color(0xFFE8B872))
    ),
    BURGUNDY_CLASSIC(
        code = "burgundy_classic",
        persianTitle = "زرشکی کتابخانه",
        description = "عنابی کلاسیک و برنجی، گرم و دانشگاهی",
        forest = Color(0xFF4F1A2A),
        forestDeep = Color(0xFF2F0E18),
        emerald = Color(0xFF7A263D),
        emeraldLight = Color(0xFF993450),
        turquoise = Color(0xFFB34D66),
        turquoiseLight = Color(0xFFDA8297),
        jade = Color(0xFF86334B),
        gold = Color(0xFFE9BD60),
        goldLight = Color(0xFFFFE8B5),
        goldDeep = Color(0xFFB9882D),
        ivory = Color(0xFFFAF4F5),
        ink = Color(0xFF261017),
        mutedInk = Color(0xFF6B4651),
        onDark = Color(0xFFFCF6F7),
        dividerGold = Color(0x88E9BD60),
        nocturnalStops = listOf(
            Color(0xFF16070B),
            Color(0xFF260C14),
            Color(0xFF38131E),
            Color(0xFF19080D)
        ),
        swatchColors = listOf(Color(0xFF2F0E18), Color(0xFF7A263D), Color(0xFFB34D66), Color(0xFFE9BD60))
    ),
    SLATE_OCEAN(
        code = "slate_ocean",
        persianTitle = "آبی نفتی و فیروزه‌ای",
        description = "سربی اقیانوسی با شنی طلایی، خنک و کم‌خستگی",
        forest = Color(0xFF183642),
        forestDeep = Color(0xFF0D2028),
        emerald = Color(0xFF24596B),
        emeraldLight = Color(0xFF2F7287),
        turquoise = Color(0xFF3B93A8),
        turquoiseLight = Color(0xFF6EC3D6),
        jade = Color(0xFF2D6F82),
        gold = Color(0xFFE4B962),
        goldLight = Color(0xFFFFE7B3),
        goldDeep = Color(0xFFB68831),
        ivory = Color(0xFFF2F8FA),
        ink = Color(0xFF10242C),
        mutedInk = Color(0xFF4A6873),
        onDark = Color(0xFFF4F9FB),
        dividerGold = Color(0x88E4B962),
        nocturnalStops = listOf(
            Color(0xFF071115),
            Color(0xFF0F2129),
            Color(0xFF16303B),
            Color(0xFF09151A)
        ),
        swatchColors = listOf(Color(0xFF0D2028), Color(0xFF24596B), Color(0xFF3B93A8), Color(0xFFE4B962))
    );

    companion object {
        fun fromCode(code: String?): AppColorTheme =
            entries.firstOrNull { it.code == code } ?: EMERALD_GOLD
    }
}

/**
 * Reactive palette backing the entire Moalem-Yar UI.
 * Defaults to Emerald Gold and switches instantaneously when the user picks another AppColorTheme.
 */
object MoalemYarColors {
    var currentAppTheme by mutableStateOf(AppColorTheme.EMERALD_GOLD)
        private set

    var currentCardTheme by mutableStateOf(CardColorTheme.MINT_WHITE)
        private set

    fun setAppTheme(theme: AppColorTheme) {
        currentAppTheme = theme
    }

    fun setAppThemeByCode(code: String?) {
        currentAppTheme = AppColorTheme.fromCode(code)
    }

    fun setCardTheme(theme: CardColorTheme) {
        currentCardTheme = theme
    }

    fun setCardThemeByCode(code: String?) {
        currentCardTheme = CardColorTheme.fromCode(code)
    }

    // Main identity (reactive to selected AppColorTheme)
    val Forest: Color get() = currentAppTheme.forest
    val ForestDeep: Color get() = currentAppTheme.forestDeep
    val Emerald: Color get() = currentAppTheme.emerald
    val EmeraldLight: Color get() = currentAppTheme.emeraldLight
    val Turquoise: Color get() = currentAppTheme.turquoise
    val TurquoiseLight: Color get() = currentAppTheme.turquoiseLight
    val Jade: Color get() = currentAppTheme.jade

    // Restrained warm metallic accents
    val Gold: Color get() = currentAppTheme.gold
    val GoldLight: Color get() = currentAppTheme.goldLight
    val GoldDeep: Color get() = currentAppTheme.goldDeep

    // Light ink for dark primary surfaces
    val Ivory: Color get() = currentAppTheme.ivory

    // Reactive card surfaces driven by the selected CardColorTheme
    val IvoryLight: Color get() = currentCardTheme.primary
    val Cream: Color get() = currentCardTheme.secondary

    // Text and separators
    val Ink: Color get() = currentAppTheme.ink
    val MutedInk: Color get() = currentAppTheme.mutedInk
    val OnDark: Color get() = currentAppTheme.onDark
    val DividerGold: Color get() = currentAppTheme.dividerGold
}
