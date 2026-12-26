package ir.moalemyar.app.ui.vault

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.vault.core.VaultAuthManager
import ir.moalemyar.app.vault.core.VaultBackupManager
import ir.moalemyar.app.vault.core.VaultCategory
import ir.moalemyar.app.vault.core.VaultDocument
import ir.moalemyar.app.vault.core.VaultFolder
import ir.moalemyar.app.vault.core.VaultPdfPrintAdapter
import ir.moalemyar.app.vault.core.VaultQuotaManager
import ir.moalemyar.app.vault.core.VaultRepository
import ir.moalemyar.app.vault.core.VaultSessionManager
import ir.moalemyar.app.vault.core.VaultSortOption
import ir.moalemyar.app.vault.core.VaultStorageSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class VaultViewTab { DOCUMENTS, FOLDERS, TRASH }

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun DocumentVaultScreen(
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val authManager = remember(context) { VaultAuthManager(context) }
    val repository = remember(context) { VaultRepository(context) }
    val backupManager = remember(context) { VaultBackupManager(context) }

    var isConfigured by remember { mutableStateOf(authManager.isConfigured()) }
    val isUnlocked by VaultSessionManager.isUnlocked.collectAsState()

    // فعال‌سازی FLAG_SECURE برای جلوگیری از ثبت تصویر در Recents و اسکرین‌شات در زمان باز بودن گاوصندوق
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // قفل خودکار با رفتن برنامه به پس‌زمینه و پاک‌سازی فایل‌های موقت
    DisposableEffect(lifecycleOwner, authManager) {
        val observer = LifecycleEventObserver { _, event ->
            val timeout = authManager.getAutoLockTimeout()
            when (event) {
                Lifecycle.Event.ON_STOP -> VaultSessionManager.onAppBackgrounded(context, timeout)
                Lifecycle.Event.ON_START -> VaultSessionManager.onAppForegrounded(context, timeout)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            VaultSessionManager.cleanupViewCache(context)
        }
    }

    // بررسی دوره‌ای انقضای عدم فعالیت
    LaunchedEffect(isUnlocked) {
        while (isUnlocked) {
            delay(15_000L)
            VaultSessionManager.checkInactivityTimeout(context, authManager.getAutoLockTimeout())
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { repository.cleanupEphemeralCaches() }
    }

    if (!isConfigured) {
        BackHandler { onClose() }
        VaultSetupScreen(
            authManager = authManager,
            onBack = onClose,
            onSetupCompleted = {
                isConfigured = authManager.isConfigured()
                VaultSessionManager.markUnlocked()
            }
        )
        return
    }

    if (!isUnlocked) {
        BackHandler { onClose() }
        VaultUnlockScreen(
            authManager = authManager,
            onBack = onClose,
            onUnlocked = { VaultSessionManager.markUnlocked() }
        )
        return
    }

    // حالت باز و احراز هویت‌شده گاوصندوق
    var refreshTick by remember { mutableIntStateOf(0) }
    var activeViewerDocId by remember { mutableStateOf<Long?>(null) }

    var currentTab by remember { mutableStateOf(VaultViewTab.DOCUMENTS) }
    var selectedCategory by remember { mutableStateOf<VaultCategory?>(null) }
    var showTrashOnly by remember { mutableStateOf(false) }
    var selectedFolderId by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(VaultSortOption.DATE_DESC) }
    var showCategoryFilterSheet by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    var snapshot by remember { mutableStateOf<VaultStorageSnapshot?>(null) }
    var categoryCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var allFolders by remember { mutableStateOf<List<VaultFolder>>(emptyList()) }
    var folders by remember { mutableStateOf<List<VaultFolder>>(emptyList()) }
    var documents by remember { mutableStateOf<List<VaultDocument>>(emptyList()) }
    var isLoadingData by remember { mutableStateOf(false) }
    var isBusyOperation by remember { mutableStateOf(false) }
    var busyMessage by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val multiSelectMode = selectedIds.isNotEmpty()

    var showAddSheet by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<VaultFolder?>(null) }
    var pendingDeleteFolder by remember { mutableStateOf<VaultFolder?>(null) }
    var editingDocument by remember { mutableStateOf<VaultDocument?>(null) }
    var detailsDocument by remember { mutableStateOf<VaultDocument?>(null) }
    var moveTargetIds by remember { mutableStateOf<List<Long>?>(null) }
    var pendingTrashIds by remember { mutableStateOf<List<Long>?>(null) }
    var pendingPermDeleteIds by remember { mutableStateOf<List<Long>?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var pendingImageUris by remember { mutableStateOf<List<Uri>?>(null) }
    var pendingPdfUris by remember { mutableStateOf<List<Uri>?>(null) }
    var pendingBackupPassphrase by remember { mutableStateOf<String?>(null) }

    fun activeFolder(): VaultFolder? = allFolders.firstOrNull { it.id == selectedFolderId }
    fun defaultImportCategory(): VaultCategory =
        activeFolder()?.let { VaultCategory.fromCode(it.categoryCode) } ?: selectedCategory ?: VaultCategory.OTHER

    fun notify(msg: String, isError: Boolean = false) {
        feedbackMessage = msg
        feedbackIsError = isError
    }

    LaunchedEffect(refreshTick, selectedCategory, showTrashOnly, selectedFolderId, searchQuery, sortOption, isUnlocked) {
        if (!isUnlocked) return@LaunchedEffect
        isLoadingData = true
        runCatching {
            withContext(Dispatchers.IO) {
                val snap = repository.getStorageSnapshot()
                val counts = repository.getCategoryCounts()
                val everyFolder = repository.getFolders(null)
                val visibleFolders = if (showTrashOnly || selectedCategory == null) everyFolder
                else everyFolder.filter { it.categoryCode == selectedCategory?.code }
                val docs = repository.getDocuments(
                    categoryCode = if (selectedFolderId != null) null else selectedCategory?.code,
                    folderId = selectedFolderId,
                    searchQuery = searchQuery,
                    sortOption = sortOption,
                    includeTrashedOnly = showTrashOnly
                )
                Triple(snap to counts, everyFolder to visibleFolders, docs)
            }
        }.onSuccess { (snapAndCounts, folderPair, docs) ->
            snapshot = snapAndCounts.first
            categoryCounts = snapAndCounts.second
            allFolders = folderPair.first
            folders = folderPair.second
            documents = docs
        }.onFailure { err ->
            notify(err.message ?: "خطا در بارگذاری اطلاعات گاوصندوق.", isError = true)
        }
        isLoadingData = false
    }

    // انتخابگر فایل PDF (چندتایی) — پس از انتخاب، پنجره انتخاب پوشه مقصد باز می‌شود
    val importPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        VaultSessionManager.clearSystemPickerFlag()
        if (uris.isNotEmpty()) {
            pendingPdfUris = uris
        }
    }

    // انتخابگر عکس بدون مجوز (Photo Picker) برای تبدیل به PDF
    val importImagesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris: List<Uri> ->
        VaultSessionManager.clearSystemPickerFlag()
        if (uris.isNotEmpty()) {
            pendingImageUris = uris
        }
    }

    // پشتیبان مستقل گاوصندوق (.mvb)
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        VaultSessionManager.clearSystemPickerFlag()
        val pass = pendingBackupPassphrase
        pendingBackupPassphrase = null
        if (uri == null || pass.isNullOrBlank()) return@rememberLauncherForActivityResult
        scope.launch {
            isBusyOperation = true
            busyMessage = "در حال ساخت فایل پشتیبان رمزنگاری‌شده..."
            val chars = pass.toCharArray()
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    backupManager.exportVaultBackup(uri, chars) { progress ->
                        val pct = if (progress.totalBytes > 0L) {
                            " (${(progress.fraction * 100f).toInt().coerceIn(0, 100).toString().toPersianDigits()}٪)"
                        } else ""
                        scope.launch { busyMessage = progress.phase + pct }
                    }
                }
            }
            chars.fill('\u0000')
            isBusyOperation = false
            res.onSuccess { s ->
                notify("پشتیبان مستقل با موفقیت ذخیره شد (${s.documentCount.toPersianDigits()} سند).")
            }.onFailure {
                notify(it.message ?: "ساخت فایل پشتیبان گاوصندوق ناموفق بود.", isError = true)
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        VaultSessionManager.clearSystemPickerFlag()
        val pass = pendingBackupPassphrase
        pendingBackupPassphrase = null
        if (uri == null || pass.isNullOrBlank()) return@rememberLauncherForActivityResult
        scope.launch {
            isBusyOperation = true
            busyMessage = "در حال بررسی یکپارچگی و بازیابی گاوصندوق..."
            val chars = pass.toCharArray()
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    backupManager.restoreVaultBackup(uri, chars) { progress ->
                        val pct = if (progress.totalBytes > 0L) {
                            " (${(progress.fraction * 100f).toInt().coerceIn(0, 100).toString().toPersianDigits()}٪)"
                        } else ""
                        scope.launch { busyMessage = progress.phase + pct }
                    }
                }
            }
            chars.fill('\u0000')
            isBusyOperation = false
            selectedIds = emptySet()
            refreshTick++
            res.onSuccess { s ->
                notify("بازیابی با موفقیت انجام شد (${s.documentCount.toPersianDigits()} سند تأییدشده).")
            }.onFailure {
                notify(it.message ?: "بازیابی پشتیبان ناموفق بود. عبارت عبور یا سلامت فایل را بررسی کنید.", isError = true)
            }
        }
    }

    // نمایشگر PDF تمام‌صفحه
    activeViewerDocId?.let { docId ->
        VaultPdfViewerScreen(
            documentId = docId,
            repository = repository,
            onBack = {
                activeViewerDocId = null
                refreshTick++
            },
            onFeedback = { msg -> notify(msg) }
        )
        return
    }

    BackHandler {
        when {
            multiSelectMode -> selectedIds = emptySet()
            selectedFolderId != null -> selectedFolderId = null
            currentTab != VaultViewTab.DOCUMENTS -> {
                currentTab = VaultViewTab.DOCUMENTS
                showTrashOnly = false
            }
            else -> onClose()
        }
    }

    fun shareDocument(doc: VaultDocument) {
        VaultSessionManager.recordUserActivity()
        scope.launch {
            runCatching {
                val (shareUri, fileTitle) = withContext(Dispatchers.IO) {
                    repository.prepareSecureShareUri(doc.id)
                }
                VaultSessionManager.markExternalShareLaunched()
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    putExtra(Intent.EXTRA_TITLE, fileTitle)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری سند PDF"))
            }.onFailure {
                notify(it.message ?: "اشتراک‌گذاری سند ناموفق بود.", isError = true)
            }
        }
    }

    fun printDocument(doc: VaultDocument) {
        VaultSessionManager.recordUserActivity()
        scope.launch {
            isBusyOperation = true
            busyMessage = "در حال آماده‌سازی سند برای چاپ..."
            val res = withContext(Dispatchers.IO) {
                runCatching { repository.prepareDecryptedViewFile(doc.id) }
            }
            isBusyOperation = false
            res.onSuccess { (loadedDoc, tempPdf) ->
                VaultSessionManager.markSystemPickerLaunched()
                VaultPdfPrintAdapter.printDocument(
                    context = context,
                    decryptedPdfFile = tempPdf,
                    documentTitle = loadedDoc.title,
                    onFinished = {
                        VaultSessionManager.clearSystemPickerFlag()
                        ir.moalemyar.app.vault.core.VaultCryptoManager.secureDelete(tempPdf)
                    },
                    onError = { err ->
                        VaultSessionManager.clearSystemPickerFlag()
                        notify(err, isError = true)
                    }
                )
            }.onFailure {
                notify(it.message ?: "آماده‌سازی سند برای چاپ ناموفق بود.", isError = true)
            }
        }
    }

    Scaffold(
        containerColor = MoalemYarColors.ForestDeep,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoalemYarColors.ForestDeep)
                    .statusBarsPadding()
                    .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (multiSelectMode) selectedIds = emptySet() else onClose()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            if (multiSelectMode) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = if (multiSelectMode) "لغو انتخاب" else "بازگشت",
                            tint = MoalemYarColors.GoldLight
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (multiSelectMode) "${selectedIds.size.toPersianDigits()} سند انتخاب شده" else "گاوصندوق اسناد",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (showTrashOnly) "سطل بازیافت رمزنگاری‌شده" else "کاملاً آفلاین • رمزنگاری AES-256-GCM",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                            fontSize = 10.sp
                        )
                    }
                    if (!multiSelectMode) {
                        IconButton(
                            onClick = {
                                VaultSessionManager.recordUserActivity()
                                showSecurityDialog = true
                            },
                            modifier = Modifier.size(48.dp).testTag("vault_security_settings_btn")
                        ) {
                            Icon(Icons.Default.Security, contentDescription = "تنظیمات امنیت گاوصندوق", tint = MoalemYarColors.GoldLight)
                        }
                        IconButton(
                            onClick = { VaultSessionManager.lock(context, wipeShareFiles = true) },
                            modifier = Modifier.size(48.dp).testTag("vault_lock_now_btn")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "قفل فوری گاوصندوق", tint = MoalemYarColors.Gold)
                        }
                    }
                }

                // نوار عملیات گروهی در حالت چندانتخابی
                if (multiSelectMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MoalemYarColors.Emerald.copy(alpha = 0.45f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showTrashOnly) {
                            TextButton(
                                onClick = {
                                    val ids = selectedIds.toList()
                                    selectedIds = emptySet()
                                    scope.launch {
                                        withContext(Dispatchers.IO) { repository.restoreFromTrash(ids) }
                                        refreshTick++
                                        notify("اسناد انتخاب‌شده بازیابی شدند.")
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.RestoreFromTrash, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("بازیابی", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = { pendingPermDeleteIds = selectedIds.toList() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("حذف دائم", color = Color(0xFFFFB4AB), fontWeight = FontWeight.Bold)
                            }
                        } else {
                            TextButton(
                                onClick = { moveTargetIds = selectedIds.toList() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.DriveFileMove, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("انتقال", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = { pendingTrashIds = selectedIds.toList() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("حذف", color = Color(0xFFFFB4AB), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (!showTrashOnly && !multiSelectMode) {
                FloatingActionButton(
                    onClick = {
                        VaultSessionManager.recordUserActivity()
                        showAddSheet = true
                    },
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep,
                    modifier = Modifier.navigationBarsPadding().testTag("vault_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "افزودن سند یا پوشه", modifier = Modifier.size(26.dp))
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MoalemYarGradients.background)
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // کارت سهمیه فضای گاوصندوق (نسخه‌دار و متمرکز)
                snapshot?.let { snap ->
                    item {
                        VaultStorageQuotaCard(snap)
                    }
                }

                // بنر بازخورد یا خطا
                feedbackMessage?.let { msg ->
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (feedbackIsError) Color(0xFF641E16) else MoalemYarColors.Emerald)
                                .border(0.9.dp, if (feedbackIsError) Color(0xFFFF8A80) else MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                if (feedbackIsError) Icons.Default.WarningAmber else Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (feedbackIsError) Color(0xFFFFCDD2) else MoalemYarColors.GoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(msg, color = Color.White, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = { feedbackMessage = null }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "بستن پیام", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // جستجوی کاملاً ایزوله داخل گاوصندوق
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            VaultSessionManager.recordUserActivity()
                            searchQuery = it
                        },
                        label = { Text("جستجوی محرمانه در اسناد گاوصندوق") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MoalemYarColors.GoldLight) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "پاک کردن جستجو", tint = MoalemYarColors.Ivory)
                                }
                            }
                        },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("vault_search_input")
                    )
                }

                // منوی جدید، مدرن و کاملاً بدون اسکرول افقی (تب‌های اصلی)
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MoalemYarColors.ForestDeep.copy(alpha = 0.85f),
                        border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val activeDocsCount = snapshot?.documentCount ?: documents.size
                            val totalFoldersCount = snapshot?.folderCount ?: folders.size
                            val trashCount = snapshot?.trashedCount ?: 0

                            // تب ۱: اسناد
                            val isDocsTab = currentTab == VaultViewTab.DOCUMENTS
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDocsTab) MoalemYarColors.Gold else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clickable {
                                        VaultSessionManager.recordUserActivity()
                                        currentTab = VaultViewTab.DOCUMENTS
                                        showTrashOnly = false
                                        selectedIds = emptySet()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = if (isDocsTab) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "اسناد (${activeDocsCount.toPersianDigits()})",
                                        color = if (isDocsTab) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                        fontSize = 11.sp,
                                        fontWeight = if (isDocsTab) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }

                            // تب ۲: پوشه‌ها
                            val isFoldersTab = currentTab == VaultViewTab.FOLDERS
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isFoldersTab) MoalemYarColors.Gold else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clickable {
                                        VaultSessionManager.recordUserActivity()
                                        currentTab = VaultViewTab.FOLDERS
                                        showTrashOnly = false
                                        selectedIds = emptySet()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = if (isFoldersTab) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "پوشه‌ها (${totalFoldersCount.toPersianDigits()})",
                                        color = if (isFoldersTab) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                        fontSize = 11.sp,
                                        fontWeight = if (isFoldersTab) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }

                            // تب ۳: سطل بازیافت
                            val isTrashTab = currentTab == VaultViewTab.TRASH
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isTrashTab) Color(0xFF9E2A2B) else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clickable {
                                        VaultSessionManager.recordUserActivity()
                                        currentTab = VaultViewTab.TRASH
                                        showTrashOnly = true
                                        selectedCategory = null
                                        selectedFolderId = null
                                        selectedIds = emptySet()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = if (isTrashTab) Color.White else Color(0xFFFFB4AB),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "سطل (${trashCount.toPersianDigits()})",
                                        color = if (isTrashTab) Color.White else Color(0xFFFFB4AB),
                                        fontSize = 11.sp,
                                        fontWeight = if (isTrashTab) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // در تب اسناد: نوار فیلتر و مرتب‌سازی مدرن بدون اسکرول
                if (currentTab == VaultViewTab.DOCUMENTS) {
                    if (selectedFolderId != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MoalemYarColors.Emerald.copy(alpha = 0.22f),
                                border = BorderStroke(0.9.dp, MoalemYarColors.Emerald.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(20.dp))
                                        Column {
                                            Text(
                                                text = "پوشه: ${allFolders.firstOrNull { it.id == selectedFolderId }?.name.orEmpty()}",
                                                color = MoalemYarColors.GoldLight,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${documents.size.toPersianDigits()} سند داخل این پوشه",
                                                color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { selectedFolderId = null },
                                        modifier = Modifier.heightIn(min = 36.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "نمایش همه", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("همه اسناد", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // فیلتر دسته‌بندی بدون اسکرول افقی
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selectedCategory != null) MoalemYarColors.Gold else MoalemYarColors.ForestDeep.copy(alpha = 0.82f),
                                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = if (selectedCategory != null) 1f else 0.4f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .clickable {
                                        VaultSessionManager.recordUserActivity()
                                        showCategoryFilterSheet = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = selectedCategory?.let { vaultCategoryIcon(it) } ?: Icons.Default.FilterList,
                                            contentDescription = null,
                                            tint = if (selectedCategory != null) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = selectedCategory?.shortTitle ?: "همه دسته‌ها",
                                            color = if (selectedCategory != null) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = if (selectedCategory != null) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // منوی مرتب‌سازی بدون اسکرول افقی
                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MoalemYarColors.ForestDeep.copy(alpha = 0.82f),
                                    border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 46.dp)
                                        .clickable {
                                            VaultSessionManager.recordUserActivity()
                                            sortMenuExpanded = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Sort,
                                                contentDescription = null,
                                                tint = MoalemYarColors.GoldLight,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = sortOption.persianLabel,
                                                color = MoalemYarColors.Ivory,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = MoalemYarColors.GoldLight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false },
                                    modifier = Modifier
                                        .background(MoalemYarColors.ForestDeep)
                                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                ) {
                                    VaultSortOption.entries.forEach { opt ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    opt.persianLabel,
                                                    color = if (sortOption == opt) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                                    fontWeight = if (sortOption == opt) FontWeight.ExtraBold else FontWeight.Normal,
                                                    fontSize = 12.sp
                                                )
                                            },
                                            onClick = {
                                                sortOption = opt
                                                sortMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // در تب پوشه‌ها: نمایش پوشه‌ها
                if (currentTab == VaultViewTab.FOLDERS) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "پوشه‌های اسناد و تصاویر",
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "مدیریت فایل‌های محرمانه (${folders.size.toPersianDigits()} پوشه)",
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                    fontSize = 10.5.sp
                                )
                            }
                            Button(
                                onClick = { editingFolder = null; showFolderDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("پوشه جدید", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (folders.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep.copy(alpha = 0.78f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(18.dp)).padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = MoalemYarColors.GoldLight.copy(alpha = 0.8f), modifier = Modifier.size(40.dp))
                                    Text("هنوز پوشه‌ای ساخته نشده است", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text("پوشه‌ها برای تفکیک تصاویر و اسناد محرمانه استفاده می‌شوند تا هر تصویر در پوشه خودش ذخیره شود.", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 11.5.sp, textAlign = TextAlign.Center)
                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = { editingFolder = null; showFolderDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                                    ) {
                                        Text("ساخت اولین پوشه", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        items(folders, key = { it.id }) { folder ->
                            VaultFolderItemCard(
                                folder = folder,
                                onClick = {
                                    selectedFolderId = folder.id
                                    currentTab = VaultViewTab.DOCUMENTS
                                },
                                onRename = {
                                    editingFolder = folder
                                    showFolderDialog = true
                                },
                                onDelete = {
                                    pendingDeleteFolder = folder
                                }
                            )
                        }
                    }
                }

                // در تب سطل بازیافت: بنر وضعیت و دکمه تخلیه
                if (currentTab == VaultViewTab.TRASH) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF641E16).copy(alpha = 0.7f),
                            border = BorderStroke(0.8.dp, Color(0xFFFF8A80).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(20.dp))
                                    Text(
                                        text = "سطل بازیافت (${documents.size.toPersianDigits()} سند)",
                                        color = Color(0xFFFFECEA),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (documents.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { showEmptyTrashConfirm = true },
                                        modifier = Modifier.heightIn(min = 36.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تخلیه کامل سطل", color = Color(0xFFFFB4AB), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // فهرست اسناد یا حالت خالی (برای تب اسناد و سطل بازیافت)
                if (currentTab != VaultViewTab.FOLDERS) {
                    if (isLoadingData && documents.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MoalemYarColors.GoldLight)
                            }
                        }
                    } else if (documents.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep.copy(alpha = 0.78f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(20.dp)).padding(26.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MoalemYarColors.GoldLight.copy(alpha = 0.85f), modifier = Modifier.size(44.dp))
                                    Text(
                                        text = if (showTrashOnly) "سطل بازیافت خالی است"
                                        else if (searchQuery.isNotBlank()) "سندی با این عبارت پیدا نشد"
                                        else "هنوز سندی در این بخش ثبت نشده است",
                                        color = MoalemYarColors.GoldLight,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (showTrashOnly) "اسناد حذف‌شده موقتاً اینجا نگهداری می‌شوند و پس از حذف دائمی کاملاً پاک‌سازی می‌شوند."
                                        else "با دکمه «+» می‌توانید فایل‌های PDF را وارد کنید یا عکس مدارک را در پوشه اختصاصی خودشان ذخیره نمایید.",
                                        color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                                        fontSize = 11.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(documents, key = { it.id }) { doc ->
                            VaultDocumentCard(
                                document = doc,
                                isSelected = doc.id in selectedIds,
                                multiSelectMode = multiSelectMode,
                                onClick = {
                                    VaultSessionManager.recordUserActivity()
                                    if (multiSelectMode) {
                                        selectedIds = if (doc.id in selectedIds) selectedIds - doc.id else selectedIds + doc.id
                                    } else if (!doc.isTrashed) {
                                        activeViewerDocId = doc.id
                                    } else {
                                        detailsDocument = doc
                                    }
                                },
                                onLongClick = {
                                    VaultSessionManager.recordUserActivity()
                                    selectedIds = if (doc.id in selectedIds) selectedIds - doc.id else selectedIds + doc.id
                                },
                                onShare = { shareDocument(doc) },
                                onPrint = { printDocument(doc) },
                                onEdit = { editingDocument = doc },
                                onMove = { moveTargetIds = listOf(doc.id) },
                                onDetails = { detailsDocument = doc },
                                onDeleteOrRestore = {
                                    if (doc.isTrashed) {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { repository.restoreFromTrash(listOf(doc.id)) }
                                            refreshTick++
                                            notify("سند «${doc.title}» بازیابی شد.")
                                        }
                                    } else {
                                        pendingTrashIds = listOf(doc.id)
                                    }
                                },
                                onDeletePermanently = { pendingPermDeleteIds = listOf(doc.id) }
                            )
                        }
                    }
                }
            }

            // لایه بارگذاری هنگام رمزنگاری/تبدیل/پشتیبان‌گیری
            if (isBusyOperation) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MoalemYarColors.ForestDeep)
                            .border(1.2.dp, MoalemYarColors.Gold, RoundedCornerShape(20.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MoalemYarColors.GoldLight)
                        Text(busyMessage, color = MoalemYarColors.GoldLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // شیت افزودن سند / تصویر / پوشه
    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = MoalemYarColors.ForestDeep,
            contentColor = MoalemYarColors.Ivory
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("افزودن به گاوصندوق امن", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                activeFolder()?.let { currentFld ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MoalemYarColors.Emerald.copy(alpha = 0.25f))
                            .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        Text(
                            text = "مقصد پیش‌فرض: پوشه «${currentFld.name}»",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                VaultSheetActionRow(
                    icon = Icons.Default.UploadFile,
                    title = "وارد کردن فایل PDF",
                    subtitle = "انتخاب یک یا چند PDF و رمزنگاری خودکار با AES-256-GCM",
                    onClick = {
                        showAddSheet = false
                        VaultSessionManager.markSystemPickerLaunched()
                        importPdfLauncher.launch(arrayOf("application/pdf"))
                    }
                )
                VaultSheetActionRow(
                    icon = Icons.Default.PhotoLibrary,
                    title = "تبدیل تصاویر به PDF رمزنگاری‌شده",
                    subtitle = "انتخاب بدون مجوز تصاویر از گالری و تبدیل به سند چندصفحه‌ای A4",
                    onClick = {
                        showAddSheet = false
                        VaultSessionManager.markSystemPickerLaunched()
                        importImagesLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                VaultSheetActionRow(
                    icon = Icons.Default.CreateNewFolder,
                    title = "ساخت پوشه جدید",
                    subtitle = "سازماندهی اسناد بر اساس دسته‌بندی دلخواه",
                    onClick = {
                        showAddSheet = false
                        editingFolder = null
                        showFolderDialog = true
                    }
                )
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    // شیت فیلتر دسته‌بندی اسناد (مدرن و بدون اسکرول افقی)
    if (showCategoryFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCategoryFilterSheet = false },
            containerColor = MoalemYarColors.ForestDeep,
            contentColor = MoalemYarColors.Ivory
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "انتخاب دسته‌بندی اسناد",
                        color = MoalemYarColors.GoldLight,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    if (selectedCategory != null) {
                        TextButton(
                            onClick = {
                                selectedCategory = null
                                selectedFolderId = null
                                showCategoryFilterSheet = false
                            }
                        ) {
                            Text("نمایش همه دسته‌ها", color = MoalemYarColors.GoldLight, fontSize = 12.sp)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedCategory == null) MoalemYarColors.GoldLight.copy(alpha = 0.22f) else Color.Transparent,
                            border = BorderStroke(
                                if (selectedCategory == null) 1.2.dp else 0.8.dp,
                                if (selectedCategory == null) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCategory = null
                                    selectedFolderId = null
                                    showCategoryFilterSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = if (selectedCategory == null) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.7f),
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "همه دسته‌بندی‌ها (تمام اسناد)",
                                    color = if (selectedCategory == null) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selectedCategory == null) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                    items(VaultCategory.entries) { cat ->
                        val isSelected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MoalemYarColors.GoldLight.copy(alpha = 0.22f) else Color.Transparent,
                            border = BorderStroke(
                                if (isSelected) 1.2.dp else 0.8.dp,
                                if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCategory = cat
                                    selectedFolderId = null
                                    showCategoryFilterSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = vaultCategoryIcon(cat),
                                    contentDescription = null,
                                    tint = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.shortTitle,
                                        color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(
                                        text = cat.persianTitle,
                                        color = MoalemYarColors.Ivory.copy(alpha = 0.65f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MoalemYarColors.GoldLight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    // دیالوگ انتخاب پوشه و مشخصات برای وارد کردن PDF
    pendingPdfUris?.let { uris ->
        val suggestedSingleTitle = remember(uris) {
            if (uris.size == 1) {
                runCatching {
                    context.contentResolver.query(
                        uris.first(),
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                        null, null, null
                    )?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    }
                }.getOrNull()?.removeSuffix(".pdf")?.removeSuffix(".PDF")?.trim().orEmpty()
            } else ""
        }
        VaultPdfImportDialog(
            pdfCount = uris.size,
            suggestedTitle = suggestedSingleTitle,
            initialCategory = defaultImportCategory(),
            initialFolderId = selectedFolderId,
            folders = allFolders,
            onDismiss = { pendingPdfUris = null },
            onConfirm = { singleTitle, cat, fldId, newFolderName, notes ->
                pendingPdfUris = null
                scope.launch {
                    isBusyOperation = true
                    busyMessage = "در حال اعتبارسنجی و رمزنگاری در پوشه مقصد..."
                    var added = 0
                    var firstError: String? = null
                    var resolvedFolderId: Long? = null
                    var resolvedFolderName: String? = null
                    var effectiveCategory = cat
                    val folderPrep = withContext(Dispatchers.IO) {
                        runCatching {
                            if (!newFolderName.isNullOrBlank()) {
                                val created = repository.createFolder(newFolderName.trim(), cat)
                                created.id to created.name
                            } else if (fldId != null) {
                                val target = repository.getFolders(null).firstOrNull { it.id == fldId }
                                if (target != null) {
                                    effectiveCategory = VaultCategory.fromCode(target.categoryCode)
                                    target.id to target.name
                                } else null to null
                            } else null to null
                        }
                    }
                    folderPrep.onSuccess { (fid, fname) ->
                        resolvedFolderId = fid
                        resolvedFolderName = fname
                        withContext(Dispatchers.IO) {
                            uris.forEach { uri ->
                                runCatching {
                                    repository.importPdfFromUri(
                                        uri = uri,
                                        category = effectiveCategory,
                                        folderId = resolvedFolderId,
                                        customTitle = if (uris.size == 1) singleTitle else null,
                                        notes = notes
                                    )
                                }.onSuccess { added++ }
                                    .onFailure { if (firstError == null) firstError = it.message }
                            }
                        }
                    }.onFailure { err ->
                        firstError = err.message ?: "خطا در آماده‌سازی پوشه مقصد."
                    }
                    isBusyOperation = false
                    if (added > 0) {
                        selectedCategory = effectiveCategory
                        selectedFolderId = resolvedFolderId
                        showTrashOnly = false
                        currentTab = VaultViewTab.DOCUMENTS
                    }
                    refreshTick++
                    val destLabel = resolvedFolderName?.let { "پوشه «$it»" } ?: "ریشه دسته «${effectiveCategory.shortTitle}»"
                    when {
                        added > 0 && firstError == null -> notify("${added.toPersianDigits()} سند PDF در $destLabel رمزنگاری و ذخیره شد.")
                        added > 0 && firstError != null -> notify("${added.toPersianDigits()} سند در $destLabel ذخیره شد؛ خطا در بقیه: $firstError", isError = true)
                        else -> notify(firstError ?: "وارد کردن فایل PDF ناموفق بود.", isError = true)
                    }
                }
            }
        )
    }

    // دیالوگ عنوان و انتخاب پوشه برای تبدیل تصاویر به PDF
    pendingImageUris?.let { uris ->
        VaultImageImportTitleDialog(
            imageCount = uris.size,
            initialCategory = defaultImportCategory(),
            initialFolderId = selectedFolderId,
            folders = allFolders,
            onDismiss = { pendingImageUris = null },
            onConfirm = { title, cat, fldId, newFolderName, notes ->
                pendingImageUris = null
                scope.launch {
                    isBusyOperation = true
                    busyMessage = "در حال تبدیل تصاویر و رمزنگاری در پوشه مقصد..."
                    var resolvedFolderId: Long? = null
                    var resolvedFolderName: String? = null
                    var effectiveCategory = cat
                    val res = withContext(Dispatchers.IO) {
                        runCatching {
                            if (!newFolderName.isNullOrBlank()) {
                                val created = repository.createFolder(newFolderName.trim(), cat)
                                resolvedFolderId = created.id
                                resolvedFolderName = created.name
                            } else if (fldId != null) {
                                val target = repository.getFolders(null).firstOrNull { it.id == fldId }
                                if (target != null) {
                                    effectiveCategory = VaultCategory.fromCode(target.categoryCode)
                                    resolvedFolderId = target.id
                                    resolvedFolderName = target.name
                                }
                            }
                            repository.importImagesAsPdf(uris, title, effectiveCategory, resolvedFolderId, notes)
                        }
                    }
                    isBusyOperation = false
                    res.onSuccess { savedDoc ->
                        selectedCategory = effectiveCategory
                        selectedFolderId = resolvedFolderId
                        showTrashOnly = false
                        currentTab = VaultViewTab.DOCUMENTS
                        refreshTick++
                        val destLabel = resolvedFolderName?.let { "پوشه «$it»" } ?: "ریشه دسته «${effectiveCategory.shortTitle}»"
                        notify("سند تصویری «${savedDoc.title}» در $destLabel رمزنگاری و ذخیره شد.")
                    }.onFailure {
                        refreshTick++
                        notify(it.message ?: "تبدیل و ذخیره تصاویر در پوشه ناموفق بود.", isError = true)
                    }
                }
            }
        )
    }

    if (showFolderDialog) {
        VaultFolderDialog(
            initialCategory = selectedCategory ?: VaultCategory.PERSONAL,
            existing = editingFolder,
            onDismiss = { showFolderDialog = false; editingFolder = null },
            onSave = { name, cat ->
                val target = editingFolder
                showFolderDialog = false; editingFolder = null
                scope.launch {
                    val res = withContext(Dispatchers.IO) {
                        runCatching {
                            if (target == null) repository.createFolder(name, cat)
                            else repository.renameFolder(target.id, name)
                        }
                    }
                    refreshTick++
                    res.onSuccess { notify(if (target == null) "پوشه «$name» ساخته شد." else "نام پوشه تغییر یافت.") }
                        .onFailure { notify(it.message ?: "خطا در ذخیره پوشه.", isError = true) }
                }
            }
        )
    }

    pendingDeleteFolder?.let { folder ->
        VaultConfirmDeleteDialog(
            title = "حذف پوشه «${folder.name}»",
            message = "با حذف این پوشه، اسناد داخل آن حذف نمی‌شوند و به ریشه دسته‌بندی منتقل می‌شوند.",
            confirmLabel = "حذف پوشه",
            isDestructivePermanent = false,
            onDismiss = { pendingDeleteFolder = null },
            onConfirm = {
                pendingDeleteFolder = null
                scope.launch {
                    withContext(Dispatchers.IO) { repository.deleteFolder(folder.id) }
                    if (selectedFolderId == folder.id) selectedFolderId = null
                    refreshTick++
                    notify("پوشه حذف شد و اسناد حفظ شدند.")
                }
            }
        )
    }

    editingDocument?.let { doc ->
        VaultDocumentEditDialog(
            document = doc,
            folders = allFolders,
            onDismiss = { editingDocument = null },
            onSave = { title, cat, fldId, notes ->
                editingDocument = null
                scope.launch {
                    val effectiveCat = fldId?.let { targetId ->
                        allFolders.firstOrNull { it.id == targetId }?.let { VaultCategory.fromCode(it.categoryCode) }
                    } ?: cat
                    withContext(Dispatchers.IO) {
                        repository.updateDocumentMetadata(doc.id, title, effectiveCat, fldId, notes)
                    }
                    refreshTick++
                    notify("مشخصات سند به‌روزرسانی شد.")
                }
            }
        )
    }

    moveTargetIds?.let { ids ->
        val firstDoc = documents.firstOrNull { it.id in ids }
        val moveInitialCat = firstDoc?.let { VaultCategory.fromCode(it.categoryCode) } ?: defaultImportCategory()
        VaultMoveDialog(
            count = ids.size,
            initialCategory = moveInitialCat,
            folders = allFolders,
            onDismiss = { moveTargetIds = null },
            onMove = { cat, fldId ->
                moveTargetIds = null
                selectedIds = emptySet()
                scope.launch {
                    val targetFolder = fldId?.let { tid -> allFolders.firstOrNull { it.id == tid } }
                    val effectiveCat = targetFolder?.let { VaultCategory.fromCode(it.categoryCode) } ?: cat
                    withContext(Dispatchers.IO) { repository.moveDocuments(ids, effectiveCat, fldId) }
                    refreshTick++
                    val destLabel = targetFolder?.let { "پوشه «${it.name}»" } ?: "ریشه دسته «${effectiveCat.shortTitle}»"
                    notify("اسناد به $destLabel منتقل شدند.")
                }
            }
        )
    }

    detailsDocument?.let { doc ->
        VaultDocumentDetailsDialog(document = doc, onDismiss = { detailsDocument = null })
    }

    pendingTrashIds?.let { ids ->
        VaultConfirmDeleteDialog(
            title = if (ids.size == 1) "انتقال به سطل بازیافت" else "انتقال ${ids.size.toPersianDigits()} سند به سطل بازیافت",
            message = "اسناد داخل سطل بازیافت همچنان رمزنگاری‌شده می‌مانند و در هر زمان قابل بازیابی یا حذف دائمی هستند.",
            confirmLabel = "انتقال به سطل",
            isDestructivePermanent = false,
            onDismiss = { pendingTrashIds = null },
            onConfirm = {
                pendingTrashIds = null
                selectedIds = emptySet()
                scope.launch {
                    withContext(Dispatchers.IO) { repository.moveToTrash(ids) }
                    refreshTick++
                    notify("اسناد به سطل بازیافت منتقل شدند.")
                }
            }
        )
    }

    pendingPermDeleteIds?.let { ids ->
        VaultConfirmDeleteDialog(
            title = "حذف دائمی و بازگشت‌ناپذیر",
            message = "آیا از حذف دائمی ${ids.size.toPersianDigits()} سند مطمئن هستید؟ فایل رمزنگاری‌شده به‌طور کامل از حافظه پاک‌سازی خواهد شد.",
            confirmLabel = "حذف دائمی",
            isDestructivePermanent = true,
            onDismiss = { pendingPermDeleteIds = null },
            onConfirm = {
                pendingPermDeleteIds = null
                selectedIds = emptySet()
                scope.launch {
                    withContext(Dispatchers.IO) { repository.deletePermanently(ids) }
                    refreshTick++
                    notify("اسناد به‌طور کامل پاک‌سازی شدند.")
                }
            }
        )
    }

    if (showEmptyTrashConfirm) {
        VaultConfirmDeleteDialog(
            title = "تخلیه کامل سطل بازیافت",
            message = "تمام اسناد موجود در سطل بازیافت برای همیشه حذف می‌شوند و فضای آن‌ها آزاد خواهد شد.",
            confirmLabel = "تخلیه کامل",
            isDestructivePermanent = true,
            onDismiss = { showEmptyTrashConfirm = false },
            onConfirm = {
                showEmptyTrashConfirm = false
                scope.launch {
                    withContext(Dispatchers.IO) { repository.emptyTrash() }
                    refreshTick++
                    notify("سطل بازیافت تخلیه و فضا آزاد شد.")
                }
            }
        )
    }

    if (showSecurityDialog) {
        VaultSecuritySettingsDialog(
            authManager = authManager,
            onOpenBackup = { showBackupDialog = true },
            onChanged = { msg -> notify(msg) },
            onDismiss = { showSecurityDialog = false }
        )
    }

    if (showBackupDialog) {
        VaultBackupDialog(
            isBusy = isBusyOperation,
            onDismiss = { showBackupDialog = false },
            onExport = { pass ->
                showBackupDialog = false
                pendingBackupPassphrase = pass
                VaultSessionManager.markSystemPickerLaunched()
                exportBackupLauncher.launch("گاوصندوق_معلم‌یار.mvb")
            },
            onRestore = { pass ->
                showBackupDialog = false
                pendingBackupPassphrase = pass
                VaultSessionManager.markSystemPickerLaunched()
                restoreBackupLauncher.launch(arrayOf("*/*"))
            }
        )
    }
}

@Composable
private fun VaultStorageQuotaCard(snapshot: VaultStorageSnapshot) {
    val barColor by animateColorAsState(
        targetValue = when {
            snapshot.isFull -> Color(0xFFFF6B6B)
            snapshot.isWarning -> Color(0xFFFFB74D)
            else -> MoalemYarColors.Gold
        },
        label = "quota_bar_color"
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.1.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                    Text("ظرفیت ذخیره‌سازی گاوصندوق", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                }
                Text(
                    "${snapshot.usagePercent.toPersianDigits()}٪ پر",
                    color = barColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp
                )
            }
            LinearProgressIndicator(
                progress = { snapshot.usageFraction },
                color = barColor,
                trackColor = MoalemYarColors.Forest,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "مصرف‌شده: ${VaultQuotaManager.formatBytesPersian(snapshot.usedBytes)}",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 10.5.sp
                )
                Text(
                    "آزاد: ${VaultQuotaManager.formatBytesPersian(snapshot.availableBytes)} از ${VaultQuotaManager.formatBytesPersian(snapshot.quotaConfig.maxCapacityBytes)}",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (snapshot.isWarning) {
                Text(
                    text = if (snapshot.isFull) "ظرفیت گاوصندوق تکمیل شده است؛ برای افزودن سند جدید ابتدا فضا آزاد کنید."
                    else "بیش از ${snapshot.quotaConfig.warningThresholdPercent.toPersianDigits()}٪ ظرفیت مصرف شده است.",
                    color = if (snapshot.isFull) Color(0xFFFFB4AB) else Color(0xFFFFD180),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun VaultCategoryChip(
    title: String,
    selected: Boolean,
    isWarningStyle: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        selected && isWarningStyle -> Color(0xFF9E2A2B)
        selected -> MoalemYarColors.Gold
        else -> MoalemYarColors.ForestDeep.copy(alpha = 0.82f)
    }
    val fg = when {
        selected && isWarningStyle -> Color.White
        selected -> MoalemYarColors.ForestDeep
        isWarningStyle -> Color(0xFFFFCDD2)
        else -> MoalemYarColors.Ivory
    }
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(0.9.dp, if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(title, color = fg, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun VaultFolderItemCard(
    folder: VaultFolder,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.ForestDeep),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = folder.name,
                        color = MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${folder.category.shortTitle} • ${folder.documentCount.toPersianDigits()} سند داخل این پوشه",
                        color = MoalemYarColors.Emerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "مدیریت پوشه", tint = MoalemYarColors.ForestDeep)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MoalemYarColors.ForestDeep
                ) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.FolderOpen, null, tint = MoalemYarColors.GoldLight) },
                        text = { Text("مشاهده اسناد پوشه", color = MoalemYarColors.Ivory) },
                        onClick = { menuExpanded = false; onClick() }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.Edit, null, tint = MoalemYarColors.GoldLight) },
                        text = { Text("تغییر نام پوشه", color = MoalemYarColors.Ivory) },
                        onClick = { menuExpanded = false; onRename() }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color(0xFFFFB4AB)) },
                        text = { Text("حذف پوشه", color = Color(0xFFFFB4AB)) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun VaultDocumentCard(
    document: VaultDocument,
    isSelected: Boolean,
    multiSelectMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onEdit: () -> Unit,
    onMove: () -> Unit,
    onDetails: () -> Unit,
    onDeleteOrRestore: () -> Unit,
    onDeletePermanently: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MoalemYarColors.Emerald.copy(alpha = 0.25f) else MoalemYarColors.IvoryLight
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (isSelected) 1.5.dp else 0.8.dp,
                    color = if (isSelected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (multiSelectMode) {
                Icon(
                    if (isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                    contentDescription = if (isSelected) "انتخاب شده" else "انتخاب نشده",
                    tint = if (isSelected) MoalemYarColors.GoldDeep else MoalemYarColors.MutedInk,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoalemYarColors.ForestDeep),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = vaultCategoryIcon(document.category),
                        contentDescription = document.category.persianTitle,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = document.title,
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = document.category.shortTitle,
                        color = MoalemYarColors.Emerald,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    document.folderName?.let { fName ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MoalemYarColors.Gold.copy(alpha = 0.22f))
                                .border(0.5.dp, MoalemYarColors.GoldDeep.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(10.dp))
                                Text(
                                    text = fName,
                                    color = MoalemYarColors.ForestDeep,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "${document.pageCount.toPersianDigits()} صفحه • ${VaultQuotaManager.formatBytesPersian(document.storedEncryptedSizeBytes)} • ${formatVaultTimestampShamsi(document.createdAt)}",
                    color = MoalemYarColors.MutedInk,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }

            if (!multiSelectMode) {
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "عملیات سند", tint = MoalemYarColors.ForestDeep)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = MoalemYarColors.ForestDeep) {
                        if (!document.isTrashed) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Share, null, tint = MoalemYarColors.GoldLight) },
                                text = { Text("اشتراک‌گذاری PDF", color = MoalemYarColors.Ivory) },
                                onClick = { menuOpen = false; onShare() }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Print, null, tint = MoalemYarColors.GoldLight) },
                                text = { Text("چاپ مستقیم", color = MoalemYarColors.Ivory) },
                                onClick = { menuOpen = false; onPrint() }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Edit, null, tint = MoalemYarColors.GoldLight) },
                                text = { Text("ویرایش و یادداشت", color = MoalemYarColors.Ivory) },
                                onClick = { menuOpen = false; onEdit() }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.DriveFileMove, null, tint = MoalemYarColors.GoldLight) },
                                text = { Text("انتقال به پوشه/دسته", color = MoalemYarColors.Ivory) },
                                onClick = { menuOpen = false; onMove() }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Info, null, tint = MoalemYarColors.GoldLight) },
                            text = { Text("مشخصات امنیتی", color = MoalemYarColors.Ivory) },
                            onClick = { menuOpen = false; onDetails() }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    if (document.isTrashed) Icons.Default.RestoreFromTrash else Icons.Default.Delete,
                                    null,
                                    tint = if (document.isTrashed) MoalemYarColors.GoldLight else Color(0xFFFFB4AB)
                                )
                            },
                            text = {
                                Text(
                                    if (document.isTrashed) "بازیابی از سطل" else "انتقال به سطل بازیافت",
                                    color = if (document.isTrashed) MoalemYarColors.GoldLight else Color(0xFFFFB4AB)
                                )
                            },
                            onClick = { menuOpen = false; onDeleteOrRestore() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.DeleteForever, null, tint = Color(0xFFFF8A80)) },
                            text = { Text("حذف دائمی", color = Color(0xFFFF8A80)) },
                            onClick = { menuOpen = false; onDeletePermanently() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultSheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MoalemYarColors.Forest.copy(alpha = 0.7f))
            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(MoalemYarColors.Gold),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(subtitle, color = MoalemYarColors.Ivory.copy(alpha = 0.78f), fontSize = 10.5.sp)
        }
    }
}
