package ir.moalemyar.app.data.local

import android.content.Context
import android.database.Cursor

/**
 * مخزن مرکزی استودیو تولید محتوای آموزشی (کاملاً آفلاین، بدون شبکه و بدون هوش مصنوعی).
 * مدیریت پروژه‌ها، قالب‌ها، ادغام با بانک سؤال/آزمون/طرح درس و تبدیل کاربرگ‌های قدیمی.
 */
class StudioRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db get() = MoalemYarDatabase.getInstance(appContext)
    private val eduRepo by lazy { LocalEducationRepository(appContext) }

    fun ensureBuiltInTemplatesSeeded() {
        val now = System.currentTimeMillis()
        // به‌روزرسانی امن عناوین و توضیحات قالب‌های پیش‌فرض قدیمی (بدون تغییر قالب‌های شخصی یا پروژه‌های معلم)
        val renames = listOf(
            "قالب کاربرگ استاندارد درس" to "کاربرگ استاندارد درس",
            "قالب برگه تمرین ریاضی" to "تمرین جمع دو‌رقمی ریاضی",
            "قالب خواندن و درک مطلب" to "خواندن و درک مطلب",
            "قالب املا و واژه‌آموزی" to "املا و واژه‌آموزی",
            "قالب مجموعه فلش‌کارت جدول ضرب" to "فلش‌کارت جدول ضرب",
            "قالب فعالیت و بازی گروهی کلاس" to "فعالیت و بازی گروهی کلاس"
        )
        val freshTemplates = builtInTemplates()
        renames.forEach { (oldTitle, newTitle) ->
            val fresh = freshTemplates.firstOrNull { it.title == newTitle } ?: return@forEach
            db.writableDatabase.update(
                "studio_templates",
                LocalRecordFactory.values(
                    "title" to fresh.title,
                    "description" to fresh.description,
                    "updated_at" to now
                ),
                "is_built_in = 1 AND title = ?",
                arrayOf(oldTitle)
            )
        }
        freshTemplates.firstOrNull { it.title == "جدول پیگیری مطالعه و تمرین هفتگی" }?.let { fresh ->
            db.writableDatabase.update(
                "studio_templates",
                LocalRecordFactory.values(
                    "description" to fresh.description,
                    "payload_json" to fresh.payloadJson,
                    "updated_at" to now
                ),
                "is_built_in = 1 AND title = ? AND description LIKE ?",
                arrayOf(fresh.title, "%۶ ردیف و ۶ ستون%")
            )
        }

        val existingRows = db.query("studio_templates", arrayOf("id", "title", "page_settings_json"), "is_built_in = 1").use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(Triple(c.getLong(0), c.getString(1).orEmpty(), c.getString(2).orEmpty()))
                }
            }
        }
        val existingTitles = existingRows.map { it.second }.toSet()
        existingRows.forEach { (id, title, psRaw) ->
            val fresh = freshTemplates.firstOrNull { it.title == title } ?: return@forEach
            val decodedPs = StudioJsonCodec.decodePageSettings(psRaw)
            if (decodedPs.visualTheme == StudioVisualTheme.EMERALD_GOLD &&
                fresh.pageSettings.visualTheme != StudioVisualTheme.EMERALD_GOLD
            ) {
                db.update(
                    "studio_templates",
                    id,
                    LocalRecordFactory.values(
                        "description" to fresh.description,
                        "page_settings_json" to StudioJsonCodec.encodePageSettings(
                            decodedPs.copy(visualTheme = fresh.pageSettings.visualTheme)
                        ),
                        "updated_at" to now
                    )
                )
            }
        }
        freshTemplates.forEach { tpl ->
            if (tpl.title !in existingTitles) {
                db.insert(
                    "studio_templates",
                    LocalRecordFactory.values(
                        "title" to tpl.title,
                        "description" to tpl.description,
                        "category" to tpl.category.code,
                        "editor_kind" to tpl.editorKind.code,
                        "is_built_in" to 1,
                        "grade_hint" to tpl.gradeHint,
                        "subject_hint" to tpl.subjectHint,
                        "metadata_json" to StudioJsonCodec.encodeMetadata(tpl.metadata),
                        "page_settings_json" to StudioJsonCodec.encodePageSettings(tpl.pageSettings),
                        "payload_json" to tpl.payloadJson,
                        "attachment_ids_json" to "[]",
                        "created_at" to now,
                        "updated_at" to now
                    )
                )
            }
        }
    }

    fun getProjects(
        category: StudioContentCategory? = null,
        statusFilter: String? = null, // null | "draft" | "completed"
        favoritesOnly: Boolean = false,
        subjectFilter: String = "",
        gradeFilter: String = "",
        classIdFilter: Long? = null,
        searchQuery: String = "",
        sortBy: String = "updated_desc" // updated_desc | title_asc | created_desc
    ): List<StudioProjectRecord> {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (category != null) {
            clauses += "category = ?"
            args += category.code
        }
        if (!statusFilter.isNullOrBlank()) {
            clauses += "status = ?"
            args += statusFilter
        }
        if (favoritesOnly) {
            clauses += "is_favorite = 1"
        }
        if (subjectFilter.isNotBlank()) {
            clauses += "subject = ?"
            args += subjectFilter.trim()
        }
        if (gradeFilter.isNotBlank()) {
            clauses += "grade = ?"
            args += gradeFilter.trim()
        }
        if (classIdFilter != null) {
            clauses += "class_id = ?"
            args += classIdFilter.toString()
        }

        val orderBy = when (sortBy) {
            "title_asc" -> "title COLLATE NOCASE ASC, id DESC"
            "created_desc" -> "created_at DESC, id DESC"
            else -> "is_favorite DESC, updated_at DESC, id DESC"
        }
        val list = db.query(
            table = "studio_projects",
            selection = clauses.takeIf { it.isNotEmpty() }?.joinToString(" AND "),
            selectionArgs = args.takeIf { it.isNotEmpty() }?.toTypedArray(),
            orderBy = orderBy
        ).use { c ->
            buildList { while (c.moveToNext()) add(cursorToProject(c)) }
        }

        val q = searchQuery.trim()
        if (q.isBlank()) return list
        return list.filter { p ->
            p.title.contains(q, true) ||
                p.metadata.subject.contains(q, true) ||
                p.metadata.grade.contains(q, true) ||
                p.metadata.topic.contains(q, true) ||
                p.metadata.subtitle.contains(q, true) ||
                p.tags.any { it.contains(q, true) }
        }
    }

    fun getProjectById(id: Long): StudioProjectRecord? =
        db.query("studio_projects", selection = "id = ?", selectionArgs = arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) cursorToProject(c) else null
        }

    fun saveProject(project: StudioProjectRecord): Long {
        require(project.title.isNotBlank()) { "عنوان محتوا نمی‌تواند خالی باشد." }
        val now = System.currentTimeMillis()
        val effectiveMeta = if (project.metadata.title.isBlank()) {
            project.metadata.copy(title = project.title.trim())
        } else project.metadata
        val collectedAssets = (project.attachmentAssetIds + StudioJsonCodec.collectReferencedAssetIds(project.payload)).distinct()
        val values = LocalRecordFactory.values(
            "title" to project.title.trim(),
            "category" to project.category.code,
            "editor_kind" to project.editorKind.code,
            "status" to if (project.status == "completed") "completed" else "draft",
            "is_favorite" to if (project.isFavorite) 1 else 0,
            "subject" to effectiveMeta.subject.trim(),
            "grade" to effectiveMeta.grade.trim(),
            "class_id" to effectiveMeta.classId,
            "academic_year_id" to effectiveMeta.academicYearId,
            "lesson_plan_id" to effectiveMeta.linkedLessonPlanId,
            "tags_json" to StudioJsonCodec.encodeStringList(project.tags),
            "metadata_json" to StudioJsonCodec.encodeMetadata(effectiveMeta),
            "page_settings_json" to StudioJsonCodec.encodePageSettings(project.pageSettings),
            "payload_json" to StudioJsonCodec.encodePayload(project.payload),
            "attachment_ids_json" to StudioJsonCodec.encodeLongList(collectedAssets),
            "created_at" to if (project.id <= 0L) now else project.createdAt,
            "updated_at" to now
        )
        return if (project.id <= 0L) {
            db.insert("studio_projects", values)
        } else {
            db.update("studio_projects", project.id, values)
            project.id
        }
    }

    fun toggleFavorite(projectId: Long): Boolean {
        val current = getProjectById(projectId) ?: return false
        val next = !current.isFavorite
        db.update(
            "studio_projects",
            projectId,
            LocalRecordFactory.values("is_favorite" to if (next) 1 else 0)
        )
        return next
    }

    fun setStatus(projectId: Long, status: String) {
        val clean = if (status == "completed") "completed" else "draft"
        db.update(
            "studio_projects",
            projectId,
            LocalRecordFactory.values("status" to clean, "updated_at" to System.currentTimeMillis())
        )
    }

    fun renameAndMoveCategory(projectId: Long, newTitle: String, newCategory: StudioContentCategory) {
        require(newTitle.isNotBlank()) { "عنوان نمی‌تواند خالی باشد." }
        val existing = getProjectById(projectId) ?: return
        val updatedMeta = existing.metadata.copy(title = newTitle.trim())
        db.update(
            "studio_projects",
            projectId,
            LocalRecordFactory.values(
                "title" to newTitle.trim(),
                "category" to newCategory.code,
                "metadata_json" to StudioJsonCodec.encodeMetadata(updatedMeta),
                "updated_at" to System.currentTimeMillis()
            )
        )
    }

    fun duplicateProject(projectId: Long, customTitle: String? = null): Long? {
        val src = getProjectById(projectId) ?: return null
        val newTitle = customTitle?.trim()?.ifBlank { null } ?: "${src.title} (کپی)"
        val copy = src.copy(
            id = 0L,
            title = newTitle,
            metadata = src.metadata.copy(title = newTitle),
            status = "draft",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        return saveProject(copy)
    }

    fun deleteProject(projectId: Long): Boolean {
        val existing = getProjectById(projectId) ?: return false
        val deleted = db.delete("studio_projects", projectId) > 0
        if (deleted) {
            existing.attachmentAssetIds.forEach { assetId ->
                StudioAssetsManager.deleteAssetIfUnreferenced(appContext, assetId)
            }
        }
        return deleted
    }

    // --- قالب‌ها (Built-in & Custom Reusable Templates) ---
    fun getTemplates(category: StudioContentCategory? = null): List<StudioTemplateRecord> {
        ensureBuiltInTemplatesSeeded()
        val sel = if (category != null) "category = ?" else null
        val args = if (category != null) arrayOf(category.code) else null
        return db.query("studio_templates", selection = sel, selectionArgs = args, orderBy = "is_built_in ASC, updated_at DESC, id DESC").use { c ->
            buildList { while (c.moveToNext()) add(cursorToTemplate(c)) }
        }
    }

    fun getTemplateById(id: Long): StudioTemplateRecord? =
        db.query("studio_templates", selection = "id = ?", selectionArgs = arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) cursorToTemplate(c) else null
        }

    fun saveProjectAsTemplate(
        project: StudioProjectRecord,
        templateTitle: String,
        description: String = ""
    ): Long {
        require(templateTitle.isNotBlank()) { "عنوان قالب را وارد کنید." }
        val now = System.currentTimeMillis()
        val assetIds = (project.attachmentAssetIds + StudioJsonCodec.collectReferencedAssetIds(project.payload)).distinct()
        return db.insert(
            "studio_templates",
            LocalRecordFactory.values(
                "title" to templateTitle.trim(),
                "description" to description.trim(),
                "category" to project.category.code,
                "editor_kind" to project.editorKind.code,
                "is_built_in" to 0,
                "grade_hint" to project.metadata.grade.trim(),
                "subject_hint" to project.metadata.subject.trim(),
                "metadata_json" to StudioJsonCodec.encodeMetadata(project.metadata.copy(title = templateTitle.trim())),
                "page_settings_json" to StudioJsonCodec.encodePageSettings(project.pageSettings),
                "payload_json" to StudioJsonCodec.encodePayload(project.payload),
                "attachment_ids_json" to StudioJsonCodec.encodeLongList(assetIds),
                "created_at" to now,
                "updated_at" to now
            )
        )
    }

    fun createCustomTemplate(
        title: String,
        description: String,
        category: StudioContentCategory,
        gradeHint: String = "",
        subjectHint: String = ""
    ): Long {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotBlank()) { "عنوان قالب را وارد کنید." }
        val editorKind = category.defaultEditorKind
        val now = System.currentTimeMillis()
        val metadata = StudioDocumentMetadata(
            title = cleanTitle,
            subject = subjectHint.trim(),
            grade = gradeHint.trim()
        )
        val payload = StudioJsonCodec.defaultPayloadFor(editorKind)
        return db.insert(
            "studio_templates",
            LocalRecordFactory.values(
                "title" to cleanTitle,
                "description" to description.trim(),
                "category" to category.code,
                "editor_kind" to editorKind.code,
                "is_built_in" to 0,
                "grade_hint" to gradeHint.trim(),
                "subject_hint" to subjectHint.trim(),
                "metadata_json" to StudioJsonCodec.encodeMetadata(metadata),
                "page_settings_json" to StudioJsonCodec.encodePageSettings(StudioPageSettings()),
                "payload_json" to StudioJsonCodec.encodePayload(payload),
                "attachment_ids_json" to "[]",
                "created_at" to now,
                "updated_at" to now
            )
        )
    }

    fun updateTemplate(
        templateId: Long,
        newTitle: String,
        newDescription: String,
        newMetadata: StudioDocumentMetadata? = null,
        newPageSettings: StudioPageSettings? = null,
        newPayloadJson: String? = null,
        newGradeHint: String? = null,
        newSubjectHint: String? = null,
        newCategory: StudioContentCategory? = null
    ) {
        val current = getTemplateById(templateId) ?: return
        require(newTitle.isNotBlank()) { "عنوان قالب نمی‌تواند خالی باشد." }
        val effectiveCategory = if (newCategory != null && newCategory.defaultEditorKind == current.editorKind) {
            newCategory
        } else current.category
        db.update(
            "studio_templates",
            templateId,
            LocalRecordFactory.values(
                "title" to newTitle.trim(),
                "description" to newDescription.trim(),
                "category" to effectiveCategory.code,
                "grade_hint" to (newGradeHint?.trim() ?: current.gradeHint),
                "subject_hint" to (newSubjectHint?.trim() ?: current.subjectHint),
                "metadata_json" to StudioJsonCodec.encodeMetadata(newMetadata ?: current.metadata),
                "page_settings_json" to StudioJsonCodec.encodePageSettings(newPageSettings ?: current.pageSettings),
                "payload_json" to (newPayloadJson ?: current.payloadJson),
                "updated_at" to System.currentTimeMillis()
            )
        )
    }

    fun importTemplateFromJson(rawJson: String): Long {
        val tpl = StudioJsonCodec.decodeTemplatePackage(rawJson)
        val now = System.currentTimeMillis()
        return db.insert(
            "studio_templates",
            LocalRecordFactory.values(
                "title" to tpl.title,
                "description" to tpl.description,
                "category" to tpl.category.code,
                "editor_kind" to tpl.editorKind.code,
                "is_built_in" to 0,
                "grade_hint" to tpl.gradeHint,
                "subject_hint" to tpl.subjectHint,
                "metadata_json" to StudioJsonCodec.encodeMetadata(tpl.metadata),
                "page_settings_json" to StudioJsonCodec.encodePageSettings(tpl.pageSettings),
                "payload_json" to tpl.payloadJson,
                "attachment_ids_json" to "[]",
                "created_at" to now,
                "updated_at" to now
            )
        )
    }

    fun duplicateTemplate(templateId: Long): Long? {
        val src = getTemplateById(templateId) ?: return null
        val now = System.currentTimeMillis()
        return db.insert(
            "studio_templates",
            LocalRecordFactory.values(
                "title" to "${src.title} (کپی)",
                "description" to src.description,
                "category" to src.category.code,
                "editor_kind" to src.editorKind.code,
                "is_built_in" to 0,
                "grade_hint" to src.gradeHint,
                "subject_hint" to src.subjectHint,
                "metadata_json" to StudioJsonCodec.encodeMetadata(src.metadata),
                "page_settings_json" to StudioJsonCodec.encodePageSettings(src.pageSettings),
                "payload_json" to src.payloadJson,
                "attachment_ids_json" to StudioJsonCodec.encodeLongList(src.attachmentAssetIds),
                "created_at" to now,
                "updated_at" to now
            )
        )
    }

    fun deleteTemplate(templateId: Long): Boolean {
        val tpl = getTemplateById(templateId) ?: return false
        val deleted = db.delete("studio_templates", templateId) > 0
        if (deleted) {
            tpl.attachmentAssetIds.forEach { StudioAssetsManager.deleteAssetIfUnreferenced(appContext, it) }
        }
        return deleted
    }

    /**
     * ساخت پروژه مستقل جدید از روی یک قالب؛ تغییرات بعدی قالب هرگز پروژه‌های ساخته‌شده قبلی را تغییر نمی‌دهد.
     */
    fun createProjectFromTemplate(
        template: StudioTemplateRecord,
        customTitle: String? = null,
        activeClass: LocalClass? = null,
        teacherName: String = "",
        schoolName: String = "",
        todayShamsi: String = ""
    ): Long {
        val finalTitle = customTitle?.trim()?.ifBlank { null } ?: template.title
        val meta = template.metadata.copy(
            title = finalTitle,
            classId = activeClass?.id ?: template.metadata.classId,
            className = activeClass?.title ?: template.metadata.className,
            grade = template.metadata.grade.ifBlank { activeClass?.grade ?: template.gradeHint },
            subject = template.metadata.subject.ifBlank { template.subjectHint },
            teacherName = template.metadata.teacherName.ifBlank { teacherName },
            schoolName = template.metadata.schoolName.ifBlank { schoolName },
            dateShamsi = template.metadata.dateShamsi.ifBlank { todayShamsi }
        )
        val decodedPayload = StudioJsonCodec.decodePayload(template.payloadJson, template.editorKind)
        val now = System.currentTimeMillis()
        return saveProject(
            StudioProjectRecord(
                title = finalTitle,
                category = template.category,
                editorKind = template.editorKind,
                status = "draft",
                isFavorite = false,
                metadata = meta,
                pageSettings = template.pageSettings,
                payload = decodedPayload,
                attachmentAssetIds = template.attachmentAssetIds,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    // --- ادغام با ماژول‌های موجود (بدون تکرار داده‌ها) ---

    /**
     * تبدیل سؤالات انتخاب‌شده از بانک سؤال / بسته‌های سؤال به بلوک‌های کاربرگ با حفظ sourceQuestionId (بدون تکثیر در جدول questions).
     */
    fun mapQuestionsToStudioBlocks(questions: List<QuestionRecord>): List<StudioBlock> =
        questions.mapIndexed { idx, q ->
            val blockType = when (q.questionType) {
                "mcq" -> StudioBlockType.MULTIPLE_CHOICE
                "essay" -> StudioBlockType.LONG_ANSWER
                else -> StudioBlockType.SHORT_ANSWER
            }
            val parsedOptions = if (q.questionType == "mcq" && q.optionsText.isNotBlank()) {
                q.optionsText.lines().map { it.trim() }.filter { it.isNotBlank() }
            } else emptyList()
            StudioBlock(
                id = "q_${q.id}_${System.nanoTime()}_$idx",
                type = blockType,
                text = q.question,
                answerKey = q.answer,
                options = parsedOptions,
                writingLines = if (blockType == StudioBlockType.LONG_ANSWER) 4 else 2,
                sourceQuestionId = q.id,
                points = q.score.coerceAtLeast(0.5f),
                format = StudioBlockFormat(
                    fontSizeSp = 11.5f,
                    direction = if (q.subject.contains("ریاضی")) StudioTextDirection.AUTO else StudioTextDirection.RTL
                )
            )
        }

    /**
     * ارسال اختیاری و صریح سؤالات انتخاب‌شده از کاربرگ به آزمون‌ساز موجود (exams / exam_questions).
     * فقط با دستور مستقیم معلم اجرا می‌شود و برای کاربرگ‌هایی که از بانک آمده‌اند از sourceQuestionId استفاده می‌کند.
     */
    fun exportBlocksToNewExam(
        title: String,
        subject: String,
        classId: Long?,
        dateShamsi: String,
        durationMinutes: Int,
        instructions: String,
        selectedBlocks: List<StudioBlock>,
        grade: String = ""
    ): Long {
        val questionBlocks = selectedBlocks.filter {
            it.type in setOf(
                StudioBlockType.QUESTION,
                StudioBlockType.MULTIPLE_CHOICE,
                StudioBlockType.SHORT_ANSWER,
                StudioBlockType.LONG_ANSWER,
                StudioBlockType.FILL_IN_BLANK,
                StudioBlockType.TRUE_FALSE,
                StudioBlockType.MATH_EXPRESSION
            ) && it.text.isNotBlank()
        }
        require(questionBlocks.isNotEmpty()) { "حداقل یک سؤال یا تمرین معتبر برای ارسال به آزمون انتخاب کنید." }

        val preparedQuestions = questionBlocks.map { block ->
            if (block.sourceQuestionId != null) {
                val existing = eduRepo.getQuestions().firstOrNull { it.id == block.sourceQuestionId }
                if (existing != null) return@map existing.copy(score = block.points.coerceAtLeast(0.5f))
            }
            val qType = when (block.type) {
                StudioBlockType.MULTIPLE_CHOICE -> "mcq"
                StudioBlockType.LONG_ANSWER -> "essay"
                else -> "short"
            }
            val optText = block.options.joinToString("\n")
            val qId = eduRepo.saveQuestion(
                id = null,
                subject = subject.ifBlank { "عمومی" },
                grade = grade,
                question = block.text,
                questionType = qType,
                optionsText = optText,
                answer = block.answerKey,
                score = block.points.coerceAtLeast(0.5f),
                difficulty = "medium",
                topic = "استودیو"
            )
            QuestionRecord(
                id = qId,
                subject = subject.ifBlank { "عمومی" },
                grade = grade,
                question = block.text,
                questionType = qType,
                optionsText = optText,
                answer = block.answerKey,
                score = block.points.coerceAtLeast(0.5f)
            )
        }
        return eduRepo.saveExamWithQuestions(
            id = null,
            classId = classId,
            title = title.ifBlank { "آزمون برگرفته از استودیو" },
            subject = subject,
            dateShamsi = dateShamsi,
            durationMinutes = durationMinutes,
            instructions = instructions,
            selectedQuestions = preparedQuestions
        )
    }

    /**
     * گشودن یا ویرایش کاربرگ قدیمی (جدول worksheets) در استودیو بدون حذف یا خراب‌کردن رکورد اصلی.
     */
    fun createStudioDraftFromLegacyWorksheet(legacy: WorksheetRecord, activeClass: LocalClass? = null): Long {
        val paragraphs = legacy.body.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapIndexed { idx, line ->
                StudioBlock(
                    id = "legacy_${legacy.id}_$idx",
                    type = if (idx == 0 && line.length < 48) StudioBlockType.HEADING else StudioBlockType.PARAGRAPH,
                    text = line
                )
            }
            .ifEmpty {
                listOf(StudioBlock(id = "legacy_${legacy.id}_0", type = StudioBlockType.PARAGRAPH, text = legacy.body))
            }
        return saveProject(
            StudioProjectRecord(
                title = legacy.title,
                category = StudioContentCategory.WORKSHEET,
                editorKind = StudioEditorKind.WORKSHEET,
                status = "draft",
                metadata = StudioDocumentMetadata(
                    title = legacy.title,
                    subject = legacy.subject,
                    grade = legacy.grade.ifBlank { activeClass?.grade.orEmpty() },
                    classId = activeClass?.id,
                    className = activeClass?.title.orEmpty()
                ),
                payload = StudioPayload.WorksheetPayload(blocks = paragraphs)
            )
        )
    }

    private fun cursorToProject(c: Cursor): StudioProjectRecord {
        val category = StudioContentCategory.fromCode(c.getString(c.getColumnIndexOrThrow("category")))
        val editorKind = StudioEditorKind.fromCode(c.getString(c.getColumnIndexOrThrow("editor_kind")))
        val payloadJson = c.getString(c.getColumnIndexOrThrow("payload_json"))
        return StudioProjectRecord(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            title = c.getString(c.getColumnIndexOrThrow("title")).orEmpty(),
            category = category,
            editorKind = editorKind,
            status = c.getString(c.getColumnIndexOrThrow("status")).orEmpty().ifBlank { "draft" },
            isFavorite = c.getInt(c.getColumnIndexOrThrow("is_favorite")) == 1,
            tags = StudioJsonCodec.decodeStringList(c.getString(c.getColumnIndexOrThrow("tags_json"))),
            metadata = StudioJsonCodec.decodeMetadata(c.getString(c.getColumnIndexOrThrow("metadata_json"))),
            pageSettings = StudioJsonCodec.decodePageSettings(c.getString(c.getColumnIndexOrThrow("page_settings_json"))),
            payload = StudioJsonCodec.decodePayload(payloadJson, editorKind),
            attachmentAssetIds = StudioJsonCodec.decodeLongList(c.getString(c.getColumnIndexOrThrow("attachment_ids_json"))),
            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
            updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
        )
    }

    private fun cursorToTemplate(c: Cursor): StudioTemplateRecord {
        val category = StudioContentCategory.fromCode(c.getString(c.getColumnIndexOrThrow("category")))
        val editorKind = StudioEditorKind.fromCode(c.getString(c.getColumnIndexOrThrow("editor_kind")))
        return StudioTemplateRecord(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            title = c.getString(c.getColumnIndexOrThrow("title")).orEmpty(),
            description = c.getString(c.getColumnIndexOrThrow("description")).orEmpty(),
            category = category,
            editorKind = editorKind,
            isBuiltIn = c.getInt(c.getColumnIndexOrThrow("is_built_in")) == 1,
            gradeHint = c.getString(c.getColumnIndexOrThrow("grade_hint")).orEmpty(),
            subjectHint = c.getString(c.getColumnIndexOrThrow("subject_hint")).orEmpty(),
            metadata = StudioJsonCodec.decodeMetadata(c.getString(c.getColumnIndexOrThrow("metadata_json"))),
            pageSettings = StudioJsonCodec.decodePageSettings(c.getString(c.getColumnIndexOrThrow("page_settings_json"))),
            payloadJson = c.getString(c.getColumnIndexOrThrow("payload_json")).orEmpty(),
            attachmentAssetIds = StudioJsonCodec.decodeLongList(c.getString(c.getColumnIndexOrThrow("attachment_ids_json"))),
            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
            updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
        )
    }

    private fun builtInTemplates(): List<StudioTemplateRecord> = listOf(
        StudioTemplateRecord(
            title = "کاربرگ استاندارد درس",
            description = "ساختار آماده شامل نام دانش‌آموز، هدف درس، سؤال تشریحی، چهارگزینه‌ای و فضای پاسخ",
            category = StudioContentCategory.WORKSHEET,
            editorKind = StudioEditorKind.WORKSHEET,
            isBuiltIn = true,
            gradeHint = "چهارم",
            subjectHint = "علوم تجربی",
            metadata = StudioDocumentMetadata(
                title = "کاربرگ تمرین درس",
                subject = "علوم تجربی",
                instructions = "دانش‌آموز عزیز، پیش از پاسخگویی متن هر سؤال را با دقت بخوانید.",
                includeStudentNameField = true,
                includeStudentNumberField = true
            ),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.WorksheetPayload(
                    blocks = listOf(
                        StudioBlock("t1_1", StudioBlockType.INSTRUCTION_BOX, "راهنما: پاسخ هر سؤال را در کادر مربوط به همان بخش بنویسید."),
                        StudioBlock("t1_2", StudioBlockType.QUESTION, "۱. مفهوم اصلی این درس را به زبان خودتان توضیح دهید.", writingLines = 3, answerKey = "توضیح کامل مفهوم درس به همراه مثال"),
                        StudioBlock("t1_3", StudioBlockType.MULTIPLE_CHOICE, "۲. کدام گزینه صحیح است؟", options = listOf("گزینه اول", "گزینه دوم", "گزینه سوم", "گزینه چهارم"), answerKey = "گزینه اول"),
                        StudioBlock("t1_4", StudioBlockType.TRUE_FALSE, "۳. گزاره زیر درست است یا نادرست؟", options = listOf("درست", "نادرست"), answerKey = "درست")
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "تمرین جمع دو‌رقمی ریاضی",
            description = "کاربرگ آماده شامل ۶ تمرین جمع دو‌رقمی با جای خالی پاسخ و کلید معلم",
            category = StudioContentCategory.MATH,
            editorKind = StudioEditorKind.MATH,
            isBuiltIn = true,
            gradeHint = "سوم",
            subjectHint = "ریاضی",
            metadata = StudioDocumentMetadata(
                title = "تمرین ریاضی — محاسبه و درک عدد",
                subject = "ریاضی",
                instructions = "مراحل حل هر تمرین را با دقت در جای خالی بنویسید.",
                includeStudentNameField = true
            ),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.MATH_GRAPH),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.WorksheetPayload(
                    blocks = StudioGeneratorsAndValidation.generateMathBlocks(
                        MathGeneratorConfig(
                            exerciseType = MathExerciseType.ADDITION,
                            count = 6,
                            minValue = 12,
                            maxValue = 89,
                            seed = 2024L
                        )
                    ),
                    mathConfig = MathGeneratorConfig(MathExerciseType.ADDITION, 6, 12, 89)
                )
            )
        ),
        StudioTemplateRecord(
            title = "خواندن و درک مطلب",
            description = "شامل متن داستان کوتاه، جدول واژگان جدید، پیام اصلی و پرسش‌های درک مطلب",
            category = StudioContentCategory.READING,
            editorKind = StudioEditorKind.READING,
            isBuiltIn = true,
            gradeHint = "دوم",
            subjectHint = "فارسی",
            metadata = StudioDocumentMetadata(title = "تمرین خواندن و درک مطلب", subject = "فارسی"),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.WARM_LITERARY),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.ReadingPayload(
                    ReadingMaterialData(
                        passageTitle = "صبحِ کلاسِ مهربانی",
                        passageText = "صبح که زنگ مدرسه به صدا درآمد، بچه‌ها با لبخند وارد کلاس شدند. معلم روی تخته نوشت: «همکاری، کارهای بزرگ را آسان می‌کند.» همه با هم کلاس را مرتب کردند و از کمک به یکدیگر خوشحال بودند.",
                        passageType = "داستان کوتاه",
                        readingLevel = "سطح پایه",
                        vocabItems = listOf(
                            VocabItem("همکاری", "کمک کردن به یکدیگر برای انجام بهتر کار", "با همکاری هم کلاس تمیز شد.")
                        ),
                        sentenceOrderItems = listOf(
                            "زنگ مدرسه به صدا درآمد.",
                            "معلم جمله زیبایی روی تخته نوشت.",
                            "دانش‌آموزان با همکاری کلاس را مرتب کردند."
                        ),
                        mainIdeaPrompt = "پیام اصلی این داستان در یک جمله چیست؟",
                        mainIdeaAnswer = "همکاری و همدلی کارهای دشوار را آسان و دلپذیر می‌کند.",
                        comprehensionQuestions = listOf(
                            StudioBlock("rq_1", StudioBlockType.SHORT_ANSWER, "معلم چه جمله‌ای روی تخته نوشت؟", answerKey = "همکاری، کارهای بزرگ را آسان می‌کند.", writingLines = 2)
                        ),
                        fluencyTargetWpm = 55
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "املا و واژه‌آموزی",
            description = "شامل کلمات کلیدی، کامل‌کردن حروف جاافتاده و تشخیص املای درست واژه",
            category = StudioContentCategory.DICTATION,
            editorKind = StudioEditorKind.DICTATION,
            isBuiltIn = true,
            gradeHint = "سوم",
            subjectHint = "نگارش و املا",
            metadata = StudioDocumentMetadata(title = "کاربرگ املا و واژه‌سازی", subject = "نگارش و املا"),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.WARM_LITERARY),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.DictationPayload(
                    DictationMaterialData(
                        mode = "missing_letter",
                        lessonTitle = "درس اول فارسی",
                        difficulty = "متوسط",
                        wordList = listOf("سپاسگزار", "خورشید", "مهربانی", "دانش‌آموز"),
                        missingLetterItems = listOf(
                            DictationMissingItem("سپاسـ...ـزار", "سپاسگزار", "گ"),
                            DictationMissingItem("خور...ید", "خورشید", "ش")
                        ),
                        correctWordItems = listOf(
                            DictationChoiceItem("املای درست را انتخاب کنید:", listOf("صداقت", "سداقت"), "صداقت")
                        )
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "فلش‌کارت جدول ضرب",
            description = "کارت‌های دوطرفه برش‌خور با خطوط راهنما و تراز دقیق پشت‌ورو",
            category = StudioContentCategory.FLASHCARD,
            editorKind = StudioEditorKind.FLASHCARD,
            isBuiltIn = true,
            gradeHint = "چهارم",
            subjectHint = "ریاضی",
            metadata = StudioDocumentMetadata(title = "فلش‌کارت مرور جدول ضرب", subject = "ریاضی"),
            pageSettings = StudioPageSettings(flashcardGrid = "2x4", visualTheme = StudioVisualTheme.PASTEL_SKY, flashcardShowHeader = false),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.FlashcardPayload(
                    FlashcardSetData(
                        collectionTopic = "ضرب‌های پایه",
                        cards = listOf(
                            FlashcardItem("fc1", "۶ × ۷ = ؟", "۴۲", hint = "شش هفت‌تا", example = "۶ بسته ۷ تایی", category = "جدول ضرب"),
                            FlashcardItem("fc2", "۸ × ۹ = ؟", "۷۲", hint = "هشت نه‌تا", example = "۸ ردیف ۹ تایی", category = "جدول ضرب"),
                            FlashcardItem("fc3", "۷ × ۸ = ؟", "۵۶", hint = "هفت هشت‌تا", category = "جدول ضرب"),
                            FlashcardItem("fc4", "۹ × ۶ = ؟", "۵۴", hint = "نه شش‌تا", category = "جدول ضرب")
                        )
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "پوستر قوانین طلایی کلاس",
            description = "پوستر شاد A4 با تیتر، نشان و فهرست قوانین مثبت کلاس برای نصب روی دیوار",
            category = StudioContentCategory.POSTER,
            editorKind = StudioEditorKind.POSTER,
            isBuiltIn = true,
            gradeHint = "همه پایه‌ها",
            subjectHint = "مدیریت کلاس",
            metadata = StudioDocumentMetadata(title = "پوستر قوانین طلایی کلاس ما", includeStudentNameField = false),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.PLAYFUL_KIDS),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.PosterPayload(
                    PosterDesignData(
                        backgroundColorHex = "#FFFDF7",
                        frameStyle = "playful_stars",
                        elements = listOf(
                            PosterElement("pe1", PosterElementKind.TITLE, 0.08f, 0.06f, 0.84f, 0.12f, "قوانین طلایی کلاس ما", 22f, true, StudioTextAlign.CENTER, "#D84315", "#FFF8E1", "#FFB300", "banner", zIndex = 1),
                            PosterElement("pe2", PosterElementKind.ICON, 0.42f, 0.19f, 0.16f, 0.09f, "", 20f, true, StudioTextAlign.CENTER, "#FFF3E0", "#FFB300", "#D84315", iconName = "star", zIndex = 2),
                            PosterElement("pe3", PosterElementKind.NUMBERED_LIST, 0.08f, 0.30f, 0.84f, 0.50f, "منشور رفتار کلاسی", 14f, false, StudioTextAlign.RIGHT, "#FFFFFF", "#3E2723", "#FFB300", listItems = listOf("با احترام و لبخند به صحبت دوستان گوش می‌دهیم.", "پیش از صحبت کردن دست خود را بالا می‌بریم.", "کلاس و وسایل مدرسه را تمیز و مرتب نگه می‌داریم.", "در کارهای گروهی به یکدیگر کمک می‌کنیم."), zIndex = 3),
                            PosterElement("pe4", PosterElementKind.LABEL, 0.16f, 0.84f, 0.68f, 0.08f, "کلاس بانشاط • یادگیری با اشتیاق", 13f, true, StudioTextAlign.CENTER, "#FFF3E0", "#D84315", "#FFB300", zIndex = 4)
                        )
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "فعالیت و بازی گروهی کلاس",
            description = "ساختار کامل شامل هدف، وسایل، زمان، مراحل اجرا و معیار ارزشیابی",
            category = StudioContentCategory.CLASSROOM_ACTIVITY,
            editorKind = StudioEditorKind.ACTIVITY,
            isBuiltIn = true,
            gradeHint = "چهارم",
            subjectHint = "علوم تجربی",
            metadata = StudioDocumentMetadata(title = "کارگاه گروهی کشف علمی", subject = "علوم تجربی"),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.OCEAN_SCIENCE),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.ActivityPayload(
                    ClassroomActivityData(
                        format = ClassroomActivityFormat.GROUP_WORK,
                        participationMode = "گروهی (۴ نفره)",
                        durationMinutes = 25,
                        objective = "آشنایی عملی دانش‌آموزان با طبقه‌بندی مواد در طبیعت",
                        materialsNeeded = "کارت تصویری، مداد رنگی، برگه گزارش گروه",
                        instructions = "هر گروه کارت‌های خود را بررسی کرده و در دو دسته قرار دهد.",
                        steps = listOf(
                            "تقسیم دانش‌آموزان به گروه‌های ۳ یا ۴ نفره",
                            "توزیع کارت‌های نمونه و بررسی ویژگی‌ها",
                            "ثبت نتیجه در جدول گزارش گروه",
                            "ارائه کوتاه هر گروه در کلاس"
                        ),
                        evaluationCriteria = listOf(
                            "همکاری مؤثر اعضای گروه",
                            "دقت در طبقه‌بندی نمونه‌ها",
                            "ارائه شفاف نتیجه"
                        )
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "جدول پیگیری مطالعه و تمرین هفتگی",
            description = "جدول استاندارد ۶ ردیف و ۵ ستون (شنبه تا چهارشنبه) با چیدمان راست‌به‌چپ",
            category = StudioContentCategory.TABLE_CHART,
            editorKind = StudioEditorKind.TABLE,
            isBuiltIn = true,
            gradeHint = "همه پایه‌ها",
            subjectHint = "فارسی",
            metadata = StudioDocumentMetadata(title = "جدول پیگیری مطالعه هفتگی", subject = "فارسی"),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.EMERALD_GOLD),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.TablePayload(
                    EducationalTableData(
                        tableType = EducationalTableType.READING_TRACKING,
                        caption = "ثبت میزان مطالعه روزانه دانش‌آموز (دقیقه / امضای ولی)",
                        rows = 6,
                        cols = 5,
                        columnWeights = listOf(1.2f, 1f, 1.3f, 0.9f, 1.1f),
                        rowHeightsPt = listOf(30f, 28f, 28f, 28f, 28f, 28f),
                        cells = listOf(
                            TableCellData(0, 0, text = "روز هفته", isHeader = true, bgColorHex = "#DCEDE6", bold = true),
                            TableCellData(0, 1, text = "نام کتاب / درس", isHeader = true, bgColorHex = "#DCEDE6", bold = true),
                            TableCellData(0, 2, text = "صفحات مطالعه‌شده", isHeader = true, bgColorHex = "#DCEDE6", bold = true),
                            TableCellData(0, 3, text = "مدت (دقیقه)", isHeader = true, bgColorHex = "#DCEDE6", bold = true),
                            TableCellData(0, 4, text = "تأیید ولی", isHeader = true, bgColorHex = "#DCEDE6", bold = true),
                            TableCellData(1, 0, text = "شنبه", bold = true),
                            TableCellData(2, 0, text = "یکشنبه", bold = true),
                            TableCellData(3, 0, text = "دوشنبه", bold = true),
                            TableCellData(4, 0, text = "سه‌شنبه", bold = true),
                            TableCellData(5, 0, text = "چهارشنبه", bold = true)
                        )
                    )
                )
            )
        ),
        // ۸ قالب جدید برای پوشش کامل تمامی ۱۶ دسته‌بندی استودیو
        StudioTemplateRecord(
            title = "برگه تمرین کلاسی بانشاط",
            description = "تمرین سریع و جذاب مناسب پایه‌های ابتدایی با جای خالی و وصل‌کردنی",
            category = StudioContentCategory.PRACTICE_SHEET,
            editorKind = StudioEditorKind.WORKSHEET,
            isBuiltIn = true,
            gradeHint = "دوم",
            subjectHint = "فارسی و علوم",
            metadata = StudioDocumentMetadata(
                title = "برگه تمرین کلاسی امروز",
                instructions = "آفرین قهرمان! با حوصله به تمرین‌های زیر پاسخ بده.",
                includeStudentNameField = true
            ),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.PLAYFUL_KIDS),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.WorksheetPayload(
                    blocks = listOf(
                        StudioBlock("ps_1", StudioBlockType.INSTRUCTION_BOX, "هر بخش را با دقت بخوان و پاسخ درست را انتخاب یا یادداشت کن."),
                        StudioBlock("ps_2", StudioBlockType.FILL_IN_BLANK, "خورشید از سمت .......... طلوع می‌کند و در سمت .......... غروب می‌کند.", answerKey = "مشرق / مغرب", points = 1f),
                        StudioBlock(
                            "ps_3",
                            StudioBlockType.MATCHING,
                            "هر مورد سمت راست را به گزینه مرتبط وصل کن:",
                            matchingPairs = listOf("بهار" to "شکوفه‌زدن درختان", "تابستان" to "هوای گرم", "پاییز" to "ریزش برگ‌ها"),
                            points = 2f
                        ),
                        StudioBlock("ps_4", StudioBlockType.SHORT_ANSWER, "یک مثال از همکاری در خانه بنویس:", writingLines = 2, points = 1f)
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "کارگاه انشا و جمله‌سازی",
            description = "برگه خط‌دار ویژه تمرین نگارش، جمله‌سازی خلاق و انشانویسی هدفمند",
            category = StudioContentCategory.WRITING,
            editorKind = StudioEditorKind.WORKSHEET,
            isBuiltIn = true,
            gradeHint = "چهارم",
            subjectHint = "نگارش",
            metadata = StudioDocumentMetadata(
                title = "برگه انشا و جمله‌سازی خلاق",
                subject = "نگارش",
                includeStudentNameField = true
            ),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.WARM_LITERARY),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.WorksheetPayload(
                    blocks = listOf(
                        StudioBlock("wr_1", StudioBlockType.HEADING, "موضوع انشا: یک روز بهاری در طبیعت"),
                        StudioBlock("wr_2", StudioBlockType.INSTRUCTION_BOX, "واژه‌های پیشنهادی: شکوفه، نسیم، لبخند، آواز پرندگان، آسمان آبی"),
                        StudioBlock("wr_3", StudioBlockType.WRITING_AREA, "متن انشای خود را روی خط‌های زیر با خط زیبا بنویس:", writingLines = 8, points = 5f)
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "خلاصه درس و نقشه یادگیری",
            description = "برگه منظم ارائه نکات کلیدی، تعاریف و جمع‌بندی تدریس روی کلاس یا چاپ",
            category = StudioContentCategory.LESSON_PRESENTATION,
            editorKind = StudioEditorKind.WORKSHEET,
            isBuiltIn = true,
            gradeHint = "پنجم",
            subjectHint = "علوم تجربی",
            metadata = StudioDocumentMetadata(
                title = "درسنامه و خلاصه نکات کلیدی",
                subject = "علوم تجربی",
                includeStudentNameField = false
            ),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.OCEAN_SCIENCE),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.WorksheetPayload(
                    blocks = listOf(
                        StudioBlock("lp_1", StudioBlockType.HEADING, "اهداف یادگیری این جلسه"),
                        StudioBlock("lp_2", StudioBlockType.INSTRUCTION_BOX, "پس از پایان این درس دانش‌آموز می‌تواند مفهوم اصلی را توضیح دهد و دو مثال کاربردی بیاورد."),
                        StudioBlock("lp_3", StudioBlockType.HEADING, "نکات کلیدی و تعاریف مهم"),
                        StudioBlock("lp_4", StudioBlockType.PARAGRAPH, "• نکته اول: تعریف ساده و دقیق مفهوم اصلی درس را اینجا بنویسید.\n• نکته دوم: ارتباط این مفهوم با زندگی روزمره دانش‌آموزان.\n• نکته سوم: جمع‌بندی و اشتباهات رایج که باید مراقب آن بود."),
                        StudioBlock("lp_5", StudioBlockType.QUESTION, "سؤال جمع‌بندی پایان جلسه برای گفت‌وگوی کلاسی:", writingLines = 2, points = 0f)
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "مسابقه و بازی کارت‌های دانایی",
            description = "سناریوی بازی آموزشی پرهیجان با کارت‌های سؤال، زمان‌بندی و امتیازدهی",
            category = StudioContentCategory.CLASSROOM_GAME,
            editorKind = StudioEditorKind.ACTIVITY,
            isBuiltIn = true,
            gradeHint = "همه پایه‌ها",
            subjectHint = "عمومی",
            metadata = StudioDocumentMetadata(title = "بازی کلاسی کارت‌های دانایی", includeStudentNameField = false),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.PLAYFUL_KIDS),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.ActivityPayload(
                    ClassroomActivityData(
                        format = ClassroomActivityFormat.COMPETITION,
                        participationMode = "رقابت دو تیمه یا گروه‌های ۳ نفره",
                        durationMinutes = 20,
                        objective = "مرور شاد و عمیق مطالب درسی از طریق پرسش و پاسخ سرعتی",
                        materialsNeeded = "کارت‌های پرسش بریده‌شده، ساعت‌شمار، جدول امتیاز روی تخته",
                        instructions = "نماینده هر تیم یک کارت برمی‌دارد و پس از ۳۰ ثانیه مشورت پاسخ را اعلام می‌کند.",
                        steps = listOf(
                            "توضیح قوانین بازی و تشکیل تیم‌های هم‌سطح",
                            "اجرای نوبتی ۳ دور پرسش و پاسخ",
                            "اعلام امتیاز تشویقی و مرور پاسخ‌های درست",
                            "تقدیر از همکاری و اخلاق خوب تیم‌ها"
                        ),
                        evaluationCriteria = listOf("رعایت نوبت و احترام", "دقت در پاسخ‌دهی", "همکاری تیمی"),
                        gameItems = listOf("کارت ۱: یک مثال از درس امروز بزن.", "کارت ۲: واژه کلیدی را با یک جمله توضیح بده.", "کارت ۳: سؤال چالشی معلم (+۲ امتیاز)"),
                        teacherNotes = "در صورت تساوی امتیاز، یک کارت طلایی مشترک طرح کنید."
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "چک‌لیست مشاهده و ارزیابی مهارت",
            description = "جدول استاندارد ارزیابی توصیفی (نیاز به تلاش تا خیلی خوب) برای کلاس",
            category = StudioContentCategory.CHECKLIST,
            editorKind = StudioEditorKind.TABLE,
            isBuiltIn = true,
            gradeHint = "همه پایه‌ها",
            subjectHint = "ارزشیابی توصیفی",
            metadata = StudioDocumentMetadata(title = "چک‌لیست ارزیابی توصیفی مهارت‌ها", includeStudentNameField = true),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.PASTEL_SKY),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.TablePayload(
                    EducationalTableData(
                        tableType = EducationalTableType.EVALUATION_CHART,
                        caption = "ثبت وضعیت پیشرفت دانش‌آموز در فعالیت‌های یادگیری",
                        rows = 5,
                        cols = 5,
                        columnWeights = listOf(2.2f, 0.9f, 0.9f, 0.9f, 1.1f),
                        rowHeightsPt = listOf(30f, 28f, 28f, 28f, 28f),
                        cells = listOf(
                            TableCellData(0, 0, text = "شاخص و مهارت", isHeader = true, bgColorHex = "#E8EAF6", bold = true),
                            TableCellData(0, 1, text = "خیلی خوب", isHeader = true, bgColorHex = "#E8EAF6", bold = true),
                            TableCellData(0, 2, text = "خوب", isHeader = true, bgColorHex = "#E8EAF6", bold = true),
                            TableCellData(0, 3, text = "قابل قبول", isHeader = true, bgColorHex = "#E8EAF6", bold = true),
                            TableCellData(0, 4, text = "توضیحات معلم", isHeader = true, bgColorHex = "#E8EAF6", bold = true),
                            TableCellData(1, 0, text = "مشارکت فعال در گفت‌وگو و کار گروهی", bold = true),
                            TableCellData(2, 0, text = "نظم و تحویل به‌موقع تکالیف", bold = true),
                            TableCellData(3, 0, text = "درک صحیح مفاهیم اصلی درس", bold = true),
                            TableCellData(4, 0, text = "خلاقیت و تلاش در حل مسائل", bold = true)
                        )
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "بسته تمرین تقویتی و جبرانی",
            description = "تمرین گام‌به‌گام برای تثبیت یادگیری و حمایت از دانش‌آموزان نیازمند تمرین بیشتر",
            category = StudioContentCategory.STUDENT_PRACTICE,
            editorKind = StudioEditorKind.WORKSHEET,
            isBuiltIn = true,
            gradeHint = "سوم",
            subjectHint = "تقویتی",
            metadata = StudioDocumentMetadata(
                title = "بسته تمرین تقویتی گام‌به‌گام",
                instructions = "ابتدا مثال حل‌شده را ببین، سپس تمرین‌ها را یکی‌یکی حل کن.",
                includeStudentNameField = true
            ),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.PLAYFUL_KIDS),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.WorksheetPayload(
                    blocks = listOf(
                        StudioBlock("sp_1", StudioBlockType.INSTRUCTION_BOX, "گام اول (یادآوری ساده): پیش از شروع هر تمرین، زیر کلمات کلیدی سؤال خط بکش."),
                        StudioBlock("sp_2", StudioBlockType.SHORT_ANSWER, "تمرین ۱ (آسان): مهم‌ترین نکته درس قبلی را در یک خط بنویس.", writingLines = 2, points = 1f),
                        StudioBlock("sp_3", StudioBlockType.SHORT_ANSWER, "تمرین ۲ (میانی): یک مثال ساده از زندگی روزمره برای این درس بزن.", writingLines = 3, points = 1.5f),
                        StudioBlock("sp_4", StudioBlockType.QUESTION, "تمرین ۳ (تثبیت): خودت یک سؤال از این درس بساز و پاسخ آن را بنویس.", writingLines = 3, points = 2f)
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "برگه برنامه‌ریزی و برچسب چاپی",
            description = "قالب چاپی تمیز A4 مخصوص تابلوی اعلانات، برچسب پوشه و یادآوری هفتگی",
            category = StudioContentCategory.PRINTABLE_TEMPLATE,
            editorKind = StudioEditorKind.POSTER,
            isBuiltIn = true,
            gradeHint = "همه پایه‌ها",
            subjectHint = "عمومی",
            metadata = StudioDocumentMetadata(title = "برگه یادداشت و برنامه‌ریزی چاپی", includeStudentNameField = false),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.PASTEL_SKY),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.PosterPayload(
                    PosterDesignData(
                        backgroundColorHex = "#FAFBFF",
                        frameStyle = "pastel_grid",
                        elements = listOf(
                            PosterElement("pt_1", PosterElementKind.TITLE, 0.08f, 0.06f, 0.84f, 0.11f, "برنامه و اهداف این هفته من", 21f, true, StudioTextAlign.CENTER, "#283593", "#FFFFFF", "#26A69A", zIndex = 1),
                            PosterElement("pt_2", PosterElementKind.NUMBERED_LIST, 0.08f, 0.22f, 0.84f, 0.34f, "سه هدف مهم هفته", 14f, false, StudioTextAlign.RIGHT, "#FFFFFF", "#1A237E", "#9FA8DA", listItems = listOf("................................................", "................................................", "................................................"), zIndex = 2),
                            PosterElement("pt_3", PosterElementKind.SHAPE, 0.08f, 0.62f, 0.84f, 0.22f, "یادداشت و پیام تشویقی معلم", 13f, true, StudioTextAlign.CENTER, "#E0F2F1", "#004D40", "#26A69A", zIndex = 3),
                            PosterElement("pt_4", PosterElementKind.ICON, 0.43f, 0.86f, 0.14f, 0.08f, "", 18f, true, StudioTextAlign.CENTER, "#E8EAF6", "#283593", "#26A69A", iconName = "trophy", zIndex = 4)
                        )
                    )
                )
            )
        ),
        StudioTemplateRecord(
            title = "کاربرگ آزاد و اقتصادی تکثیر",
            description = "قالب کم‌جوهر و مینیمال مخصوص چاپ پرتیراژ و طراحی آزاد توسط معلم",
            category = StudioContentCategory.CUSTOM_MATERIAL,
            editorKind = StudioEditorKind.WORKSHEET,
            isBuiltIn = true,
            gradeHint = "همه پایه‌ها",
            subjectHint = "آزاد",
            metadata = StudioDocumentMetadata(
                title = "کاربرگ آزاد کلاسی",
                includeStudentNameField = true,
                includeStudentNumberField = true
            ),
            pageSettings = StudioPageSettings(visualTheme = StudioVisualTheme.MINIMAL_PRINT, grayscale = true),
            payloadJson = StudioJsonCodec.encodePayload(
                StudioPayload.WorksheetPayload(
                    blocks = listOf(
                        StudioBlock("cm_1", StudioBlockType.HEADING, "بخش اول: توضیحات یا متن"),
                        StudioBlock("cm_2", StudioBlockType.PARAGRAPH, "این بخش را مطابق نیاز کلاس خود ویرایش کنید یا بلوک‌های جدید بیفزایید."),
                        StudioBlock("cm_3", StudioBlockType.WRITING_AREA, "فضای پاسخ یا یادداشت دانش‌آموز:", writingLines = 4, points = 0f)
                    )
                )
            )
        )
    )
}
