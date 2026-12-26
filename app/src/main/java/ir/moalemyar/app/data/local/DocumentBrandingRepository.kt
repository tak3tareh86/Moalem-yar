package ir.moalemyar.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

enum class DocumentVisualPreset(
    val code: String,
    val persianLabel: String,
    val description: String,
    val primaryHex: String,
    val accentHex: String,
    val headerBgHex: String,
    val altRowHex: String,
    val borderHex: String
) {
    OFFICIAL(
        code = "official",
        persianLabel = "رسمی زمرد و طلایی",
        description = "مناسب اسناد اداری، کارنامه و لوح رسمی",
        primaryHex = "#004D40",
        accentHex = "#C9A23F",
        headerBgHex = "#E3F1ED",
        altRowHex = "#FAF7EE",
        borderHex = "#355E52"
    ),
    MINIMAL_BW(
        code = "minimal_bw",
        persianLabel = "ساده کم‌مصرف",
        description = "چاپ سیاه‌وسفید اقتصادی و بدون جوهر زیاد",
        primaryHex = "#1E1E1E",
        accentHex = "#616161",
        headerBgHex = "#F2F2F2",
        altRowHex = "#FAFAFA",
        borderHex = "#757575"
    ),
    MODERN_BLUE(
        code = "modern_blue",
        persianLabel = "مدرن آبی اداری",
        description = "تمیز، مدرن و خوانا برای برگه‌های کلاسی",
        primaryHex = "#154C79",
        accentHex = "#D49A2A",
        headerBgHex = "#EAF2F8",
        altRowHex = "#F6FAFD",
        borderHex = "#2E6B9E"
    ),
    PRIMARY_WARM(
        code = "primary_warm",
        persianLabel = "دبستانی گرم",
        description = "صمیمی و انگیزشی برای دوره ابتدایی",
        primaryHex = "#0F6A52",
        accentHex = "#E08E2B",
        headerBgHex = "#FFF7E6",
        altRowHex = "#FDFBF5",
        borderHex = "#C98D3B"
    );

    companion object {
        fun fromCode(code: String?): DocumentVisualPreset =
            entries.firstOrNull { it.code == code } ?: OFFICIAL
    }
}

enum class PersonalDocTemplateKind(val code: String, val persianLabel: String) {
    GENERAL("general", "عمومی / همه اسناد"),
    REPORT_CARD("report_card", "کارنامه"),
    CERTIFICATE("certificate", "لوح تقدیر"),
    EXAM("exam", "برگه امتحانی");

    companion object {
        fun fromCode(code: String?): PersonalDocTemplateKind =
            entries.firstOrNull { it.code == code } ?: GENERAL
    }
}

