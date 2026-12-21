package ir.moalemyar.app.ui.studio

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.StudioAssetsManager
import ir.moalemyar.app.data.local.StudioContentCategory
import ir.moalemyar.app.data.local.StudioEditorKind
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioRepository
import ir.moalemyar.app.data.local.StudioTemplateRecord
import ir.moalemyar.app.ui.home.ModernFilterChipRow
import ir.moalemyar.app.ui.home.ModernSearchField
import ir.moalemyar.app.ui.home.ModernSubSegmentedToggle
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
fun StudioWorkspaceScreen(
    selectedClassId: Long?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val studioRepo = remember { StudioRepository(context) }
    var dataVersion by remember { mutableIntStateOf(0) }

    var activeMainTab by remember { mutableIntStateOf(0) } // 0=مرکز محتوا, 1=کتابخانه پروژه‌ها, 2=قالب‌ها, 3=منابع و تصاویر
    var selectedCategoryFilter by remember { mutableStateOf<StudioContentCategory?>(null) }
    var statusFilter by remember { mutableStateOf<String?>(null) } // null | "draft" | "completed"
    var favoritesOnly by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Navigation states inside Studio
    var editingProjectId by remember { mutableStateOf<Long?>(null) }
    var previewProjectId by remember { mutableStateOf<Long?>(null) }
    var studyFlashcardProjectId by remember { mutableStateOf<Long?>(null) }

    // Dialogs
    var showTemplateSelector by remember { mutableStateOf<StudioContentCategory?>(null) }
    var pendingDeleteProjectId by remember { mutableStateOf<Long?>(null) }
    var pendingRenameProject by remember { mutableStateOf<StudioProjectRecord?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val projects = remember(dataVersion, selectedCategoryFilter, statusFilter, favoritesOnly, searchQuery) {
        studioRepo.getProjects(
            category = selectedCategoryFilter,
            statusFilter = statusFilter,
            favoritesOnly = favoritesOnly,
            searchQuery = searchQuery
        )
    }

    val templates = remember(dataVersion) {
        studioRepo.getTemplates()
    }

    val assets = remember(dataVersion) {
        StudioAssetsManager.getAllAssets(context)
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                StudioAssetsManager.importImageFromUri(context, uri)
            }.onSuccess {
                dataVersion++
                feedbackMessage = "تصویر با موفقیت در استودیو ذخیره شد."
            }.onFailure {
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
                feedbackMessage = "سند PDF مرجع با موفقیت پیوست شد."
            }.onFailure {
                feedbackMessage = it.message ?: "خطا در ورود PDF مرجع."
            }
        }
    }

    BackHandler(enabled = true) {
        when {
            editingProjectId != null -> editingProjectId = null
            previewProjectId != null -> previewProjectId = null
            studyFlashcardProjectId != null -> studyFlashcardProjectId = null
            activeMainTab != 0 -> activeMainTab = 0
            else -> onClose()
        }
    }

    // اگر در حال ویرایش پروژه‌ایم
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
                onPreview = { previewProjectId = proj.id }
            )
            return
        }
    }

    // اگر در حال پیش‌نمایش یا خروجی PDF پروژه‌ایم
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

    // اگر در حال مطالعه فلش‌کارت آفلاین هستیم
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MoalemYarGradients.background)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // هدر استودیو
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "استودیو تولید محتوای آموزشی",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Text(
                    text = "کاربرگ، تمرین، فلش‌کارت، پوستر و جداول • کاملاً آفلاین",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
            Button(
                onClick = onClose,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Forest, contentColor = MoalemYarColors.GoldLight),
                modifier = Modifier.heightIn(min = 48.dp).testTag("studio_close_btn")
            ) {
                Text("بازگشت به خانه", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // تب‌های اصلی استودیو
        ModernSubSegmentedToggle(
            options = listOf("مرکز ساخت (۱۶ دسته)", "کتابخانه من (${projects.size.toPersianDigits()})", "قالب‌ها (${templates.size.toPersianDigits()})", "دارایی‌ها و فایل‌ها (${assets.size.toPersianDigits()})"),
            selectedIndex = activeMainTab,
            onSelect = { activeMainTab = it }
        )

        feedbackMessage?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MoalemYarColors.Emerald)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                Text(text = msg.toPersianDigits(), color = MoalemYarColors.OnDark, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { feedbackMessage = null }) { Text("بستن", color = MoalemYarColors.GoldLight) }
            }
        }

        when (activeMainTab) {
            0 -> {
                // مرکز محتوا و دسته‌بندی‌های ۱۶گانه
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "نوع محتوای مورد نظر خود را انتخاب کنید تا ابزار اختصاصی آن باز شود:",
                            color = MoalemYarColors.Ivory,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    items(StudioContentCategory.entries) { cat ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_cat_${cat.code}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        // باز کردن دیالوگ انتخاب قالب یا ساخت مستقیم پروژه جدید
                                        showTemplateSelector = cat
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MoalemYarColors.Emerald)
                                        .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (cat.defaultEditorKind) {
                                            StudioEditorKind.MATH -> Icons.Default.AutoAwesome
                                            StudioEditorKind.FLASHCARD -> Icons.Default.Bookmark
                                            StudioEditorKind.POSTER -> Icons.Default.Image
                                            StudioEditorKind.TABLE -> Icons.Default.FolderOpen
                                            else -> Icons.Default.Edit
                                        },
                                        contentDescription = null,
                                        tint = MoalemYarColors.GoldLight,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = cat.persianTitle,
                                        color = MoalemYarColors.ForestDeep,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = cat.shortDescription,
                                        color = MoalemYarColors.MutedInk,
                                        fontSize = 11.sp
                                    )
                                }
                                Button(
                                    onClick = { showTemplateSelector = cat },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 44.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("ساخت", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // کتابخانه پروژه‌های ذخیره‌شده
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModernSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "جستجو در پروژه‌ها...",
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { favoritesOnly = !favoritesOnly },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (favoritesOnly) MoalemYarColors.Gold else Color.Transparent,
                                contentColor = if (favoritesOnly) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight
                            ),
                            modifier = Modifier.heightIn(min = 52.dp)
                        ) {
                            Icon(
                                imageVector = if (favoritesOnly) Icons.Default.Star else Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("نشان‌شده", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            val picked = selectedCategoryFilter == null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                    .clickable { selectedCategoryFilter = null }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("همه دسته‌ها", color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        items(StudioContentCategory.entries) { cat ->
                            val picked = selectedCategoryFilter == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                    .clickable { selectedCategoryFilter = cat }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cat.persianTitle, color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (projects.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "هیچ محتوایی با این مشخصات در استودیو یافت نشد.",
                                color = MoalemYarColors.Ivory,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(projects, key = { it.id }) { proj ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        studioRepo.toggleFavorite(proj.id)
                                                        dataVersion++
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (proj.isFavorite) Icons.Default.Star else Icons.Default.BookmarkBorder,
                                                        contentDescription = null,
                                                        tint = if (proj.isFavorite) MoalemYarColors.GoldDeep else MoalemYarColors.MutedInk,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Text(
                                                    text = proj.title,
                                                    color = MoalemYarColors.ForestDeep,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (proj.status == "completed") MoalemYarColors.Emerald else MoalemYarColors.Gold)
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = if (proj.status == "completed") "تکمیل‌شده" else "پیش‌نویس",
                                                    color = if (proj.status == "completed") MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        val metaStr = listOfNotNull(
                                            proj.category.persianTitle,
                                            proj.metadata.subject.ifBlank { null },
                                            proj.metadata.grade.ifBlank { null },
                                            proj.metadata.className.ifBlank { null }
                                        ).joinToString(" • ")
                                        if (metaStr.isNotBlank()) {
                                            Text(metaStr, color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                                        }

                                        // اگر مجموعه فلش‌کارت است، دکمه مطالعه آفلاین اضافه شود
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Button(
                                                onClick = { editingProjectId = proj.id },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("ویرایش محتوا", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }

                                            if (proj.editorKind == StudioEditorKind.FLASHCARD) {
                                                OutlinedButton(
                                                    onClick = { studyFlashcardProjectId = proj.id },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                                    modifier = Modifier.heightIn(min = 46.dp)
                                                ) {
                                                    Icon(Icons.Default.Star, contentDescription = null, tint = MoalemYarColors.GoldDeep, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.size(4.dp))
                                                    Text("مطالعه", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                                                }
                                            }

                                            OutlinedButton(
                                                onClick = { previewProjectId = proj.id },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                                modifier = Modifier.heightIn(min = 46.dp)
                                            ) {
                                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("PDF و چاپ", color = MoalemYarColors.Emerald, fontSize = 11.sp)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    studioRepo.duplicateProject(proj.id)
                                                    dataVersion++
                                                    feedbackMessage = "کپی از پروژه ساخته شد."
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                                modifier = Modifier.heightIn(min = 46.dp)
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "کپی", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                            }

                                            OutlinedButton(
                                                onClick = { pendingDeleteProjectId = proj.id },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                                modifier = Modifier.heightIn(min = 46.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // تب قالب‌ها (Built-in + Custom Templates)
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Text(
                            text = "قالب‌های آماده استاندارد برای شروع سریع یا ذخیره نمونه‌های شخصی:",
                            color = MoalemYarColors.Ivory,
                            fontSize = 12.sp
                        )
                    }

                    items(templates, key = { it.id }) { tpl ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tpl.title,
                                        color = MoalemYarColors.ForestDeep,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (tpl.isBuiltIn) MoalemYarColors.Emerald else MoalemYarColors.Gold)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (tpl.isBuiltIn) "پیش‌فرض" else "قالب من",
                                            color = if (tpl.isBuiltIn) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (tpl.description.isNotBlank()) {
                                    Text(tpl.description, color = MoalemYarColors.Ink, fontSize = 11.5.sp)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val newId = studioRepo.createProjectFromTemplate(tpl)
                                            editingProjectId = newId
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 46.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("ساخت پروژه از این قالب", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    if (!tpl.isBuiltIn) {
                                        OutlinedButton(
                                            onClick = {
                                                studioRepo.deleteTemplate(tpl.id)
                                                dataVersion++
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            modifier = Modifier.heightIn(min = 46.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // دارایی‌ها و فایل‌ها (تصاویر و PDFهای مرجع)
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("افزودن تصویر", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { pdfReferencePickerLauncher.launch(arrayOf("application/pdf")) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("افزودن سند PDF مرجع", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (assets.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "هیچ فایل یا تصویری در حافظه استودیو بارگذاری نشده است.",
                                color = MoalemYarColors.Ivory,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(assets, key = { it.id }) { asset ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MoalemYarColors.Emerald),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (asset.assetType == "pdf_reference") Icons.Default.PictureAsPdf else Icons.Default.Image,
                                                contentDescription = null,
                                                tint = MoalemYarColors.GoldLight,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(asset.displayName, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("حجم: ${(asset.sizeBytes / 1024).toPersianDigits()} کیلوبایت", color = MoalemYarColors.MutedInk, fontSize = 10.sp)
                                        }
                                        if (asset.assetType == "pdf_reference") {
                                            OutlinedButton(
                                                onClick = { StudioAssetsManager.openOrShareReferencePdf(context, asset) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier.heightIn(min = 40.dp)
                                            ) {
                                                Text("باز کردن", color = MoalemYarColors.Emerald, fontSize = 11.sp)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                StudioAssetsManager.deleteAssetIfUnreferenced(context, asset.id)
                                                dataVersion++
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier.heightIn(min = 40.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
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

    // دیالوگ انتخاب قالب هنگام ساخت محتوای جدید از مرکز
    val categoryForNew = showTemplateSelector
    if (categoryForNew != null) {
        AlertDialog(
            onDismissRequest = { showTemplateSelector = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("ساخت ${categoryForNew.persianTitle}", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("چگونه مایلید شروع کنید؟", fontSize = 12.sp)
                    Button(
                        onClick = {
                            val newId = studioRepo.saveProject(
                                StudioProjectRecord(
                                    title = "${categoryForNew.persianTitle} جدید",
                                    category = categoryForNew,
                                    editorKind = categoryForNew.defaultEditorKind
                                )
                            )
                            showTemplateSelector = null
                            editingProjectId = newId
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                    ) {
                        Text("ساخت برگه خالی جدید", fontWeight = FontWeight.Bold)
                    }

                    val catTemplates = templates.filter { it.category == categoryForNew }
                    if (catTemplates.isNotEmpty()) {
                        Text("یا استفاده از قالب‌های آماده:", fontSize = 11.5.sp, color = MoalemYarColors.GoldLight)
                        catTemplates.forEach { tpl ->
                            OutlinedButton(
                                onClick = {
                                    val newId = studioRepo.createProjectFromTemplate(tpl)
                                    showTemplateSelector = null
                                    editingProjectId = newId
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(tpl.title, color = MoalemYarColors.Ivory, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTemplateSelector = null }) { Text("انصراف", color = MoalemYarColors.Ivory) }
            }
        )
    }

    // تأیید حذف پروژه
    val deleteId = pendingDeleteProjectId
    if (deleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteProjectId = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("تأیید حذف", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف این پروژه مطمئن هستید؟ فایل‌های پیوست مرتبط نیز پاک خواهند شد.") },
            confirmButton = {
                Button(
                    onClick = {
                        studioRepo.deleteProject(deleteId)
                        pendingDeleteProjectId = null
                        dataVersion++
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
}
