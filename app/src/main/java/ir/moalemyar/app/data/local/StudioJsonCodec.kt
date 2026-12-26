package ir.moalemyar.app.data.local

import org.json.JSONArray
import org.json.JSONObject

/**
 * کدگذار و رمزگشای قطعی JSON برای تمام ساختارهای استودیو با org.json داخلی اندروید.
 */
object StudioJsonCodec {

    fun encodeMetadata(meta: StudioDocumentMetadata): String = JSONObject().apply {
        put("title", meta.title)
        put("subtitle", meta.subtitle)
        put("subject", meta.subject)
        put("grade", meta.grade)
        if (meta.classId != null) put("classId", meta.classId) else put("classId", JSONObject.NULL)
        put("className", meta.className)
        if (meta.academicYearId != null) put("academicYearId", meta.academicYearId) else put("academicYearId", JSONObject.NULL)
        put("academicYearTitle", meta.academicYearTitle)
        if (meta.linkedLessonPlanId != null) put("linkedLessonPlanId", meta.linkedLessonPlanId) else put("linkedLessonPlanId", JSONObject.NULL)
        put("linkedLessonPlanTitle", meta.linkedLessonPlanTitle)
        put("topic", meta.topic)
        put("objective", meta.objective)
        put("teacherName", meta.teacherName)
        put("schoolName", meta.schoolName)
        put("dateShamsi", meta.dateShamsi)
        put("includeStudentNameField", meta.includeStudentNameField)
        put("includeStudentNumberField", meta.includeStudentNumberField)
        put("instructions", meta.instructions)
        put("footerNote", meta.footerNote)
    }.toString()

    fun decodeMetadata(raw: String?): StudioDocumentMetadata {
        if (raw.isNullOrBlank()) return StudioDocumentMetadata()
        return runCatching {
            val o = JSONObject(raw)
            StudioDocumentMetadata(
                title = o.optString("title", ""),
                subtitle = o.optString("subtitle", ""),
                subject = o.optString("subject", ""),
                grade = o.optString("grade", ""),
                classId = if (o.isNull("classId")) null else o.optLong("classId").takeIf { it > 0L },
                className = o.optString("className", ""),
                academicYearId = if (o.isNull("academicYearId")) null else o.optLong("academicYearId").takeIf { it > 0L },
                academicYearTitle = o.optString("academicYearTitle", ""),
                linkedLessonPlanId = if (o.isNull("linkedLessonPlanId")) null else o.optLong("linkedLessonPlanId").takeIf { it > 0L },
                linkedLessonPlanTitle = o.optString("linkedLessonPlanTitle", ""),
                topic = o.optString("topic", ""),
                objective = o.optString("objective", ""),
                teacherName = o.optString("teacherName", ""),
                schoolName = o.optString("schoolName", ""),
                dateShamsi = o.optString("dateShamsi", ""),
                includeStudentNameField = o.optBoolean("includeStudentNameField", true),
                includeStudentNumberField = o.optBoolean("includeStudentNumberField", false),
                instructions = o.optString("instructions", ""),
                footerNote = o.optString("footerNote", "")
            )
        }.getOrDefault(StudioDocumentMetadata())
    }

    fun encodePageSettings(s: StudioPageSettings): String = JSONObject().apply {
        put("pageSize", s.pageSize.code)
        put("customWidthPt", s.customWidthPt.toDouble())
        put("customHeightPt", s.customHeightPt.toDouble())
        put("orientation", s.orientation.code)
        put("marginTopPt", s.marginTopPt.toDouble())
        put("marginBottomPt", s.marginBottomPt.toDouble())
        put("marginStartPt", s.marginStartPt.toDouble())
        put("marginEndPt", s.marginEndPt.toDouble())
        put("showHeader", s.showHeader)
        put("showFooter", s.showFooter)
        put("showPageNumbers", s.showPageNumbers)
        put("showBorderFrame", s.showBorderFrame)
        put("headerText", s.headerText)
        put("footerText", s.footerText)
        put("grayscale", s.grayscale)
        put("fontScale", s.fontScale.toDouble())
        put("flashcardGrid", s.flashcardGrid)
        put("visualTheme", s.visualTheme.code)
        put("backgroundAssetPath", s.backgroundAssetPath)
        put("backgroundAssetOpacity", s.backgroundAssetOpacity.toDouble())
        put("backgroundAssetMode", s.backgroundAssetMode)
        put("showAnswerPoints", s.showAnswerPoints)
        put("flashcardShowHeader", s.flashcardShowHeader)
        put("headerStyle", s.headerStyle.code)
        put("showBismillah", s.showBismillah)
        put("questionSpacingPt", s.questionSpacingPt.toDouble())
        put("questionStyle", s.questionStyle)
        put("showAppBrandingInFooter", s.showAppBrandingInFooter)
        put("flashcardPrintMode", s.flashcardPrintMode)
        put("flashcardDuplexFlip", s.flashcardDuplexFlip)
    }.toString()