data class DocumentBrandingSettings(
    val schoolName: String = "",
    val districtName: String = "",
    val schoolYear: String = "",
    val teacherName: String = "",
    val topOrgLine: String = DEFAULT_TOP_ORG_LINE,
    val bismillahText: String = DEFAULT_BISMILLAH,
    val showBismillah: Boolean = true,
    val footerText: String = "",
    val showAppBrandingInFooter: Boolean = false,
    val teacherSignLabel: String = "امضای آموزگار",
    val principalSignLabel: String = "مهر و امضای مدیر آموزشگاه",
    val parentSignLabel: String = "رؤیت و امضای ولی",
    val showPrincipalSign: Boolean = true,
    val showParentSign: Boolean = true,
    val reportCardTitle: String = DEFAULT_REPORT_CARD_TITLE,
    val reportCardShowPhoto: Boolean = true,
    val reportCardShowAttendance: Boolean = true,
    val certificateBismillah: String = DEFAULT_CERT_BISMILLAH,
    val certificateTitle: String = DEFAULT_CERT_TITLE,
    val certificateSubtitle: String = DEFAULT_CERT_SUBTITLE,
    val certificateLead: String = DEFAULT_CERT_LEAD,
    val certificateDefaultBody: String = DEFAULT_CERT_BODY,
    val certificatePoem: String = DEFAULT_CERT_POEM,
    val visualPreset: DocumentVisualPreset = DocumentVisualPreset.OFFICIAL,
    val logoImagePath: String = "",
    val signatureImagePath: String = ""
) {
    fun formatFooter(docTitle: String): String {
        val custom = footerText.trim()
        val parts = mutableListOf<String>()
        if (custom.isNotBlank()) {
            parts += custom
        } else if (schoolName.isNotBlank()) {
            parts += schoolName.trim()
        }
        if (docTitle.isNotBlank()) {
            parts += docTitle.trim()
        }
        if (showAppBrandingInFooter) {
            parts += "معلم‌یار"
        }
        return parts.joinToString("  •  ")
    }

    fun resolvedTopOrgLine(): String {
        val base = topOrgLine.trim()
        val dist = districtName.trim()
        return when {
            base.isNotBlank() && dist.isNotBlank() -> "$base — $dist"
            base.isNotBlank() -> base
            dist.isNotBlank() -> dist
            else -> ""
        }
    }

    fun resolvedSchoolLabel(fallback: String = "آموزش و پرورش"): String =
        schoolName.trim().ifBlank { fallback }

    fun resolvedBismillah(): String =
        if (showBismillah) bismillahText.trim() else ""

    companion object {
        const val DEFAULT_TOP_ORG_LINE = "جمهوری اسلامی ایران — وزارت آموزش و پرورش"
        const val DEFAULT_BISMILLAH = "باسمه تعالی"
        const val DEFAULT_REPORT_CARD_TITLE = "کارنامه توصیفی پیشرفت تحصیلی"
        const val DEFAULT_CERT_BISMILLAH = "« به نام خداوند لوح و قلم »"
        const val DEFAULT_CERT_TITLE = "لـوح تـقـدیـر و تـشـویـق دانـش‌آمـوزی"
        const val DEFAULT_CERT_SUBTITLE = "« مَن لَم یَشکُرِ المَخلوقَ لَم یَشکُرِ الخالِق »"
        const val DEFAULT_CERT_LEAD = "به پاس قدردانی از تلاش‌های صادقانه، ادب، انضباط و شایستگی‌های تحصیلی، این لوح تقدیر تقدیم می‌شود به:"
        const val DEFAULT_CERT_BODY = "با آرزوی درخشش مستمر و پیمودن پله‌های بلند پیروزی، دانایی و موفقیت در تمامی مراحل زندگی."
        const val DEFAULT_CERT_POEM = "« توانـا بود هر که دانـا بود • ز دانـش دل پیـر برنـا بود »"

        val availablePlaceholders: List<Pair<String, String>> = listOf(
            "{نام_دانش_آموز}" to "نام دانش‌آموز",
            "{کلاس}" to "کلاس",
            "{پایه}" to "پایه",
            "{آموزشگاه}" to "آموزشگاه",
            "{آموزگار}" to "آموزگار",
            "{عنوان_تقدیر}" to "عنوان تقدیر",
            "{تاریخ}" to "تاریخ"
        )
    }
}

data class PersonalDocTemplate(
    val id: String,
    val name: String,
    val kind: PersonalDocTemplateKind,
    val settings: DocumentBrandingSettings,
    val updatedAt: Long = System.currentTimeMillis()
)

object DocumentBrandingRepository {
    private const val PREFS_NAME = "moalemyar_doc_branding"
    private const val KEY_SETTINGS = "settings_json"
    private const val KEY_TEMPLATES = "personal_templates_json"

