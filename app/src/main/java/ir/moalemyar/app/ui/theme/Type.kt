package ir.moalemyar.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.R

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn, FontWeight.Medium),
    Font(R.font.vazirmatn, FontWeight.SemiBold),
    Font(R.font.vazirmatn, FontWeight.Bold),
    Font(R.font.vazirmatn, FontWeight.ExtraBold)
)

val MoalemYarTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        displayMedium = base.displayMedium.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        displaySmall = base.displaySmall.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        headlineLarge = base.headlineLarge.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        headlineMedium = base.headlineMedium.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        headlineSmall = base.headlineSmall.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        titleLarge = base.titleLarge.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleMedium = base.titleMedium.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleSmall = base.titleSmall.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        bodyLarge = base.bodyLarge.copy(fontFamily = VazirmatnFontFamily, letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = VazirmatnFontFamily, letterSpacing = 0.sp),
        bodySmall = base.bodySmall.copy(fontFamily = VazirmatnFontFamily, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        labelMedium = base.labelMedium.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        labelSmall = base.labelSmall.copy(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Medium, letterSpacing = 0.sp)
    )
}
