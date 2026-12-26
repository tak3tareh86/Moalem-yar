package ir.moalemyar.app.ui.studio

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.PersianCalendarRecurrence
import ir.moalemyar.app.data.local.StudioAssetRecord
import ir.moalemyar.app.data.local.StudioAssetsManager
import ir.moalemyar.app.data.local.StudioContentCategory
import ir.moalemyar.app.data.local.StudioDocumentMetadata
import ir.moalemyar.app.data.local.StudioEditorKind
import ir.moalemyar.app.data.local.StudioJsonCodec
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioRepository
import ir.moalemyar.app.data.local.StudioTemplateRecord
import ir.moalemyar.app.ui.home.ModernSearchField
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudioPdfExporter

@Composable
fun StudioWorkspaceScreen(
    selectedClassId: Long?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val studioRepo = remember { StudioRepository(context) }
    val featureRepo = remember { LocalFeatureRepository(context) }
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val activeClass = remember(selectedClassId) {
        if (selectedClassId == null) null else teacherRepo.getClasses().firstOrNull { it.id == selectedClassId }
    }
    val teacherNamePref = remember { featureRepo.getPreference("teacher_name").orEmpty() }
    val schoolNamePref = remember { featureRepo.getPreference("teacher_school").orEmpty() }
    val todayShamsi = remember { PersianCalendarRecurrence.todayShamsi() }
    var dataVersion by remember { mutableIntStateOf(0) }

    var activeTab by remember { mutableStateOf(StudioMainTab.CREATE) }

    // فیلترهای کتابخانه پروژه‌ها
    var selectedCategoryFilter by remember { mutableStateOf<StudioContentCategory?>(null) }
    var statusFilter by remember { mutableStateOf<String?>(null) } // null | "draft" | "completed"
    var favoritesOnly by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var projectSortBy by remember { mutableStateOf("updated_desc") } // updated_desc | created_desc | title_asc
    var showProjectCategorySheet by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    // فیلترهای صفحه قالب‌ها
    var templateSearchQuery by remember { mutableStateOf("") }
    var templateSourceFilter by remember { mutableIntStateOf(0) } // 0=همه, 1=پیش‌فرض, 2=شخصی
    var templateCategoryFilter by remember { mutableStateOf<StudioContentCategory?>(null) }
    var templateGradeFilter by remember { mutableStateOf<String?>(null) }
    var templateSubjectFilter by remember { mutableStateOf<String?>(null) }
    var templateSortBy by remember { mutableStateOf("default") } // default | updated_desc | title_asc
    var templateSortMenuExpanded by remember { mutableStateOf(false) }
    var showTemplateCategorySheet by remember { mutableStateOf(false) }
    var showGradeSubjectSheet by remember { mutableStateOf(false) }
    var showCreateCustomTemplateDialog by remember { mutableStateOf(false) }
    var previewTemplate by remember { mutableStateOf<StudioTemplateRecord?>(null) }

    // فیلترهای صفحه فایل‌ها
    var assetSearchQuery by remember { mutableStateOf("") }
    var assetTypeFilter by remember { mutableIntStateOf(0) } // 0=همه, 1=تصاویر, 2=PDF
    var previewAsset by remember { mutableStateOf<StudioAssetRecord?>(null) }

    // ناوبری داخلی استودیو
    var editingProjectId by remember { mutableStateOf<Long?>(null) }
    var editingTemplateId by remember { mutableStateOf<Long?>(null) }
    var previewProjectId by remember { mutableStateOf<Long?>(null) }
    var studyFlashcardProjectId by remember { mutableStateOf<Long?>(null) }

    // دیالوگ‌ها و پیام‌ها
    var showTemplateSelector by remember { mutableStateOf<StudioContentCategory?>(null) }
    var pendingDeleteProjectId by remember { mutableStateOf<Long?>(null) }
    var pendingRenameProject by remember { mutableStateOf<StudioProjectRecord?>(null) }
    var pendingDeleteTemplate by remember { mutableStateOf<StudioTemplateRecord?>(null) }
    var pendingEditTemplateMetadata by remember { mutableStateOf<StudioTemplateRecord?>(null) }
    var pendingExportTemplate by remember { mutableStateOf<StudioTemplateRecord?>(null) }
    var pendingDeleteAsset by remember { mutableStateOf<StudioAssetRecord?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val allProjects = remember(dataVersion) { studioRepo.getProjects() }
    val allProjectsCount = allProjects.size

    val projects = remember(dataVersion, selectedCategoryFilter, statusFilter, favoritesOnly, searchQuery, projectSortBy) {
        studioRepo.getProjects(
            category = selectedCategoryFilter,
            statusFilter = statusFilter,
            favoritesOnly = favoritesOnly,
            searchQuery = searchQuery,
            sortBy = projectSortBy
        )
    }

    val templates = remember(dataVersion) {
        studioRepo.getTemplates()
    }

    val availableTemplateGrades = remember(templates) {
        templates.map { it.gradeHint.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val availableTemplateSubjects = remember(templates) {
        templates.map { it.subjectHint.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredTemplates = remember(
        templates,
        templateSearchQuery,
        templateSourceFilter,
        templateCategoryFilter,
        templateGradeFilter,
        templateSubjectFilter,
        templateSortBy
    ) {
        val q = templateSearchQuery.trim().lowercase()
        val matched = templates.filter { tpl ->
            val matchSource = when (templateSourceFilter) {
                1 -> tpl.isBuiltIn
                2 -> !tpl.isBuiltIn
                else -> true
            }
            val matchCategory = templateCategoryFilter == null || tpl.category == templateCategoryFilter
            val matchGrade = templateGradeFilter == null || tpl.gradeHint.trim() == templateGradeFilter
            val matchSubject = templateSubjectFilter == null || tpl.subjectHint.trim() == templateSubjectFilter
            val matchSearch = q.isEmpty() ||
                tpl.title.lowercase().contains(q) ||
                tpl.description.lowercase().contains(q) ||
                tpl.category.persianTitle.lowercase().contains(q) ||
                tpl.subjectHint.lowercase().contains(q) ||
                tpl.gradeHint.lowercase().contains(q)
            matchSource && matchCategory && matchGrade && matchSubject && matchSearch
        }
        when (templateSortBy) {
            "updated_desc" -> matched.sortedByDescending { it.updatedAt }
            "title_asc" -> matched.sortedBy { it.title }
            else -> matched
        }
    }

    val templateCountsByCategory = remember(templates) {
        templates.groupingBy { it.category }.eachCount()
    }

    val assets = remember(dataVersion) {
        StudioAssetsManager.getAllAssets(context)
    }

    val filteredAssets = remember(assets, assetSearchQuery, assetTypeFilter) {
        val q = assetSearchQuery.trim().lowercase()
        assets.filter { asset ->
            val isPdf = asset.assetType == "pdf_reference"
            val matchType = when (assetTypeFilter) {
                1 -> !isPdf
                2 -> isPdf
                else -> true
            }
            val matchSearch = q.isEmpty() || asset.displayName.lowercase().contains(q)
            matchType && matchSearch
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                StudioAssetsManager.importImageFromUri(context, uri)
            }.onSuccess {
                dataVersion++
                feedbackIsError = false
                feedbackMessage = "تصویر با موفقیت در استودیو ذخیره شد."
            }.onFailure {
                feedbackIsError = true
                feedbackMessage = it.message ?: "خطا در ورود تصویر."
            }
        }
    }

    val pdfReferencePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                StudioAssetsManager.importReferencePdfFromUri(context, uri)
            }.onSuccess {
                dataVersion++
                feedbackIsError = false
                feedbackMessage = "سند PDF مرجع با موفقیت پیوست شد."
            }.onFailure {
                feedbackIsError = true
                feedbackMessage = it.message ?: "خطا در ورود PDF مرجع."
            }
        }
    }

    val importTemplateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("امکان خواندن فایل انتخاب‌شده وجود ندارد.")
                studioRepo.importTemplateFromJson(raw)
            }.onSuccess {
                dataVersion++
                templateSourceFilter = 2
                feedbackIsError = false
                feedbackMessage = "قالب با موفقیت از فایل JSON وارد و به قالب‌های شخصی اضافه شد."
            }.onFailure {
                feedbackIsError = true
                feedbackMessage = it.message ?: "فایل انتخاب‌شده قالب معتبر معلم‌یار نیست."
            }
        }
    }

    val exportTemplateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        val tpl = pendingExportTemplate
        pendingExportTemplate = null
        if (uri != null && tpl != null) {
            runCatching {
                val json = StudioJsonCodec.encodeTemplatePackage(tpl)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(json) }
                    ?: error("امکان ذخیره فایل در مسیر انتخاب‌شده وجود ندارد.")
            }.onSuccess {
                feedbackIsError = false
                feedbackMessage = "فایل JSON قالب «${tpl.title}» ذخیره شد."
            }.onFailure {
                feedbackIsError = true
                feedbackMessage = it.message ?: "خطا در خروجی گرفتن از قالب."
            }
        }
    }

    BackHandler(enabled = true) {
        when {
            studyFlashcardProjectId != null -> studyFlashcardProjectId = null
            previewProjectId != null -> previewProjectId = null
            editingProjectId != null -> editingProjectId = null
            editingTemplateId != null -> editingTemplateId = null
            activeTab != StudioMainTab.CREATE -> activeTab = StudioMainTab.CREATE
            else -> onClose()
        }
    }

    val currentEditTemplateId = editingTemplateId
    if (currentEditTemplateId != null) {
        val tpl = studioRepo.getTemplateById(currentEditTemplateId)
        if (tpl != null && !tpl.isBuiltIn) {
            val virtualProj = remember(tpl) {
                StudioProjectRecord(
                    id = 0L,
                    title = tpl.title,
                    category = tpl.category,
                    editorKind = tpl.editorKind,
                    metadata = tpl.metadata,
                    pageSettings = tpl.pageSettings,
                    payload = runCatching {
                        StudioJsonCodec.decodePayload(tpl.payloadJson, tpl.editorKind)
                    }.getOrElse { StudioJsonCodec.defaultPayloadFor(tpl.editorKind) },
                    attachmentAssetIds = tpl.attachmentAssetIds
                )
            }
            StudioProjectEditorScreen(
                project = virtualProj,
                onBack = { editingTemplateId = null; dataVersion++ },
                onSave = { updated ->
                    studioRepo.updateTemplate(
                        templateId = tpl.id,
                        newTitle = updated.title.ifBlank { tpl.title },
                        newDescription = tpl.description,
                        newMetadata = updated.metadata,
                        newPageSettings = updated.pageSettings,
                        newPayloadJson = StudioJsonCodec.encodePayload(updated.payload)
                    )
                    dataVersion++
                },
                onPreview = { previewTemplate = studioRepo.getTemplateById(tpl.id) ?: tpl }
            )
            previewTemplate?.let { previewTpl ->
                StudioTemplatePreviewDialog(
                    template = previewTpl,
                    onDismiss = { previewTemplate = null },
                    onUseTemplate = {
                        previewTemplate = null
                        editingTemplateId = null
                        val newId = studioRepo.createProjectFromTemplate(
                            template = previewTpl,
                            activeClass = activeClass,
                            teacherName = teacherNamePref,
                            schoolName = schoolNamePref,
                            todayShamsi = todayShamsi
                        )
                        editingProjectId = newId
                    }
                )
            }
            return
        }
    }

    val currentStudyId = studyFlashcardProjectId
    if (currentStudyId != null) {
        val proj = studioRepo.getProjectById(currentStudyId)
        if (proj != null) {
            StudioFlashcardStudyScreen(
                project = proj,
                onDismiss = { studyFlashcardProjectId = null }
            )
            return
        }
    }

    val currentPreviewId = previewProjectId
    if (currentPreviewId != null) {
        val proj = studioRepo.getProjectById(currentPreviewId)
        if (proj != null) {
            StudioPreviewExportDialog(
                project = proj,
                onDismiss = { previewProjectId = null },
                onDataChanged = { dataVersion++ }
            )
        }
    }

    val currentEditId = editingProjectId
    if (currentEditId != null) {
        val proj = studioRepo.getProjectById(currentEditId)
        if (proj != null) {
            StudioProjectEditorScreen(
                project = proj,
                onBack = { editingProjectId = null; dataVersion++ },
                onSave = { updated ->
                    studioRepo.saveProject(updated)
                    dataVersion++
                },
                onPreview = { previewProjectId = proj.id },
                onStartStudy = if (proj.editorKind == StudioEditorKind.FLASHCARD) {
                    { studyFlashcardProjectId = proj.id }
                } else null
            )
            return
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MoalemYarGradients.background)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                StudioTopBar(
                    currentTab = activeTab,
                    onClose = onClose
                )
            },
            bottomBar = {
                StudioBottomNavigationBar(
                    currentTab = activeTab,
                    projectsCount = allProjectsCount,
                    templatesCount = templates.size,
                    assetsCount = assets.size,
                    onSelect = { activeTab = it }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                feedbackMessage?.let { msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (feedbackIsError) Color(0xFF7D2324) else MoalemYarColors.Emerald)
                            .border(
                                0.8.dp,
                                if (feedbackIsError) Color(0xFFFFB4AB).copy(alpha = 0.6f) else MoalemYarColors.Gold.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (feedbackIsError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (feedbackIsError) Color(0xFFFFDAD6) else MoalemYarColors.GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(text = msg.toPersianDigits(), color = MoalemYarColors.OnDark, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { feedbackMessage = null; feedbackIsError = false }) {
                            Text("بستن", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                when (activeTab) {
                    StudioMainTab.CREATE -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentPadding = PaddingValues(bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                // کارت خلاصه وضعیت استودیو
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MoalemYarColors.ForestDeep.copy(alpha = 0.88f),
                                    border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StudioSummaryStat(
                                            value = StudioContentCategory.entries.size.toPersianDigits(),
                                            label = "ابزار ساخت"
                                        )
                                        Box(modifier = Modifier.width(1.dp).height(28.dp).background(MoalemYarColors.Gold.copy(alpha = 0.3f)))
                                        StudioSummaryStat(
                                            value = allProjectsCount.toPersianDigits(),
                                            label = "پروژه من",
                                            onClick = { activeTab = StudioMainTab.LIBRARY }
                                        )
                                        Box(modifier = Modifier.width(1.dp).height(28.dp).background(MoalemYarColors.Gold.copy(alpha = 0.3f)))
                                        StudioSummaryStat(
                                            value = templates.size.toPersianDigits(),
                                            label = "قالب آماده",
                                            onClick = { activeTab = StudioMainTab.TEMPLATES }
                                        )
                                    }
                                }
                            }

                            studioCategoryGroups.forEach { group ->
                                item(key = "header_${group.title}") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(20.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(MoalemYarColors.Gold)
                                        )
                                        Column {
                                            Text(
                                                text = group.title,
                                                color = MoalemYarColors.GoldLight,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.5.sp
                                            )
                                            Text(
                                                text = group.subtitle,
                                                color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                                                fontSize = 10.5.sp
                                            )
                                        }
                                    }
                                }

                                val pairs = group.categories.chunked(2)
                                items(pairs, key = { it.joinToString("_") { c -> c.code } }) { rowCats ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowCats.forEach { cat ->
                                            StudioCategoryGridCard(
                                                category = cat,
                                                accent = group.accent,
                                                templateCount = templateCountsByCategory[cat] ?: 0,
                                                onClick = { showTemplateSelector = cat },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowCats.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    StudioMainTab.LIBRARY -> {
                        ModernSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "جستجو در عنوان یا درس پروژه...",
                            modifier = Modifier.fillMaxWidth()
                        )

                        // نوار فیلتر مدرن بدون اسکرول افقی
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioFilterDropdownTrigger(
                                label = selectedCategoryFilter?.persianTitle ?: "همه دسته‌ها",
                                isActive = selectedCategoryFilter != null,
                                onClick = { showProjectCategorySheet = true },
                                modifier = Modifier.weight(1f)
                            )

                            Box(modifier = Modifier.weight(0.85f)) {
                                val statusLabel = when (statusFilter) {
                                    "completed" -> "تکمیل‌شده"
                                    "draft" -> "پیش‌نویس"
                                    else -> "همه وضعیت‌ها"
                                }
                                StudioFilterDropdownTrigger(
                                    label = statusLabel,
                                    isActive = statusFilter != null,
                                    icon = Icons.Default.Tune,
                                    onClick = { statusMenuExpanded = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                DropdownMenu(
                                    expanded = statusMenuExpanded,
                                    onDismissRequest = { statusMenuExpanded = false },
                                    containerColor = MoalemYarColors.ForestDeep
                                ) {
                                    listOf(null to "همه وضعیت‌ها", "draft" to "پیش‌نویس", "completed" to "تکمیل‌شده").forEach { (key, lbl) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    lbl,
                                                    color = if (statusFilter == key) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                                    fontWeight = if (statusFilter == key) FontWeight.ExtraBold else FontWeight.Normal
                                                )
                                            },
                                            onClick = { statusFilter = key; statusMenuExpanded = false }
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (favoritesOnly) MoalemYarColors.Gold else MoalemYarColors.ForestDeep.copy(alpha = 0.85f),
                                border = BorderStroke(0.9.dp, if (favoritesOnly) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { favoritesOnly = !favoritesOnly }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (favoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "فقط نشان‌شده‌ها",
                                        tint = if (favoritesOnly) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        // تعداد پروژه‌ها و مرتب‌سازی بدون اسکرول افقی
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${projects.size.toPersianDigits()} پروژه نمایش داده می‌شود",
                                color = MoalemYarColors.Ivory.copy(alpha = 0.82f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Box {
                                val sortLabel = when (projectSortBy) {
                                    "created_desc" -> "جدیدترین ساخت"
                                    "title_asc" -> "عنوان (الف-ی)"
                                    else -> "جدیدترین ویرایش"
                                }
                                StudioFilterDropdownTrigger(
                                    label = sortLabel,
                                    isActive = projectSortBy != "updated_desc",
                                    icon = Icons.Default.SwapVert,
                                    onClick = { sortMenuExpanded = true },
                                    modifier = Modifier.width(168.dp)
                                )
                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false },
                                    containerColor = MoalemYarColors.ForestDeep
                                ) {
                                    listOf(
                                        "updated_desc" to "جدیدترین ویرایش",
                                        "created_desc" to "جدیدترین ساخت",
                                        "title_asc" to "عنوان (الف-ی)"
                                    ).forEach { (key, lbl) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    lbl,
                                                    color = if (projectSortBy == key) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                                    fontWeight = if (projectSortBy == key) FontWeight.ExtraBold else FontWeight.Normal
                                                )
                                            },
                                            onClick = { projectSortBy = key; sortMenuExpanded = false }
                                        )
                                    }
                                }
                            }
                        }

                        if (projects.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                StudioEmptyState(
                                    icon = Icons.Default.FolderCopy,
                                    title = if (allProjectsCount == 0) "هنوز پروژه‌ای نساخته‌اید" else "موردی با این فیلتر یافت نشد",
                                    subtitle = if (allProjectsCount == 0) "از تب «ساخت» نوع محتوای آموزشی خود را انتخاب کنید یا از قالب‌های آماده شروع کنید."
                                    else "عبارت جستجو یا فیلترهای انتخاب‌شده را تغییر دهید.",
                                    actionLabel = if (allProjectsCount == 0) "رفتن به مرکز ساخت" else "پاک کردن فیلترها",
                                    onAction = {
                                        if (allProjectsCount == 0) {
                                            activeTab = StudioMainTab.CREATE
                                        } else {
                                            selectedCategoryFilter = null
                                            statusFilter = null
                                            favoritesOnly = false
                                            searchQuery = ""
                                            projectSortBy = "updated_desc"
                                        }
                                    }
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 18.dp)
                            ) {
                                items(projects, key = { it.id }) { proj ->
                                    StudioProjectModernCard(
                                        project = proj,
                                        onToggleFavorite = {
                                            studioRepo.toggleFavorite(proj.id)
                                            dataVersion++
                                        },
                                        onEdit = { editingProjectId = proj.id },
                                        onStudy = if (proj.editorKind == StudioEditorKind.FLASHCARD) {
                                            { studyFlashcardProjectId = proj.id }
                                        } else null,
                                        onPreviewPdf = { previewProjectId = proj.id },
                                        onRename = { pendingRenameProject = proj },
                                        onDuplicate = {
                                            studioRepo.duplicateProject(proj.id)
                                            dataVersion++
                                            feedbackIsError = false
                                            feedbackMessage = "کپی از پروژه ساخته شد."
                                        },
                                        onDelete = { pendingDeleteProjectId = proj.id }
                                    )
                                }
                            }
                        }
                    }

                    StudioMainTab.TEMPLATES -> {
                        ModernSearchField(
                            value = templateSearchQuery,
                            onValueChange = { templateSearchQuery = it },
                            placeholder = "جستجو در قالب‌های آماده یا شخصی...",
                            modifier = Modifier.fillMaxWidth()
                        )

                        // فیلتر منبع قالب‌ها (۳ گزینه کوتاه و کاملاً خوانا)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MoalemYarColors.ForestDeep.copy(alpha = 0.88f),
                            border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val builtInCount = templates.count { it.isBuiltIn }
                                val customCount = templates.count { !it.isBuiltIn }
                                val tabs = listOf(
                                    Triple(0, "همه", templates.size),
                                    Triple(1, "پیش‌فرض", builtInCount),
                                    Triple(2, "شخصی", customCount)
                                )
                                tabs.forEach { (idx, label, count) ->
                                    val selected = templateSourceFilter == idx
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MoalemYarColors.Gold else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable { templateSourceFilter = idx }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$label (${count.toPersianDigits()})",
                                                color = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // انتخاب دسته‌بندی + فیلتر پایه و درس (بدون اسکرول افقی)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioFilterDropdownTrigger(
                                label = templateCategoryFilter?.persianTitle ?: "همه دسته‌ها",
                                isActive = templateCategoryFilter != null,
                                onClick = { showTemplateCategorySheet = true },
                                modifier = Modifier.weight(1f)
                            )
                            val gradeSubLabel = buildList {
                                templateGradeFilter?.let { g ->
                                    add(if (g in setOf("اول", "دوم", "سوم", "چهارم", "پنجم", "ششم")) "پایه $g" else g)
                                }
                                templateSubjectFilter?.let { add(it) }
                            }.joinToString(" • ").ifBlank { "پایه و درس" }
                            StudioFilterDropdownTrigger(
                                label = gradeSubLabel,
                                isActive = templateGradeFilter != null || templateSubjectFilter != null,
                                icon = Icons.Default.School,
                                onClick = { showGradeSubjectSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // نوار تعداد و مرتب‌سازی + نوار دکمه‌های ساخت / وارد کردن قالب شخصی
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${filteredTemplates.size.toPersianDigits()} قالب",
                                color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Box {
                                val tplSortLabel = when (templateSortBy) {
                                    "updated_desc" -> "مرتب‌سازی: جدیدترین"
                                    "title_asc" -> "مرتب‌سازی: الف - ی"
                                    else -> "مرتب‌سازی"
                                }
                                OutlinedButton(
                                    onClick = { templateSortMenuExpanded = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (templateSortBy != "default") MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.4f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = tplSortLabel,
                                        fontSize = 11.sp,
                                        color = MoalemYarColors.GoldLight,
                                        fontWeight = if (templateSortBy != "default") FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                                DropdownMenu(
                                    expanded = templateSortMenuExpanded,
                                    onDismissRequest = { templateSortMenuExpanded = false },
                                    containerColor = MoalemYarColors.ForestDeep
                                ) {
                                    listOf(
                                        "default" to "پیش‌فرض",
                                        "updated_desc" to "جدیدترین",
                                        "title_asc" to "حروف الفبا (الف - ی)"
                                    ).forEach { (key, label) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = label,
                                                    color = if (templateSortBy == key) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                                    fontWeight = if (templateSortBy == key) FontWeight.ExtraBold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                templateSortBy = key
                                                templateSortMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { importTemplateLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.65f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("وارد کردن", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Button(
                                onClick = { showCreateCustomTemplateDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MoalemYarColors.Gold,
                                    contentColor = MoalemYarColors.ForestDeep
                                ),
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("قالب جدید", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            }
                        }

                        if (filteredTemplates.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                StudioEmptyState(
                                    icon = Icons.Default.Style,
                                    title = "قالبی با این مشخصات یافت نشد",
                                    subtitle = if (templateSourceFilter == 2) "هنوز قالب شخصی نساخته‌اید. با دکمه «قالب شخصی جدید» می‌توانید قالب اختصاصی خود را بسازید."
                                    else "فیلترهای جستجو، دسته‌بندی یا پایه و درس را تغییر دهید.",
                                    actionLabel = if (templateSourceFilter == 2) "ساخت قالب شخصی" else "نمایش همه قالب‌ها",
                                    onAction = {
                                        if (templateSourceFilter == 2) {
                                            showCreateCustomTemplateDialog = true
                                        } else {
                                            templateSearchQuery = ""
                                            templateSourceFilter = 0
                                            templateCategoryFilter = null
                                            templateGradeFilter = null
                                            templateSubjectFilter = null
                                        }
                                    }
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 18.dp)
                            ) {
                                items(filteredTemplates, key = { it.id }) { tpl ->
                                    StudioTemplateModernCard(
                                        template = tpl,
                                        onPreview = { previewTemplate = tpl },
                                        onUse = {
                                            val newId = studioRepo.createProjectFromTemplate(
                                                template = tpl,
                                                activeClass = activeClass,
                                                teacherName = teacherNamePref,
                                                schoolName = schoolNamePref,
                                                todayShamsi = todayShamsi
                                            )
                                            editingProjectId = newId
                                        },
                                        onEdit = if (!tpl.isBuiltIn) {
                                            { editingTemplateId = tpl.id }
                                        } else null,
                                        onEditMetadata = if (!tpl.isBuiltIn) {
                                            { pendingEditTemplateMetadata = tpl }
                                        } else null,
                                        onDuplicate = {
                                            studioRepo.duplicateTemplate(tpl.id)
                                            dataVersion++
                                            templateSourceFilter = 2
                                            feedbackIsError = false
                                            feedbackMessage = "کپی شخصی از قالب «${tpl.title}» ساخته شد."
                                        },
                                        onExportJson = {
                                            pendingExportTemplate = tpl
                                            val safeName = StudioPdfExporter.sanitizeFileName(tpl.title, "studio_template")
                                            exportTemplateLauncher.launch("$safeName.json")
                                        },
                                        onDelete = if (!tpl.isBuiltIn) {
                                            { pendingDeleteTemplate = tpl }
                                        } else null
                                    )
                                }
                            }
                        }
                    }

                    StudioMainTab.ASSETS -> {
                        // خلاصه منابع بارگذاری‌شده
                        val imageCount = assets.count { it.assetType != "pdf_reference" }
                        val pdfCount = assets.count { it.assetType == "pdf_reference" }
                        val totalBytes = assets.sumOf { it.sizeBytes }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MoalemYarColors.ForestDeep.copy(alpha = 0.88f),
                            border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudioSummaryStat(value = imageCount.toPersianDigits(), label = "تصویر")
                                Box(modifier = Modifier.width(1.dp).height(26.dp).background(MoalemYarColors.Gold.copy(alpha = 0.3f)))
                                StudioSummaryStat(value = pdfCount.toPersianDigits(), label = "PDF مرجع")
                                Box(modifier = Modifier.width(1.dp).height(26.dp).background(MoalemYarColors.Gold.copy(alpha = 0.3f)))
                                StudioSummaryStat(
                                    value = StudioAssetsManager.formatAssetSizePersian(totalBytes),
                                    label = "حجم کل"
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("افزودن تصویر", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Button(
                                onClick = { pdfReferencePickerLauncher.launch(arrayOf("application/pdf")) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("افزودن PDF", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        if (assets.isNotEmpty()) {
                            ModernSearchField(
                                value = assetSearchQuery,
                                onValueChange = { assetSearchQuery = it },
                                placeholder = "جستجو در نام فایل...",
                                modifier = Modifier.fillMaxWidth()
                            )

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MoalemYarColors.ForestDeep.copy(alpha = 0.88f),
                                border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        Triple(0, "همه", assets.size),
                                        Triple(1, "تصاویر", imageCount),
                                        Triple(2, "PDF مرجع", pdfCount)
                                    ).forEach { (idx, label, count) ->
                                        val selected = assetTypeFilter == idx
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) MoalemYarColors.Gold else Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clickable { assetTypeFilter = idx }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "$label (${count.toPersianDigits()})",
                                                    color = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredAssets.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                StudioEmptyState(
                                    icon = Icons.Default.PermMedia,
                                    title = if (assets.isEmpty()) "فایلی در حافظه استودیو نیست" else "فایلی با این فیلتر یافت نشد",
                                    subtitle = if (assets.isEmpty()) "تصاویر آموزشی و فایل‌های PDF مرجع را اضافه کنید تا در کاربرگ‌ها، فلش‌کارت‌ها، پوسترها یا به عنوان پس‌زمینه و سربرگ اختصاصی چاپ استفاده شوند."
                                    else "عبارت جستجو یا نوع فایل انتخاب‌شده را تغییر دهید.",
                                    actionLabel = if (assets.isNotEmpty()) "نمایش همه فایل‌ها" else null,
                                    onAction = if (assets.isNotEmpty()) {
                                        {
                                            assetSearchQuery = ""
                                            assetTypeFilter = 0
                                        }
                                    } else null
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 18.dp)
                            ) {
                                items(filteredAssets, key = { it.id }) { asset ->
                                    val isPdf = asset.assetType == "pdf_reference"
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (isPdf) {
                                                    runCatching {
                                                        StudioAssetsManager.openReferencePdf(context, asset)
                                                    }.onFailure {
                                                        feedbackIsError = true
                                                        feedbackMessage = it.message ?: "خطا در باز کردن فایل PDF."
                                                    }
                                                } else {
                                                    previewAsset = asset
                                                }
                                            },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                StudioAssetThumbnail(asset = asset, isPdf = isPdf)
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        asset.displayName,
                                                        color = MoalemYarColors.ForestDeep,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val meta = buildString {
                                                        append(if (isPdf) "سند PDF مرجع" else "تصویر")
                                                        append(" • ")
                                                        append(StudioAssetsManager.formatAssetSizePersian(asset.sizeBytes))
                                                        if (!isPdf && asset.widthPx > 0 && asset.heightPx > 0) {
                                                            append(" • ${asset.widthPx.toPersianDigits()}×${asset.heightPx.toPersianDigits()}")
                                                        }
                                                    }
                                                    Text(
                                                        text = meta,
                                                        color = MoalemYarColors.MutedInk,
                                                        fontSize = 10.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { pendingDeleteAsset = asset }
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "حذف فایل", tint = Color(0xFF9E2A2B), modifier = Modifier.size(20.dp))
                                                }
                                            }
                                            if (isPdf) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Button(
                                                        onClick = {
                                                            runCatching {
                                                                StudioAssetsManager.openReferencePdf(context, asset)
                                                            }.onFailure {
                                                                feedbackIsError = true
                                                                feedbackMessage = it.message ?: "خطا در باز کردن فایل PDF."
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = MoalemYarColors.Emerald,
                                                            contentColor = MoalemYarColors.GoldLight
                                                        ),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                    ) {
                                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("باز کردن PDF", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            runCatching {
                                                                StudioAssetsManager.shareReferencePdf(context, asset)
                                                            }.onFailure {
                                                                feedbackIsError = true
                                                                feedbackMessage = it.message ?: "خطا در اشتراک‌گذاری PDF."
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(0.9.dp, MoalemYarColors.Emerald.copy(alpha = 0.45f)),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                    ) {
                                                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("اشتراک‌گذاری", color = MoalemYarColors.Emerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProjectCategorySheet) {
        StudioCategoryPickerSheet(
            selected = selectedCategoryFilter,
            onSelect = { selectedCategoryFilter = it },
            onDismiss = { showProjectCategorySheet = false }
        )
    }

    if (showTemplateCategorySheet) {
        StudioCategoryPickerSheet(
            selected = templateCategoryFilter,
            onSelect = { templateCategoryFilter = it },
            onDismiss = { showTemplateCategorySheet = false }
        )
    }

    if (showGradeSubjectSheet) {
        StudioGradeSubjectFilterSheet(
            availableGrades = availableTemplateGrades,
            availableSubjects = availableTemplateSubjects,
            selectedGrade = templateGradeFilter,
            selectedSubject = templateSubjectFilter,
            onSelectGrade = { templateGradeFilter = it },
            onSelectSubject = { templateSubjectFilter = it },
            onDismiss = { showGradeSubjectSheet = false }
        )
    }

    previewTemplate?.let { tpl ->
        StudioTemplatePreviewDialog(
            template = tpl,
            onDismiss = { previewTemplate = null },
            onUseTemplate = {
                previewTemplate = null
                val newId = studioRepo.createProjectFromTemplate(
                    template = tpl,
                    activeClass = activeClass,
                    teacherName = teacherNamePref,
                    schoolName = schoolNamePref,
                    todayShamsi = todayShamsi
                )
                editingProjectId = newId
            }
        )
    }

    pendingEditTemplateMetadata?.let { tpl ->
        StudioEditTemplateMetadataDialog(
            template = tpl,
            onDismiss = { pendingEditTemplateMetadata = null },
            onSave = { newTitle, newDesc, newGrade, newSubject ->
                runCatching {
                    studioRepo.updateTemplate(
                        templateId = tpl.id,
                        newTitle = newTitle,
                        newDescription = newDesc,
                        newGradeHint = newGrade,
                        newSubjectHint = newSubject,
                        newMetadata = tpl.metadata.copy(title = newTitle, grade = newGrade, subject = newSubject)
                    )
                }.onSuccess {
                    pendingEditTemplateMetadata = null
                    dataVersion++
                    feedbackIsError = false
                    feedbackMessage = "مشخصات قالب «$newTitle» به‌روزرسانی شد."
                }.onFailure {
                    feedbackIsError = true
                    feedbackMessage = it.message ?: "خطا در ویرایش مشخصات قالب."
                }
            }
        )
    }

    if (showCreateCustomTemplateDialog) {
        StudioCreateCustomTemplateDialog(
            projects = allProjects,
            onDismiss = { showCreateCustomTemplateDialog = false },
            onCreateFromScratch = { title, desc, cat, grade, subject ->
                showCreateCustomTemplateDialog = false
                runCatching {
                    studioRepo.createCustomTemplate(title, desc, cat, grade, subject)
                }.onSuccess {
                    dataVersion++
                    templateSourceFilter = 2
                    feedbackIsError = false
                    feedbackMessage = "قالب شخصی «$title» ایجاد و ذخیره شد."
                }.onFailure {
                    feedbackIsError = true
                    feedbackMessage = it.message ?: "خطا در ایجاد قالب."
                }
            },
            onCreateFromProject = { src, title, desc ->
                showCreateCustomTemplateDialog = false
                runCatching {
                    studioRepo.saveProjectAsTemplate(src, title, desc)
                }.onSuccess {
                    dataVersion++
                    templateSourceFilter = 2
                    feedbackIsError = false
                    feedbackMessage = "قالب شخصی «$title» از روی پروژه شما ذخیره شد."
                }.onFailure {
                    feedbackIsError = true
                    feedbackMessage = it.message ?: "خطا در ذخیره قالب."
                }
            }
        )
    }

    val categoryForNew = showTemplateSelector
    if (categoryForNew != null) {
        val catTemplates = templates.filter { it.category == categoryForNew }
        AlertDialog(
            onDismissRequest = { showTemplateSelector = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(studioCategoryIcon(categoryForNew), contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(22.dp))
                    Text("ساخت ${categoryForNew.persianTitle}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())
                ) {
                    Text(categoryForNew.shortDescription, fontSize = 12.sp, color = MoalemYarColors.Ivory.copy(alpha = 0.85f))
                    Button(
                        onClick = {
                            val newId = studioRepo.saveProject(
                                StudioProjectRecord(
                                    title = "${categoryForNew.persianTitle} جدید",
                                    category = categoryForNew,
                                    editorKind = categoryForNew.defaultEditorKind,
                                    metadata = StudioDocumentMetadata(
                                        title = "${categoryForNew.persianTitle} جدید",
                                        classId = activeClass?.id,
                                        className = activeClass?.title.orEmpty(),
                                        grade = activeClass?.grade.orEmpty(),
                                        teacherName = teacherNamePref,
                                        schoolName = schoolNamePref,
                                        dateShamsi = todayShamsi
                                    )
                                )
                            )
                            showTemplateSelector = null
                            editingProjectId = newId
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("شروع با برگه خالی", fontWeight = FontWeight.ExtraBold)
                    }

                    if (catTemplates.isNotEmpty()) {
                        Text(
                            "یا انتخاب از قالب‌های آماده (${catTemplates.size.toPersianDigits()}):",
                            fontSize = 11.5.sp,
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        catTemplates.forEach { tpl ->
                            val accent = studioEditorAccent(tpl.editorKind)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MoalemYarColors.Forest.copy(alpha = 0.72f),
                                border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    val newId = studioRepo.createProjectFromTemplate(
                                        template = tpl,
                                        activeClass = activeClass,
                                        teacherName = teacherNamePref,
                                        schoolName = schoolNamePref,
                                        todayShamsi = todayShamsi
                                    )
                                    showTemplateSelector = null
                                    editingProjectId = newId
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StudioTemplateMiniPreview(template = tpl, accent = accent)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            tpl.title,
                                            color = MoalemYarColors.Ivory,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            tpl.pageSettings.visualTheme.persianLabel,
                                            color = MoalemYarColors.GoldLight.copy(alpha = 0.85f),
                                            fontSize = 9.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                    IconButton(onClick = { previewTemplate = tpl }) {
                                        Icon(
                                            Icons.Default.Visibility,
                                            contentDescription = "پیش‌نمایش قالب",
                                            tint = MoalemYarColors.GoldLight
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTemplateSelector = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    val deleteId = pendingDeleteProjectId
    if (deleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteProjectId = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("تأیید حذف پروژه", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف این پروژه مطمئن هستید؟ فایل‌های پیوست مرتبط نیز پاک خواهند شد.") },
            confirmButton = {
                Button(
                    onClick = {
                        studioRepo.deleteProject(deleteId)
                        pendingDeleteProjectId = null
                        dataVersion++
                        feedbackIsError = false
                        feedbackMessage = "پروژه با موفقیت حذف شد."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E2A2B), contentColor = Color.White)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProjectId = null }) { Text("انصراف", color = MoalemYarColors.Ivory) }
            }
        )
    }

    val renameProj = pendingRenameProject
    if (renameProj != null) {
        var newTitleText by remember(renameProj.id) { mutableStateOf(renameProj.title) }
        AlertDialog(
            onDismissRequest = { pendingRenameProject = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("تغییر نام پروژه", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newTitleText,
                    onValueChange = { newTitleText = it },
                    singleLine = true,
                    label = { Text("عنوان جدید پروژه") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MoalemYarColors.Gold,
                        unfocusedBorderColor = MoalemYarColors.Gold.copy(alpha = 0.45f),
                        focusedTextColor = MoalemYarColors.Ivory,
                        unfocusedTextColor = MoalemYarColors.Ivory,
                        focusedLabelColor = MoalemYarColors.GoldLight,
                        unfocusedLabelColor = MoalemYarColors.Ivory.copy(alpha = 0.7f),
                        cursorColor = MoalemYarColors.GoldLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newTitleText.isNotBlank(),
                    onClick = {
                        runCatching {
                            studioRepo.renameAndMoveCategory(renameProj.id, newTitleText.trim(), renameProj.category)
                        }.onSuccess {
                            pendingRenameProject = null
                            dataVersion++
                            feedbackIsError = false
                            feedbackMessage = "نام پروژه با موفقیت به‌روزرسانی شد."
                        }.onFailure {
                            feedbackIsError = true
                            feedbackMessage = it.message ?: "خطا در تغییر نام پروژه."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRenameProject = null }) { Text("انصراف", color = MoalemYarColors.Ivory) }
            }
        )
    }

    previewAsset?.let { asset ->
        StudioAssetImagePreviewDialog(
            asset = asset,
            onDismiss = { previewAsset = null }
        )
    }

    val deleteAsset = pendingDeleteAsset
    if (deleteAsset != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteAsset = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("تأیید حذف فایل", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف «${deleteAsset.displayName}» مطمئن هستید؟ در صورت استفاده در پروژه یا قالب، فایل حفظ خواهد شد.") },
            confirmButton = {
                Button(
                    onClick = {
                        val deleted = StudioAssetsManager.deleteAssetIfUnreferenced(context, deleteAsset.id)
                        pendingDeleteAsset = null
                        dataVersion++
                        if (deleted) {
                            feedbackIsError = false
                            feedbackMessage = "فایل «${deleteAsset.displayName}» با موفقیت حذف شد."
                        } else {
                            feedbackIsError = true
                            feedbackMessage = "این فایل در یکی از پروژه‌ها یا قالب‌ها استفاده شده و قابل حذف نیست."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E2A2B), contentColor = Color.White)
                ) { Text("حذف فایل") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAsset = null }) { Text("انصراف", color = MoalemYarColors.Ivory) }
            }
        )
    }

    val deleteTpl = pendingDeleteTemplate
    if (deleteTpl != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteTemplate = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("حذف قالب شخصی", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف قالب «${deleteTpl.title}» مطمئن هستید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        studioRepo.deleteTemplate(deleteTpl.id)
                        pendingDeleteTemplate = null
                        dataVersion++
                        feedbackIsError = false
                        feedbackMessage = "قالب شخصی حذف شد."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E2A2B), contentColor = Color.White)
                ) { Text("حذف قالب") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTemplate = null }) { Text("انصراف", color = MoalemYarColors.Ivory) }
            }
        )
    }
}

@Composable
private fun StudioSummaryStat(
    value: String,
    label: String,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = if (onClick != null) {
            Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 4.dp)
        } else {
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            color = MoalemYarColors.GoldLight,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
            fontSize = 10.5.sp
        )
    }
}