    fun decodePageSettings(raw: String?): StudioPageSettings {
        if (raw.isNullOrBlank()) return StudioPageSettings()
        return runCatching {
            val o = JSONObject(raw)
            StudioPageSettings(
                pageSize = StudioPageSizePreset.fromCode(o.optString("pageSize")),
                customWidthPt = o.optDouble("customWidthPt", 595.0).toFloat(),
                customHeightPt = o.optDouble("customHeightPt", 842.0).toFloat(),
                orientation = StudioPageOrientation.fromCode(o.optString("orientation")),
                marginTopPt = o.optDouble("marginTopPt", 32.0).toFloat(),
                marginBottomPt = o.optDouble("marginBottomPt", 44.0).toFloat(),
                marginStartPt = o.optDouble("marginStartPt", 30.0).toFloat(),
                marginEndPt = o.optDouble("marginEndPt", 30.0).toFloat(),
                showHeader = o.optBoolean("showHeader", true),
                showFooter = o.optBoolean("showFooter", true),
                showPageNumbers = o.optBoolean("showPageNumbers", true),
                showBorderFrame = o.optBoolean("showBorderFrame", true),
                headerText = o.optString("headerText", ""),
                footerText = o.optString("footerText", ""),
                grayscale = o.optBoolean("grayscale", false),
                fontScale = o.optDouble("fontScale", 1.0).toFloat().coerceIn(0.8f, 1.4f),
                flashcardGrid = o.optString("flashcardGrid", "2x4").ifBlank { "2x4" },
                visualTheme = StudioVisualTheme.fromCode(o.optString("visualTheme")),
                backgroundAssetPath = o.optString("backgroundAssetPath", ""),
                backgroundAssetOpacity = o.optDouble("backgroundAssetOpacity", 0.22).toFloat().coerceIn(0.05f, 1f),
                backgroundAssetMode = o.optString("backgroundAssetMode", "watermark").ifBlank { "watermark" },
                showAnswerPoints = o.optBoolean("showAnswerPoints", true),
                flashcardShowHeader = o.optBoolean("flashcardShowHeader", false),
                headerStyle = StudioHeaderStyle.fromCode(o.optString("headerStyle")),
                showBismillah = o.optBoolean("showBismillah", true),
                questionSpacingPt = o.optDouble("questionSpacingPt", 12.0).toFloat().coerceIn(4f, 32f),
                questionStyle = o.optString("questionStyle", "clean").ifBlank { "clean" },
                showAppBrandingInFooter = o.optBoolean("showAppBrandingInFooter", false),
                flashcardPrintMode = o.optString("flashcardPrintMode", "duplex").ifBlank { "duplex" },
                flashcardDuplexFlip = o.optString("flashcardDuplexFlip", "long_edge").ifBlank { "long_edge" }
            )
        }.getOrDefault(StudioPageSettings())
    }

    fun encodeStringList(items: List<String>): String =
        JSONArray().apply { items.forEach { put(it) } }.toString()

    fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList { for (i in 0 until arr.length()) add(arr.optString(i, "")) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun encodeLongList(items: List<Long>): String =
        JSONArray().apply { items.forEach { put(it) } }.toString()

    fun decodeLongList(raw: String?): List<Long> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList { for (i in 0 until arr.length()) arr.optLong(i).takeIf { it > 0L }?.let(::add) }
        }.getOrDefault(emptyList())
    }

    fun encodePayload(payload: StudioPayload): String {
        val root = JSONObject()
        when (payload) {
            is StudioPayload.WorksheetPayload -> {
                root.put("kind", "worksheet")
                root.put("blocks", JSONArray().apply {
                    payload.blocks.forEach { put(blockToJson(it)) }
                })
                root.put("mathConfig", mathConfigToJson(payload.mathConfig))
            }
            is StudioPayload.ReadingPayload -> {
                root.put("kind", "reading")
                val r = payload.reading
                root.put("reading", JSONObject().apply {
                    put("passageTitle", r.passageTitle)
                    put("passageText", r.passageText)
                    put("passageType", r.passageType)
                    put("readingLevel", r.readingLevel)
                    put("vocabItems", JSONArray().apply {
                        r.vocabItems.forEach { v ->
                            put(JSONObject().apply {
                                put("word", v.word); put("meaning", v.meaning); put("example", v.example)
                            })
                        }
                    })
                    put("sentenceOrderItems", JSONArray().apply { r.sentenceOrderItems.forEach { put(it) } })
                    put("mainIdeaPrompt", r.mainIdeaPrompt)
                    put("mainIdeaAnswer", r.mainIdeaAnswer)
                    put("comprehensionQuestions", JSONArray().apply {
                        r.comprehensionQuestions.forEach { put(blockToJson(it)) }
                    })
                    put("fluencyTargetWpm", r.fluencyTargetWpm)
                    put("teacherInstructions", r.teacherInstructions)
                    put("showWritingLines", r.showWritingLines)
                })
            }
            is StudioPayload.DictationPayload -> {
                root.put("kind", "dictation")
                val d = payload.dictation
                root.put("dictation", JSONObject().apply {
                    put("mode", d.mode)
                    put("lessonTitle", d.lessonTitle)
                    put("chapter", d.chapter)
                    put("difficulty", d.difficulty)
                    put("wordList", JSONArray().apply { d.wordList.forEach { put(it) } })
                    put("sentences", JSONArray().apply { d.sentences.forEach { put(it) } })
                    put("passage", d.passage)
                    put("missingLetterItems", JSONArray().apply {
                        d.missingLetterItems.forEach {
                            put(JSONObject().apply {
                                put("partialWord", it.partialWord); put("fullWord", it.fullWord); put("hint", it.hint)
                            })
                        }
                    })
                    put("correctWordItems", JSONArray().apply {
                        d.correctWordItems.forEach {
                            put(JSONObject().apply {
                                put("prompt", it.prompt)
                                put("options", JSONArray().apply { it.options.forEach { opt -> put(opt) } })
                                put("correctWord", it.correctWord)
                            })
                        }
                    })
                    put("classificationGroups", JSONArray().apply {
                        d.classificationGroups.forEach { g ->
                            put(JSONObject().apply {
                                put("groupTitle", g.groupTitle)
                                put("words", JSONArray().apply { g.words.forEach { w -> put(w) } })
                            })
                        }
                    })
                    put("vocabNotes", JSONArray().apply {
                        d.vocabNotes.forEach { v ->
                            put(JSONObject().apply {
                                put("word", v.word); put("meaning", v.meaning); put("example", v.example)
                            })
                        }
                    })
                    put("teacherReferenceNote", d.teacherReferenceNote)
                    put("examHideWords", d.examHideWords)
                })
            }
            is StudioPayload.FlashcardPayload -> {
                root.put("kind", "flashcard")
                val f = payload.flashcardSet
                root.put("flashcardSet", JSONObject().apply {
                    put("collectionTopic", f.collectionTopic)
                    put("includeFrontAndBackInPdf", f.includeFrontAndBackInPdf)
                    put("showCutGuides", f.showCutGuides)
                    put("cards", JSONArray().apply {
                        f.cards.forEach { c ->
                            put(JSONObject().apply {
                                put("id", c.id)
                                put("frontText", c.frontText)
                                put("backText", c.backText)
                                put("hint", c.hint)
                                put("example", c.example)
                                put("category", c.category)
                                put("teacherNote", c.teacherNote)
                                if (c.imageAssetId != null) put("imageAssetId", c.imageAssetId) else put("imageAssetId", JSONObject.NULL)
                                put("imagePath", c.imagePath)
                            })
                        }
                    })
                })
            }
            is StudioPayload.PosterPayload -> {
                root.put("kind", "poster")
                val p = payload.poster
                root.put("poster", JSONObject().apply {
                    put("backgroundColorHex", p.backgroundColorHex)
                    put("frameStyle", p.frameStyle)
                    put("elements", JSONArray().apply {
                        p.elements.forEach { el ->
                            put(JSONObject().apply {
                                put("id", el.id)
                                put("kind", el.kind.code)
                                put("xFrac", el.xFrac.toDouble())
                                put("yFrac", el.yFrac.toDouble())
                                put("widthFrac", el.widthFrac.toDouble())
                                put("heightFrac", el.heightFrac.toDouble())
                                put("text", el.text)
                                put("fontSizeSp", el.fontSizeSp.toDouble())
                                put("bold", el.bold)
                                put("align", el.align.code)
                                put("bgColorHex", el.bgColorHex)
                                put("textColorHex", el.textColorHex)
                                put("borderColorHex", el.borderColorHex)
                                put("shapeType", el.shapeType)
                                put("iconName", el.iconName)
                                if (el.imageAssetId != null) put("imageAssetId", el.imageAssetId) else put("imageAssetId", JSONObject.NULL)
                                put("imagePath", el.imagePath)
                                el.tableData?.let { put("tableData", tableToJson(it)) }
                                put("listItems", JSONArray().apply { el.listItems.forEach { put(it) } })
                                put("zIndex", el.zIndex)
                                put("locked", el.locked)
                                put("rotationDeg", el.rotationDeg.toDouble())
                            })
                        }
                    })
                })
            }
            is StudioPayload.ActivityPayload -> {
                root.put("kind", "activity")
                val a = payload.activity
                root.put("activity", JSONObject().apply {
                    put("format", a.format.code)
                    put("participationMode", a.participationMode)
                    put("durationMinutes", a.durationMinutes)
                    put("objective", a.objective)
                    put("materialsNeeded", a.materialsNeeded)
                    put("instructions", a.instructions)
                    put("steps", JSONArray().apply { a.steps.forEach { put(it) } })
                    put("evaluationCriteria", JSONArray().apply { a.evaluationCriteria.forEach { put(it) } })
                    put("teacherNotes", a.teacherNotes)
                    put("gameItems", JSONArray().apply { a.gameItems.forEach { put(it) } })
                })
            }
            is StudioPayload.TablePayload -> {
                root.put("kind", "table")
                root.put("table", tableToJson(payload.table))
            }
        }
        return root.toString()
    }

    fun decodePayload(raw: String?, editorKind: StudioEditorKind): StudioPayload {
        if (raw.isNullOrBlank()) return defaultPayloadFor(editorKind)
        return runCatching {
            val root = JSONObject(raw)
            val kind = root.optString("kind", "").ifBlank {
                when (editorKind) {
                    StudioEditorKind.READING -> "reading"
                    StudioEditorKind.DICTATION -> "dictation"
                    StudioEditorKind.FLASHCARD -> "flashcard"
                    StudioEditorKind.POSTER -> "poster"
                    StudioEditorKind.ACTIVITY -> "activity"
                    StudioEditorKind.TABLE -> "table"
                    else -> "worksheet"
                }
            }
            when (kind) {
                "reading" -> {
                    val o = root.optJSONObject("reading") ?: JSONObject()
                    val vocabs = buildList {
                        val arr = o.optJSONArray("vocabItems") ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            val v = arr.optJSONObject(i) ?: continue
                            add(VocabItem(v.optString("word"), v.optString("meaning"), v.optString("example")))
                        }
                    }
                    val orderItems = buildList {
                        val arr = o.optJSONArray("sentenceOrderItems") ?: JSONArray()
                        for (i in 0 until arr.length()) add(arr.optString(i, ""))
                    }.filter { it.isNotBlank() }
                    val questions = buildList {
                        val arr = o.optJSONArray("comprehensionQuestions") ?: JSONArray()
                        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(blockFromJson(it)) }
                    }
                    StudioPayload.ReadingPayload(
                        ReadingMaterialData(
                            passageTitle = o.optString("passageTitle", ""),
                            passageText = o.optString("passageText", ""),
                            passageType = o.optString("passageType", "داستان کوتاه"),
                            readingLevel = o.optString("readingLevel", "مناسب پایه"),
                            vocabItems = vocabs,
                            sentenceOrderItems = orderItems,
                            mainIdeaPrompt = o.optString("mainIdeaPrompt", "پیام یا موضوع اصلی متن را در یک خط بنویسید."),
                            mainIdeaAnswer = o.optString("mainIdeaAnswer", ""),
                            comprehensionQuestions = questions,
                            fluencyTargetWpm = o.optInt("fluencyTargetWpm", 0),
                            teacherInstructions = o.optString("teacherInstructions", ""),
                            showWritingLines = o.optBoolean("showWritingLines", true)
                        )
                    )
                }
                "dictation" -> {
                    val o = root.optJSONObject("dictation") ?: JSONObject()
                    StudioPayload.DictationPayload(
                        DictationMaterialData(
                            mode = o.optString("mode", "word_list"),
                            lessonTitle = o.optString("lessonTitle", ""),
                            chapter = o.optString("chapter", ""),
                            difficulty = o.optString("difficulty", "متوسط"),
                            wordList = jsonArrayToStrings(o.optJSONArray("wordList")),
                            sentences = jsonArrayToStrings(o.optJSONArray("sentences")),
                            passage = o.optString("passage", ""),
                            missingLetterItems = buildList {
                                val arr = o.optJSONArray("missingLetterItems") ?: JSONArray()
                                for (i in 0 until arr.length()) {
                                    val it = arr.optJSONObject(i) ?: continue
                                    add(DictationMissingItem(it.optString("partialWord"), it.optString("fullWord"), it.optString("hint")))
                                }
                            },
                            correctWordItems = buildList {
                                val arr = o.optJSONArray("correctWordItems") ?: JSONArray()
                                for (i in 0 until arr.length()) {
                                    val it = arr.optJSONObject(i) ?: continue
                                    add(DictationChoiceItem(it.optString("prompt"), jsonArrayToStrings(it.optJSONArray("options")), it.optString("correctWord")))
                                }
                            },
                            classificationGroups = buildList {
                                val arr = o.optJSONArray("classificationGroups") ?: JSONArray()
                                for (i in 0 until arr.length()) {
                                    val it = arr.optJSONObject(i) ?: continue
                                    add(DictationGroupItem(it.optString("groupTitle"), jsonArrayToStrings(it.optJSONArray("words"))))
                                }
                            },
                            vocabNotes = buildList {
                                val arr = o.optJSONArray("vocabNotes") ?: JSONArray()
                                for (i in 0 until arr.length()) {
                                    val v = arr.optJSONObject(i) ?: continue
                                    add(VocabItem(v.optString("word"), v.optString("meaning"), v.optString("example")))
                                }
                            },
                            teacherReferenceNote = o.optString("teacherReferenceNote", ""),
                            examHideWords = o.optBoolean("examHideWords", false)
                        )
                    )
                }
                "flashcard" -> {
                    val o = root.optJSONObject("flashcardSet") ?: JSONObject()
                    val cards = buildList {
                        val arr = o.optJSONArray("cards") ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            val c = arr.optJSONObject(i) ?: continue
                            add(
                                FlashcardItem(
                                    id = c.optString("id", "fc_${i + 1}"),
                                    frontText = c.optString("frontText", ""),
                                    backText = c.optString("backText", ""),
                                    hint = c.optString("hint", ""),
                                    example = c.optString("example", ""),
                                    category = c.optString("category", ""),
                                    teacherNote = c.optString("teacherNote", ""),
                                    imageAssetId = if (c.isNull("imageAssetId")) null else c.optLong("imageAssetId").takeIf { it > 0L },
                                    imagePath = c.optString("imagePath", "")
                                )
                            )
                        }
                    }
                    StudioPayload.FlashcardPayload(
                        FlashcardSetData(
                            collectionTopic = o.optString("collectionTopic", ""),
                            cards = cards,
                            includeFrontAndBackInPdf = o.optBoolean("includeFrontAndBackInPdf", true),
                            showCutGuides = o.optBoolean("showCutGuides", true)
                        )
                    )
                }
                "poster" -> {
                    val o = root.optJSONObject("poster") ?: JSONObject()
                    val elements = buildList {
                        val arr = o.optJSONArray("elements") ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            val e = arr.optJSONObject(i) ?: continue
                            add(
                                PosterElement(
                                    id = e.optString("id", "el_${i + 1}"),
                                    kind = PosterElementKind.fromCode(e.optString("kind")),
                                    xFrac = e.optDouble("xFrac", 0.08).toFloat().coerceIn(0f, 0.95f),
                                    yFrac = e.optDouble("yFrac", 0.1).toFloat().coerceIn(0f, 0.95f),
                                    widthFrac = e.optDouble("widthFrac", 0.84).toFloat().coerceIn(0.05f, 1f),
                                    heightFrac = e.optDouble("heightFrac", 0.12).toFloat().coerceIn(0.02f, 1f),
                                    text = e.optString("text", ""),
                                    fontSizeSp = e.optDouble("fontSizeSp", 15.0).toFloat(),
                                    bold = e.optBoolean("bold", true),
                                    align = StudioTextAlign.fromCode(e.optString("align")),
                                    bgColorHex = e.optString("bgColorHex", "#FFFFFF"),
                                    textColorHex = e.optString("textColorHex", "#003D33"),
                                    borderColorHex = e.optString("borderColorHex", "#C9A23F"),
                                    shapeType = e.optString("shapeType", "rounded_rect"),
                                    iconName = e.optString("iconName", "star"),
                                    imageAssetId = if (e.isNull("imageAssetId")) null else e.optLong("imageAssetId").takeIf { it > 0L },
                                    imagePath = e.optString("imagePath", ""),
                                    tableData = e.optJSONObject("tableData")?.let { tableFromJson(it) },
                                    listItems = jsonArrayToStrings(e.optJSONArray("listItems")),
                                    zIndex = e.optInt("zIndex", i),
                                    locked = e.optBoolean("locked", false),
                                    rotationDeg = e.optDouble("rotationDeg", 0.0).toFloat()
                                )
                            )
                        }
                    }
                    StudioPayload.PosterPayload(
                        PosterDesignData(
                            backgroundColorHex = o.optString("backgroundColorHex", "#FAFDFB"),
                            frameStyle = o.optString("frameStyle", "emerald_gold"),
                            elements = elements
                        )
                    )
                }
                "activity" -> {
                    val o = root.optJSONObject("activity") ?: JSONObject()
                    StudioPayload.ActivityPayload(
                        ClassroomActivityData(
                            format = ClassroomActivityFormat.fromCode(o.optString("format")),
                            participationMode = o.optString("participationMode", "گروهی"),
                            durationMinutes = o.optInt("durationMinutes", 20),
                            objective = o.optString("objective", ""),
                            materialsNeeded = o.optString("materialsNeeded", ""),
                            instructions = o.optString("instructions", ""),
                            steps = jsonArrayToStrings(o.optJSONArray("steps")),
                            evaluationCriteria = jsonArrayToStrings(o.optJSONArray("evaluationCriteria")),
                            teacherNotes = o.optString("teacherNotes", ""),
                            gameItems = jsonArrayToStrings(o.optJSONArray("gameItems"))
                        )
                    )
                }
                "table" -> {
                    val o = root.optJSONObject("table") ?: JSONObject()
                    StudioPayload.TablePayload(tableFromJson(o))
                }
                else -> {
                    val blocks = buildList {
                        val arr = root.optJSONArray("blocks") ?: JSONArray()
                        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(blockFromJson(it)) }
                    }
                    val mc = root.optJSONObject("mathConfig")?.let { mathConfigFromJson(it) } ?: MathGeneratorConfig()
                    StudioPayload.WorksheetPayload(blocks = blocks, mathConfig = mc)
                }
            }
        }.getOrDefault(defaultPayloadFor(editorKind))
    }

    fun defaultPayloadFor(kind: StudioEditorKind): StudioPayload = when (kind) {
        StudioEditorKind.READING -> StudioPayload.ReadingPayload()
        StudioEditorKind.DICTATION -> StudioPayload.DictationPayload()
        StudioEditorKind.FLASHCARD -> StudioPayload.FlashcardPayload()
        StudioEditorKind.POSTER -> StudioPayload.PosterPayload()
        StudioEditorKind.ACTIVITY -> StudioPayload.ActivityPayload()
        StudioEditorKind.TABLE -> StudioPayload.TablePayload()
        StudioEditorKind.WORKSHEET, StudioEditorKind.MATH -> StudioPayload.WorksheetPayload()
    }

    fun collectReferencedAssetIds(payload: StudioPayload): List<Long> = when (payload) {
        is StudioPayload.WorksheetPayload -> payload.blocks.mapNotNull { it.imageAssetId }
        is StudioPayload.ReadingPayload -> payload.reading.comprehensionQuestions.mapNotNull { it.imageAssetId }
        is StudioPayload.FlashcardPayload -> payload.flashcardSet.cards.mapNotNull { it.imageAssetId }
        is StudioPayload.PosterPayload -> payload.poster.elements.mapNotNull { it.imageAssetId }
        else -> emptyList()
    }.distinct()

    private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList { for (i in 0 until arr.length()) add(arr.optString(i, "")) }.filter { it.isNotBlank() }
    }

    private fun blockToJson(b: StudioBlock): JSONObject = JSONObject().apply {
        put("id", b.id)
        put("type", b.type.code)
        put("text", b.text)
        put("secondaryText", b.secondaryText)
        put("answerKey", b.answerKey)
        put("teacherNote", b.teacherNote)
        put("options", JSONArray().apply { b.options.forEach { put(it) } })
        put("matchingPairs", JSONArray().apply {
            b.matchingPairs.forEach { (l, r) ->
                put(JSONObject().apply { put("left", l); put("right", r) })
            }
        })
        b.tableData?.let { put("tableData", tableToJson(it)) }
        if (b.imageAssetId != null) put("imageAssetId", b.imageAssetId) else put("imageAssetId", JSONObject.NULL)
        put("imagePath", b.imagePath)
        put("imageWidthFraction", b.imageWidthFraction.toDouble())
        put("imageRotation", b.imageRotation)
        put("writingLines", b.writingLines)
        put("numberGridRows", b.numberGridRows)
        put("numberGridCols", b.numberGridCols)
        put("numberGridValues", JSONArray().apply { b.numberGridValues.forEach { put(it) } })
        put("shapeKind", b.shapeKind)
        put("shapeParam1", b.shapeParam1)
        put("shapeParam2", b.shapeParam2)
        if (b.sourceQuestionId != null) put("sourceQuestionId", b.sourceQuestionId) else put("sourceQuestionId", JSONObject.NULL)
        put("points", b.points.toDouble())
        put("format", JSONObject().apply {
            put("fontSizeSp", b.format.fontSizeSp.toDouble())
            put("bold", b.format.bold)
            put("italic", b.format.italic)
            put("align", b.format.align.code)
            put("direction", b.format.direction.code)
            put("spacingBeforeDp", b.format.spacingBeforeDp)
            put("spacingAfterDp", b.format.spacingAfterDp)
        })
    }

    private fun blockFromJson(o: JSONObject): StudioBlock {
        val fmtObj = o.optJSONObject("format")
        val pairs = buildList {
            val arr = o.optJSONArray("matchingPairs") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                add(p.optString("left", "") to p.optString("right", ""))
            }
        }
        val gridVals = buildList {
            val arr = o.optJSONArray("numberGridValues") ?: JSONArray()
            for (i in 0 until arr.length()) add(arr.optString(i, ""))
        }
        return StudioBlock(
            id = o.optString("id", "blk_${System.nanoTime()}"),
            type = StudioBlockType.fromCode(o.optString("type")),
            text = o.optString("text", ""),
            secondaryText = o.optString("secondaryText", ""),
            answerKey = o.optString("answerKey", ""),
            teacherNote = o.optString("teacherNote", ""),
            options = jsonArrayToStrings(o.optJSONArray("options")),
            matchingPairs = pairs,
            tableData = o.optJSONObject("tableData")?.let { tableFromJson(it) },
            imageAssetId = if (o.isNull("imageAssetId")) null else o.optLong("imageAssetId").takeIf { it > 0L },
            imagePath = o.optString("imagePath", ""),
            imageWidthFraction = o.optDouble("imageWidthFraction", 0.65).toFloat().coerceIn(0.2f, 1f),
            imageRotation = o.optInt("imageRotation", 0),
            writingLines = o.optInt("writingLines", 3).coerceIn(1, 15),
            numberGridRows = o.optInt("numberGridRows", 0).coerceIn(0, 12),
            numberGridCols = o.optInt("numberGridCols", 0).coerceIn(0, 12),
            numberGridValues = gridVals,
            shapeKind = o.optString("shapeKind", ""),
            shapeParam1 = o.optString("shapeParam1", ""),
            shapeParam2 = o.optString("shapeParam2", ""),
            sourceQuestionId = if (o.isNull("sourceQuestionId")) null else o.optLong("sourceQuestionId").takeIf { it > 0L },
            points = o.optDouble("points", 1.0).toFloat(),
            format = if (fmtObj != null) {
                StudioBlockFormat(
                    fontSizeSp = fmtObj.optDouble("fontSizeSp", 11.5).toFloat().coerceIn(8f, 28f),
                    bold = fmtObj.optBoolean("bold", false),
                    italic = fmtObj.optBoolean("italic", false),
                    align = StudioTextAlign.fromCode(fmtObj.optString("align")),
                    direction = StudioTextDirection.fromCode(fmtObj.optString("direction")),
                    spacingBeforeDp = fmtObj.optInt("spacingBeforeDp", 4),
                    spacingAfterDp = fmtObj.optInt("spacingAfterDp", 6)
                )
            } else StudioBlockFormat()
        )
    }

    private fun mathConfigToJson(c: MathGeneratorConfig): JSONObject = JSONObject().apply {
        put("exerciseType", c.exerciseType.code)
        put("count", c.count)
        put("minValue", c.minValue)
        put("maxValue", c.maxValue)
        put("operandsCount", c.operandsCount)
        put("allowRemainder", c.allowRemainder)
        put("allowNegative", c.allowNegative)
        put("denominatorMax", c.denominatorMax)
        put("includeVectorDiagram", c.includeVectorDiagram)
        put("seed", c.seed)
    }

    private fun mathConfigFromJson(o: JSONObject): MathGeneratorConfig = MathGeneratorConfig(
        exerciseType = MathExerciseType.fromCode(o.optString("exerciseType")),
        count = o.optInt("count", 8).coerceIn(1, 30),
        minValue = o.optInt("minValue", 1),
        maxValue = o.optInt("maxValue", 99),
        operandsCount = o.optInt("operandsCount", 2).coerceIn(2, 4),
        allowRemainder = o.optBoolean("allowRemainder", false),
        allowNegative = o.optBoolean("allowNegative", false),
        denominatorMax = o.optInt("denominatorMax", 8).coerceIn(2, 12),
        includeVectorDiagram = o.optBoolean("includeVectorDiagram", true),
        seed = o.optLong("seed", 1001L)
    )

    fun tableToJson(t: EducationalTableData): JSONObject = JSONObject().apply {
        put("tableType", t.tableType.code)
        put("caption", t.caption)
        put("rows", t.rows)
        put("cols", t.cols)
        put("columnWeights", JSONArray().apply { t.columnWeights.forEach { put(it.toDouble()) } })
        put("rowHeightsPt", JSONArray().apply { t.rowHeightsPt.forEach { put(it.toDouble()) } })
        put("borderColorHex", t.borderColorHex)
        put("borderWidthPt", t.borderWidthPt.toDouble())
        put("rtlLayout", t.rtlLayout)
        put("cells", JSONArray().apply {
            t.cells.forEach { c ->
                put(JSONObject().apply {
                    put("row", c.row)
                    put("col", c.col)
                    put("rowSpan", c.rowSpan)
                    put("colSpan", c.colSpan)
                    put("text", c.text)
                    put("isHeader", c.isHeader)
                    put("bgColorHex", c.bgColorHex)
                    put("textColorHex", c.textColorHex)
                    put("align", c.align.code)
                    put("bold", c.bold)
                })
            }
        })
    }

    fun tableFromJson(o: JSONObject): EducationalTableData {
        val rows = o.optInt("rows", 4).coerceIn(1, 30)
        val cols = o.optInt("cols", 3).coerceIn(1, 12)
        val colW = buildList {
            val arr = o.optJSONArray("columnWeights")
            if (arr != null) for (i in 0 until arr.length()) add(arr.optDouble(i, 1.0).toFloat().coerceAtLeast(0.3f))
        }.let { if (it.size == cols) it else List(cols) { 1f } }
        val rowH = buildList {
            val arr = o.optJSONArray("rowHeightsPt")
            if (arr != null) for (i in 0 until arr.length()) add(arr.optDouble(i, 30.0).toFloat().coerceIn(18f, 120f))
        }.let { if (it.size == rows) it else List(rows) { 30f } }
        val cells = buildList {
            val arr = o.optJSONArray("cells") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                add(
                    TableCellData(
                        row = c.optInt("row", 0),
                        col = c.optInt("col", 0),
                        rowSpan = c.optInt("rowSpan", 1).coerceAtLeast(1),
                        colSpan = c.optInt("colSpan", 1).coerceAtLeast(1),
                        text = c.optString("text", ""),
                        isHeader = c.optBoolean("isHeader", false),
                        bgColorHex = c.optString("bgColorHex", ""),
                        textColorHex = c.optString("textColorHex", "#10221E"),
                        align = StudioTextAlign.fromCode(c.optString("align")),
                        bold = c.optBoolean("bold", false)
                    )
                )
            }
        }
        return EducationalTableData(
            tableType = EducationalTableType.fromCode(o.optString("tableType")),
            caption = o.optString("caption", ""),
            rows = rows,
            cols = cols,
            columnWeights = colW,
            rowHeightsPt = rowH,
            borderColorHex = o.optString("borderColorHex", "#3D6053"),
            borderWidthPt = o.optDouble("borderWidthPt", 0.85).toFloat().coerceIn(0.4f, 3f),
            rtlLayout = o.optBoolean("rtlLayout", true),
            cells = cells
        )
    }

    /**
     * بسته‌بندی قابل‌اشتراک‌گذاری قالب در قالب JSON استاندارد و امن (بدون مسیر فایل‌های محلی دستگاه).
     */
    fun encodeTemplatePackage(template: StudioTemplateRecord): String {
        val cleanPayload = stripLocalPathsFromPayload(decodePayload(template.payloadJson, template.editorKind))
        val cleanSettings = template.pageSettings.copy(backgroundAssetPath = "")
        return JSONObject().apply {
            put("format", "moalemyar_studio_template")
            put("version", 1)
            put("title", template.title.trim())
            put("description", template.description.trim())
            put("category", template.category.code)
            put("editorKind", template.editorKind.code)
            put("gradeHint", template.gradeHint.trim())
            put("subjectHint", template.subjectHint.trim())
            put("metadata", JSONObject(encodeMetadata(template.metadata)))
            put("pageSettings", JSONObject(encodePageSettings(cleanSettings)))
            put("payload", JSONObject(encodePayload(cleanPayload)))
        }.toString(2)
    }

    /**
     * خواندن و اعتبارسنجی فایل JSON قالب استودیو برای واردکردن به کتابخانه قالب‌های معلم.
     */
    fun decodeTemplatePackage(raw: String): StudioTemplateRecord {
        require(raw.isNotBlank()) { "فایل قالب خالی است." }
        require(raw.length <= 2_000_000) { "حجم فایل قالب بیش از حد مجاز است." }
        val root = runCatching { JSONObject(raw) }
            .getOrElse { throw IllegalArgumentException("فرمت JSON فایل قالب معتبر نیست.") }
        val fmt = root.optString("format", "")
        require(fmt == "moalemyar_studio_template" || root.has("payload")) {
            "این فایل یک بسته قالب استاندارد معلم‌یار نیست."
        }
        val title = root.optString("title", "").trim().take(120)
        require(title.isNotBlank()) { "عنوان قالب در فایل یافت نشد." }
        val category = StudioContentCategory.fromCode(root.optString("category"))
        val editorKind = StudioEditorKind.fromCode(
            root.optString("editorKind", "").ifBlank { category.defaultEditorKind.code }
        )
        val metadata = root.optJSONObject("metadata")?.toString()?.let(::decodeMetadata)
            ?: StudioDocumentMetadata(title = title)
        val pageSettings = root.optJSONObject("pageSettings")?.toString()?.let(::decodePageSettings)
            ?.copy(backgroundAssetPath = "")
            ?: StudioPageSettings()
        val payloadObj = root.optJSONObject("payload")
        val decodedPayload = stripLocalPathsFromPayload(decodePayload(payloadObj?.toString(), editorKind))
        return StudioTemplateRecord(
            id = 0L,
            title = title,
            description = root.optString("description", "").trim().take(400),
            category = category,
            editorKind = editorKind,
            isBuiltIn = false,
            gradeHint = root.optString("gradeHint", "").trim().take(60),
            subjectHint = root.optString("subjectHint", "").trim().take(80),
            metadata = metadata.copy(classId = null, academicYearId = null, linkedLessonPlanId = null),
            pageSettings = pageSettings,
            payloadJson = encodePayload(decodedPayload),
            attachmentAssetIds = emptyList()
        )
    }

    private fun stripLocalPathsFromPayload(payload: StudioPayload): StudioPayload = when (payload) {
        is StudioPayload.WorksheetPayload -> payload.copy(
            blocks = payload.blocks.map { it.copy(imageAssetId = null, imagePath = "", sourceQuestionId = null) }
        )
        is StudioPayload.ReadingPayload -> payload.copy(
            reading = payload.reading.copy(
                comprehensionQuestions = payload.reading.comprehensionQuestions.map {
                    it.copy(imageAssetId = null, imagePath = "", sourceQuestionId = null)
                }
            )
        )
        is StudioPayload.FlashcardPayload -> payload.copy(
            flashcardSet = payload.flashcardSet.copy(
                cards = payload.flashcardSet.cards.map { it.copy(imageAssetId = null, imagePath = "") }
            )
        )
        is StudioPayload.PosterPayload -> payload.copy(
            poster = payload.poster.copy(
                elements = payload.poster.elements.map { it.copy(imageAssetId = null, imagePath = "") }
            )
        )
        else -> payload
    }
}