    fun load(context: Context): DocumentBrandingSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SETTINGS, null)
        val base = if (raw.isNullOrBlank()) {
            DocumentBrandingSettings()
        } else {
            runCatching { decodeSettings(JSONObject(raw)) }.getOrDefault(DocumentBrandingSettings())
        }
        // Fallback smoothly to profile preferences if teacher hasn't filled branding fields yet
        val fallbackSchool = runCatching {
            val feat = LocalFeatureRepository(context)
            feat.getPreference("school_name").ifBlank { feat.getPreference("teacher_school") }
        }.getOrDefault("")
        val fallbackTeacher = runCatching {
            val feat = LocalFeatureRepository(context)
            feat.getPreference("teacher_name")
        }.getOrDefault("")
        val examSchool = runCatching {
            context.getSharedPreferences("exam_pdf_settings", Context.MODE_PRIVATE)
                .getString("school_name", "").orEmpty()
        }.getOrDefault("")
        return base.copy(
            schoolName = base.schoolName.ifBlank { fallbackSchool.ifBlank { examSchool } },
            teacherName = base.teacherName.ifBlank { fallbackTeacher }
        )
    }

    fun save(context: Context, settings: DocumentBrandingSettings) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SETTINGS, encodeSettings(settings).toString()).apply()
    }

    fun loadTemplates(context: Context): List<PersonalDocTemplate> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_TEMPLATES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val name = o.optString("name")
                    if (id.isBlank() || name.isBlank()) continue
                    val kind = PersonalDocTemplateKind.fromCode(o.optString("kind"))
                    val sObj = o.optJSONObject("settings") ?: JSONObject()
                    add(
                        PersonalDocTemplate(
                            id = id,
                            name = name,
                            kind = kind,
                            settings = decodeSettings(sObj),
                            updatedAt = o.optLong("updatedAt", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    fun saveTemplate(
        context: Context,
        name: String,
        kind: PersonalDocTemplateKind,
        settings: DocumentBrandingSettings
    ): PersonalDocTemplate {
        val trimmed = name.trim().ifBlank { "قالب ${kind.persianLabel}" }
        val existing = loadTemplates(context).toMutableList()
        val entry = PersonalDocTemplate(
            id = "tpl_${System.currentTimeMillis()}_${(100..999).random()}",
            name = trimmed,
            kind = kind,
            settings = settings,
            updatedAt = System.currentTimeMillis()
        )
        existing.add(0, entry)
        persistTemplates(context, existing)
        return entry
    }

    fun deleteTemplate(context: Context, id: String) {
        val next = loadTemplates(context).filterNot { it.id == id }
        persistTemplates(context, next)
    }

    private fun persistTemplates(context: Context, list: List<PersonalDocTemplate>) {
        val arr = JSONArray()
        list.forEach { tpl ->
            arr.put(JSONObject().apply {
                put("id", tpl.id)
                put("name", tpl.name)
                put("kind", tpl.kind.code)
                put("updatedAt", tpl.updatedAt)
                put("settings", encodeSettings(tpl.settings))
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_TEMPLATES, arr.toString()).apply()
    }

    fun resolvePlaceholders(
        template: String,
        studentName: String = "",
        classTitle: String = "",
        grade: String = "",
        schoolName: String = "",
        teacherName: String = "",
        awardTitle: String = "",
        dateShamsi: String = ""
    ): String {
        return template
            .replace("{نام_دانش_آموز}", studentName)
            .replace("{کلاس}", classTitle)
            .replace("{پایه}", grade)
            .replace("{آموزشگاه}", schoolName)
            .replace("{آموزگار}", teacherName)
            .replace("{عنوان_تقدیر}", awardTitle)
            .replace("{تاریخ}", dateShamsi)
    }

    fun importBrandingImage(context: Context, uri: Uri, tag: String): String {
        val dir = File(context.filesDir, "branding").apply { mkdirs() }
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("خواندن فایل تصویر امکان‌پذیر نیست.")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 640 || bounds.outHeight / sample > 640) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            ?: error("فرمت فایل انتخاب‌شده تصویر معتبر نیست.")
        val outFile = File(dir, "${tag}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 92, fos)
        }
        bmp.recycle()
        return outFile.absolutePath
    }

    fun loadBrandingBitmap(path: String, maxSidePx: Int = 360): Bitmap? {
        if (path.isBlank()) return null
        val f = File(path)
        if (!f.exists() || !f.canRead()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxSidePx || bounds.outHeight / sample > maxSidePx) sample *= 2
            BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }

    fun encodeSettings(s: DocumentBrandingSettings): JSONObject = JSONObject().apply {
        put("schoolName", s.schoolName)
        put("districtName", s.districtName)
        put("schoolYear", s.schoolYear)
        put("teacherName", s.teacherName)
        put("topOrgLine", s.topOrgLine)
        put("bismillahText", s.bismillahText)
        put("showBismillah", s.showBismillah)
        put("footerText", s.footerText)
        put("showAppBrandingInFooter", s.showAppBrandingInFooter)
        put("teacherSignLabel", s.teacherSignLabel)
        put("principalSignLabel", s.principalSignLabel)
        put("parentSignLabel", s.parentSignLabel)
        put("showPrincipalSign", s.showPrincipalSign)
        put("showParentSign", s.showParentSign)
        put("reportCardTitle", s.reportCardTitle)
        put("reportCardShowPhoto", s.reportCardShowPhoto)
        put("reportCardShowAttendance", s.reportCardShowAttendance)
        put("certificateBismillah", s.certificateBismillah)
        put("certificateTitle", s.certificateTitle)
        put("certificateSubtitle", s.certificateSubtitle)
        put("certificateLead", s.certificateLead)
        put("certificateDefaultBody", s.certificateDefaultBody)
        put("certificatePoem", s.certificatePoem)
        put("visualPreset", s.visualPreset.code)
        put("logoImagePath", s.logoImagePath)
        put("signatureImagePath", s.signatureImagePath)
    }

    fun decodeSettings(o: JSONObject): DocumentBrandingSettings {
        val d = DocumentBrandingSettings()
        return DocumentBrandingSettings(
            schoolName = o.optString("schoolName", d.schoolName),
            districtName = o.optString("districtName", d.districtName),
            schoolYear = o.optString("schoolYear", d.schoolYear),
            teacherName = o.optString("teacherName", d.teacherName),
            topOrgLine = o.optString("topOrgLine", d.topOrgLine),
            bismillahText = o.optString("bismillahText", d.bismillahText),
            showBismillah = o.optBoolean("showBismillah", d.showBismillah),
            footerText = o.optString("footerText", d.footerText),
            showAppBrandingInFooter = o.optBoolean("showAppBrandingInFooter", d.showAppBrandingInFooter),
            teacherSignLabel = o.optString("teacherSignLabel", d.teacherSignLabel),
            principalSignLabel = o.optString("principalSignLabel", d.principalSignLabel),
            parentSignLabel = o.optString("parentSignLabel", d.parentSignLabel),
            showPrincipalSign = o.optBoolean("showPrincipalSign", d.showPrincipalSign),
            showParentSign = o.optBoolean("showParentSign", d.showParentSign),
            reportCardTitle = o.optString("reportCardTitle", d.reportCardTitle),
            reportCardShowPhoto = o.optBoolean("reportCardShowPhoto", d.reportCardShowPhoto),
            reportCardShowAttendance = o.optBoolean("reportCardShowAttendance", d.reportCardShowAttendance),
            certificateBismillah = o.optString("certificateBismillah", d.certificateBismillah),
            certificateTitle = o.optString("certificateTitle", d.certificateTitle),
            certificateSubtitle = o.optString("certificateSubtitle", d.certificateSubtitle),
            certificateLead = o.optString("certificateLead", d.certificateLead),
            certificateDefaultBody = o.optString("certificateDefaultBody", d.certificateDefaultBody),
            certificatePoem = o.optString("certificatePoem", d.certificatePoem),
            visualPreset = DocumentVisualPreset.fromCode(o.optString("visualPreset")),
            logoImagePath = o.optString("logoImagePath", d.logoImagePath),
            signatureImagePath = o.optString("signatureImagePath", d.signatureImagePath)
        )
    }
}
