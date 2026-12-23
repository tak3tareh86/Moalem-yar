package ir.moalemyar.app.ui.vault

import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.vault.core.VaultCategory
import ir.moalemyar.app.vault.core.VaultDocument
import ir.moalemyar.app.vault.core.VaultFolder
import ir.moalemyar.app.vault.core.VaultQuotaManager

internal fun vaultCategoryIcon(category: VaultCategory): ImageVector = when (category) {
    VaultCategory.PERSONAL -> Icons.Default.Person
    VaultCategory.IDENTITY -> Icons.Default.Badge
    VaultCategory.EDUCATIONAL -> Icons.Default.School
    VaultCategory.EMPLOYMENT -> Icons.Default.BusinessCenter
    VaultCategory.SCHOOL -> Icons.Default.FolderOpen
    VaultCategory.CERTIFICATES -> Icons.Default.WorkspacePremium
    VaultCategory.FINANCIAL -> Icons.Default.AccountBalanceWallet
    VaultCategory.MEDICAL -> Icons.Default.MedicalServices
    VaultCategory.LETTERS -> Icons.Default.Mail
    VaultCategory.OTHER -> Icons.Default.Description
}

internal fun formatVaultTimestampShamsi(epochMillis: Long): String {
    if (epochMillis <= 0L) return "ثبت نشده"
    val cal = Calendar.getInstance(ULocale("fa_IR@calendar=persian")).apply {
        timeInMillis = epochMillis
    }
    return formatNumericPersianDate(cal).toPersianDigits()
}

@Composable
internal fun VaultCategorySelector(
    selectedCategory: VaultCategory,
    onSelectCategory: (VaultCategory) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "دسته‌بندی سند"
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        Box {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MoalemYarColors.Forest.copy(alpha = 0.5f),
                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = vaultCategoryIcon(selectedCategory),
                            contentDescription = null,
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = selectedCategory.persianTitle,
                            color = MoalemYarColors.Ivory,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "انتخاب دسته‌بندی",
                        tint = MoalemYarColors.GoldLight
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(MoalemYarColors.ForestDeep)
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            ) {
                VaultCategory.entries.forEach { cat ->
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = vaultCategoryIcon(cat),
                                contentDescription = null,
                                tint = if (cat == selectedCategory) MoalemYarColors.Gold else MoalemYarColors.GoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        text = {
                            Text(
                                text = cat.persianTitle,
                                color = if (cat == selectedCategory) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontWeight = if (cat == selectedCategory) FontWeight.ExtraBold else FontWeight.Normal,
                                fontSize = 12.sp
                            )
                        },
                        onClick = {
                            onSelectCategory(cat)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun VaultFolderSelector(
    matchingFolders: List<VaultFolder>,
    selectedFolderId: Long?,
    onSelectFolder: (Long?) -> Unit,
    onCreateNewFolder: (() -> Unit)? = null,
    allowNoFolder: Boolean = false,
    modifier: Modifier = Modifier,
    label: String = "پوشه مقصد"
) {
    var expanded by remember { mutableStateOf(false) }
    val currentFolderName = matchingFolders.firstOrNull { it.id == selectedFolderId }?.name
        ?: if (allowNoFolder) "بدون پوشه (ریشه دسته‌بندی)" else "انتخاب پوشه..."

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        Box {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MoalemYarColors.Forest.copy(alpha = 0.5f),
                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = currentFolderName,
                            color = MoalemYarColors.Ivory,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "انتخاب پوشه",
                        tint = MoalemYarColors.GoldLight
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(MoalemYarColors.ForestDeep)
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            ) {
                if (allowNoFolder) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "بدون پوشه (ریشه دسته‌بندی)",
                                color = if (selectedFolderId == null) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 12.sp,
                                fontWeight = if (selectedFolderId == null) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            onSelectFolder(null)
                            expanded = false
                        }
                    )
                }
                matchingFolders.forEach { f ->
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        },
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = f.name,
                                    color = if (selectedFolderId == f.id) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                    fontWeight = if (selectedFolderId == f.id) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "(${f.documentCount.toPersianDigits()})",
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.6f),
                                    fontSize = 10.5.sp
                                )
                            }
                        },
                        onClick = {
                            onSelectFolder(f.id)
                            expanded = false
                        }
                    )
                }
                if (onCreateNewFolder != null) {
                    HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.3f))
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = MoalemYarColors.Gold, modifier = Modifier.size(16.dp))
                        },
                        text = {
                            Text("+ ایجاد پوشه جدید", color = MoalemYarColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        },
                        onClick = {
                            expanded = false
                            onCreateNewFolder()
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun VaultFolderDialog(
    initialCategory: VaultCategory,
    existing: VaultFolder? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, category: VaultCategory) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var selectedCategory by remember(existing, initialCategory) {
        mutableStateOf(existing?.category ?: initialCategory)
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(20.dp))
                Text(if (existing == null) "پوشه جدید در گاوصندوق" else "تغییر نام پوشه", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60); error = null },
                    label = { Text("نام پوشه") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("vault_folder_name_input")
                )
                if (existing == null) {
                    VaultCategorySelector(
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                        label = "دسته‌بندی پوشه:"
                    )
                }
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) error = "نام پوشه را وارد کنید."
                    else onSave(clean, selectedCategory)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp).testTag("vault_folder_save_btn")
            ) { Text("ذخیره", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun VaultDocumentEditDialog(
    document: VaultDocument,
    folders: List<VaultFolder>,
    onDismiss: () -> Unit,
    onSave: (title: String, category: VaultCategory, folderId: Long?, notes: String) -> Unit
) {
    var title by remember(document) { mutableStateOf(document.title) }
    var notes by remember(document) { mutableStateOf(document.notes) }
    var selectedCategory by remember(document) { mutableStateOf(document.category) }
    var selectedFolderId by remember(document) { mutableStateOf(document.folderId) }
    var error by remember { mutableStateOf<String?>(null) }

    val matchingFolders = remember(folders, selectedCategory) {
        folders.filter { it.categoryCode == selectedCategory.code }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("ویرایش مشخصات سند", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120); error = null },
                    label = { Text("عنوان سند") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("vault_doc_title_input")
                )
                VaultCategorySelector(
                    selectedCategory = selectedCategory,
                    onSelectCategory = { cat ->
                        selectedCategory = cat
                        if (folders.none { it.id == selectedFolderId && it.categoryCode == cat.code }) {
                            selectedFolderId = null
                        }
                    },
                    label = "دسته‌بندی:"
                )
                VaultFolderSelector(
                    matchingFolders = matchingFolders,
                    selectedFolderId = selectedFolderId,
                    onSelectFolder = { selectedFolderId = it },
                    allowNoFolder = true,
                    label = "پوشه سند:"
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(1000) },
                    label = { Text("توضیحات یا یادداشت محرمانه") },
                    minLines = 2,
                    maxLines = 4,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    if (clean.isEmpty()) error = "عنوان سند نمی‌تواند خالی باشد."
                    else onSave(clean, selectedCategory, selectedFolderId, notes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun VaultMoveDialog(
    count: Int,
    initialCategory: VaultCategory,
    folders: List<VaultFolder>,
    onDismiss: () -> Unit,
    onMove: (category: VaultCategory, folderId: Long?) -> Unit
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedFolderId by remember { mutableStateOf<Long?>(null) }
    val matchingFolders = remember(folders, selectedCategory) {
        folders.filter { it.categoryCode == selectedCategory.code }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.DriveFileMove, contentDescription = null, tint = MoalemYarColors.GoldLight)
                Text(
                    if (count == 1) "انتقال سند" else "انتقال ${count.toPersianDigits()} سند",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VaultCategorySelector(
                    selectedCategory = selectedCategory,
                    onSelectCategory = { cat ->
                        selectedCategory = cat
                        selectedFolderId = null
                    },
                    label = "دسته‌بندی مقصد:"
                )
                VaultFolderSelector(
                    matchingFolders = matchingFolders,
                    selectedFolderId = selectedFolderId,
                    onSelectFolder = { selectedFolderId = it },
                    allowNoFolder = true,
                    label = "پوشه مقصد:"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onMove(selectedCategory, selectedFolderId) },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("انتقال", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun VaultImageImportTitleDialog(
    imageCount: Int,
    initialCategory: VaultCategory,
    initialFolderId: Long? = null,
    folders: List<VaultFolder>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: VaultCategory, folderId: Long?, newFolderName: String?, notes: String) -> Unit
) {
    val initialFolder = remember(folders, initialFolderId) {
        folders.firstOrNull { it.id == initialFolderId }
    }
    var title by remember { mutableStateOf("سند تصویری") }
    var selectedCategory by remember(initialFolderId, initialCategory) {
        mutableStateOf(initialFolder?.let { VaultCategory.fromCode(it.categoryCode) } ?: initialCategory)
    }
    val matchingFolders = remember(folders, selectedCategory) {
        folders.filter { it.categoryCode == selectedCategory.code }
    }
    var selectedFolderId by remember(initialFolderId, initialCategory) {
        mutableStateOf(
            initialFolder?.id ?: folders.firstOrNull { it.categoryCode == initialCategory.code }?.id
        )
    }
    var isCreatingNewFolder by remember(initialFolderId, initialCategory) {
        mutableStateOf(initialFolder == null && folders.none { it.categoryCode == initialCategory.code })
    }
    var newFolderName by remember(selectedCategory) {
        mutableStateOf("")
    }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(22.dp))
                Text(
                    text = "ذخیره ${imageCount.toPersianDigits()} عکس در گاوصندوق",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120); error = null },
                    label = { Text("عنوان سند PDF") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                VaultCategorySelector(
                    selectedCategory = selectedCategory,
                    onSelectCategory = { newCat ->
                        selectedCategory = newCat
                        val updatedMatching = folders.filter { it.categoryCode == newCat.code }
                        if (updatedMatching.isNotEmpty()) {
                            selectedFolderId = updatedMatching.firstOrNull { it.id == selectedFolderId }?.id
                                ?: updatedMatching.first().id
                            isCreatingNewFolder = false
                        } else {
                            selectedFolderId = null
                            isCreatingNewFolder = true
                        }
                        error = null
                    },
                    label = "دسته‌بندی مقصد:"
                )

                Text(
                    text = "پوشه مقصد:",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )

                if (matchingFolders.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!isCreatingNewFolder) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            border = BorderStroke(0.7.dp, MoalemYarColors.Gold.copy(alpha = if (!isCreatingNewFolder) 1f else 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { isCreatingNewFolder = false; error = null }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                Text(
                                    "پوشه‌های موجود",
                                    color = if (!isCreatingNewFolder) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCreatingNewFolder) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            border = BorderStroke(0.7.dp, MoalemYarColors.Gold.copy(alpha = if (isCreatingNewFolder) 1f else 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { isCreatingNewFolder = true; error = null }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                Text(
                                    "+ پوشه جدید",
                                    color = if (isCreatingNewFolder) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (!isCreatingNewFolder) {
                        VaultFolderSelector(
                            matchingFolders = matchingFolders,
                            selectedFolderId = selectedFolderId,
                            onSelectFolder = { selectedFolderId = it; error = null },
                            onCreateNewFolder = { isCreatingNewFolder = true; error = null },
                            allowNoFolder = true,
                            label = "انتخاب پوشه:"
                        )
                    }
                }

                if (isCreatingNewFolder || matchingFolders.isEmpty()) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it.take(60); error = null },
                        label = { Text("نام پوشه جدید *") },
                        placeholder = { Text("مثلاً: عکس‌های ${selectedCategory.shortTitle}") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = MoalemYarColors.GoldLight)
                        },
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (matchingFolders.isEmpty()) {
                        Text(
                            text = "در این دسته‌بندی هنوز پوشه‌ای ندارید؛ با وارد کردن نام بالا یک پوشه جدید ساخته می‌شود.",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                            fontSize = 10.5.sp
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("یادداشت اختیاری") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                error?.let {
                    Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            val savingToFolder = isCreatingNewFolder || matchingFolders.isEmpty() || selectedFolderId != null
            Button(
                onClick = {
                    val cleanTitle = title.trim().ifBlank { "سند تصویری" }
                    val targetNewFolder = if (isCreatingNewFolder || matchingFolders.isEmpty()) {
                        val cleaned = newFolderName.trim()
                        if (cleaned.isEmpty()) {
                            error = "لطفاً نام پوشه جدید را وارد کنید."
                            return@Button
                        }
                        cleaned
                    } else null

                    onConfirm(
                        cleanTitle,
                        selectedCategory,
                        if (targetNewFolder != null) null else selectedFolderId,
                        targetNewFolder,
                        notes
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(if (savingToFolder) "ذخیره در پوشه" else "ذخیره در ریشه", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun VaultPdfImportDialog(
    pdfCount: Int,
    suggestedTitle: String,
    initialCategory: VaultCategory,
    initialFolderId: Long? = null,
    folders: List<VaultFolder>,
    onDismiss: () -> Unit,
    onConfirm: (singleCustomTitle: String?, category: VaultCategory, folderId: Long?, newFolderName: String?, notes: String) -> Unit
) {
    val initialFolder = remember(folders, initialFolderId) {
        folders.firstOrNull { it.id == initialFolderId }
    }
    var customTitle by remember(suggestedTitle) { mutableStateOf(suggestedTitle) }
    var selectedCategory by remember(initialFolderId, initialCategory) {
        mutableStateOf(initialFolder?.let { VaultCategory.fromCode(it.categoryCode) } ?: initialCategory)
    }
    val matchingFolders = remember(folders, selectedCategory) {
        folders.filter { it.categoryCode == selectedCategory.code }
    }
    var selectedFolderId by remember(initialFolderId, initialCategory) {
        mutableStateOf(
            initialFolder?.id ?: folders.firstOrNull { it.categoryCode == initialCategory.code }?.id
        )
    }
    var isCreatingNewFolder by remember(initialFolderId, initialCategory) {
        mutableStateOf(false)
    }
    var newFolderName by remember(selectedCategory) { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(22.dp))
                Text(
                    text = if (pdfCount == 1) "ذخیره فایل PDF در پوشه" else "ذخیره ${pdfCount.toPersianDigits()} فایل PDF در پوشه",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (pdfCount == 1) {
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it.take(120); error = null },
                        label = { Text("عنوان سند") },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                VaultCategorySelector(
                    selectedCategory = selectedCategory,
                    onSelectCategory = { newCat ->
                        selectedCategory = newCat
                        val updatedMatching = folders.filter { it.categoryCode == newCat.code }
                        selectedFolderId = updatedMatching.firstOrNull { it.id == selectedFolderId }?.id
                            ?: updatedMatching.firstOrNull()?.id
                        if (updatedMatching.isNotEmpty()) {
                            isCreatingNewFolder = false
                        }
                        error = null
                    },
                    label = "دسته‌بندی مقصد:"
                )

                Text(
                    text = "پوشه مقصد:",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )

                if (matchingFolders.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!isCreatingNewFolder) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            border = BorderStroke(0.7.dp, MoalemYarColors.Gold.copy(alpha = if (!isCreatingNewFolder) 1f else 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { isCreatingNewFolder = false; error = null }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                Text(
                                    "پوشه‌های موجود",
                                    color = if (!isCreatingNewFolder) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCreatingNewFolder) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            border = BorderStroke(0.7.dp, MoalemYarColors.Gold.copy(alpha = if (isCreatingNewFolder) 1f else 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { isCreatingNewFolder = true; error = null }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                Text(
                                    "+ پوشه جدید",
                                    color = if (isCreatingNewFolder) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (!isCreatingNewFolder) {
                        VaultFolderSelector(
                            matchingFolders = matchingFolders,
                            selectedFolderId = selectedFolderId,
                            onSelectFolder = { selectedFolderId = it; error = null },
                            onCreateNewFolder = { isCreatingNewFolder = true; error = null },
                            allowNoFolder = true,
                            label = "انتخاب پوشه:"
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCreatingNewFolder) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            border = BorderStroke(0.7.dp, MoalemYarColors.Gold.copy(alpha = if (isCreatingNewFolder) 1f else 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { isCreatingNewFolder = true; error = null }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                Text(
                                    "+ ساخت پوشه جدید",
                                    color = if (isCreatingNewFolder) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!isCreatingNewFolder) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            border = BorderStroke(0.7.dp, MoalemYarColors.Gold.copy(alpha = if (!isCreatingNewFolder) 1f else 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { isCreatingNewFolder = false; selectedFolderId = null; error = null }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                Text(
                                    "ریشه دسته‌بندی",
                                    color = if (!isCreatingNewFolder) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (isCreatingNewFolder) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it.take(60); error = null },
                        label = { Text("نام پوشه جدید *") },
                        placeholder = { Text("مثلاً: اسناد ${selectedCategory.shortTitle}") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = MoalemYarColors.GoldLight)
                        },
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("یادداشت اختیاری") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                error?.let {
                    Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            val savingToFolder = isCreatingNewFolder || selectedFolderId != null
            Button(
                onClick = {
                    val targetNewFolder = if (isCreatingNewFolder) {
                        val cleaned = newFolderName.trim()
                        if (cleaned.isEmpty()) {
                            error = "لطفاً نام پوشه جدید را وارد کنید."
                            return@Button
                        }
                        cleaned
                    } else null
                    val finalTitle = if (pdfCount == 1) customTitle.trim().takeIf { it.isNotEmpty() } else null
                    onConfirm(
                        finalTitle,
                        selectedCategory,
                        if (targetNewFolder != null) null else selectedFolderId,
                        targetNewFolder,
                        notes
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(if (savingToFolder) "ذخیره در پوشه" else "ذخیره در ریشه", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun VaultDocumentDetailsDialog(
    document: VaultDocument,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = MoalemYarColors.GoldLight)
                Text("مشخصات امنیتی سند", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                VaultDetailRow("عنوان", document.title)
                VaultDetailRow("نام فایل اصلی", document.originalFileName)
                VaultDetailRow("دسته‌بندی", document.category.persianTitle)
                VaultDetailRow("پوشه", document.folderName ?: "ریشه دسته‌بندی")
                VaultDetailRow("تعداد صفحات", "${document.pageCount.toPersianDigits()} صفحه")
                VaultDetailRow("حجم اصلی PDF", VaultQuotaManager.formatBytesPersian(document.originalPlainSizeBytes))
                VaultDetailRow("حجم رمزنگاری‌شده", VaultQuotaManager.formatBytesPersian(document.storedEncryptedSizeBytes))
                VaultDetailRow("جهت نمایش پیش‌فرض", "${document.defaultRotationDegrees.toPersianDigits()} درجه")
                VaultDetailRow("تاریخ ثبت", formatVaultTimestampShamsi(document.createdAt))
                VaultDetailRow("آخرین ویرایش", formatVaultTimestampShamsi(document.updatedAt))
                VaultDetailRow("آخرین مشاهده", formatVaultTimestampShamsi(document.lastViewedAt))
                if (document.sha256Hex.isNotBlank()) {
                    VaultDetailRow(
                        label = "اثر انگشت یکپارچگی",
                        value = document.sha256Hex.take(16) + "…",
                        isLtr = true
                    )
                }
                if (document.notes.isNotBlank()) {
                    HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                    Text("یادداشت:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(document.notes, color = MoalemYarColors.Ivory, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun VaultDetailRow(label: String, value: String, isLtr: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = MoalemYarColors.Ivory.copy(alpha = 0.72f), fontSize = 11.sp, modifier = Modifier.padding(end = 8.dp))
        Text(
            text = value,
            color = MoalemYarColors.GoldLight,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = androidx.compose.ui.text.TextStyle(
                textDirection = if (isLtr) TextDirection.Ltr else TextDirection.Rtl
            )
        )
    }
}

@Composable
internal fun VaultConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructivePermanent: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = if (isDestructivePermanent) Color(0xFFFFB4AB) else MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    if (isDestructivePermanent) Icons.Default.DeleteForever else Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = if (isDestructivePermanent) Color(0xFFFFB4AB) else MoalemYarColors.GoldLight
                )
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = { Text(message, fontSize = 12.5.sp) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructivePermanent) Color(0xFF9E2A2B) else MoalemYarColors.Gold,
                    contentColor = if (isDestructivePermanent) Color.White else MoalemYarColors.ForestDeep
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(confirmLabel, fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun VaultBackupDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onExport: (passphrase: String) -> Unit,
    onRestore: (passphrase: String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val mismatch = confirm.isNotEmpty() && passphrase != confirm

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MoalemYarColors.GoldLight)
                Text("پشتیبان مستقل گاوصندوق (.mvb)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "پشتیبان گاوصندوق کاملاً مستقل از پشتیبان اصلی معلم‌یار است و با استاندارد AES-256-GCM و عبارت عبور اختصاصی شما رمزگذاری می‌شود. در هنگام بازیابی، یکپارچگی SHA-256 تمام اسناد و سقف سهمیه بررسی می‌گردد.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.86f),
                    fontSize = 11.5.sp
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it; error = null },
                    label = { Text("عبارت عبور مستقل (حداقل ۸ نویسه)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPassword) "مخفی کردن" else "نمایش",
                                tint = MoalemYarColors.GoldLight
                            )
                        }
                    },
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it; error = null },
                    label = { Text("تکرار عبارت عبور (برای تهیه پشتیبان)") },
                    isError = mismatch,
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (mismatch) {
                    Text("عبارت عبور و تکرار آن یکسان نیستند.", color = Color(0xFFFFB4AB), fontSize = 11.sp)
                }
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }
                Spacer(Modifier.height(2.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            when {
                                passphrase.length < 8 -> error = "عبارت عبور باید حداقل ۸ نویسه باشد."
                                passphrase != confirm -> error = "تکرار عبارت عبور مطابقت ندارد."
                                else -> onExport(passphrase)
                            }
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(if (isBusy) "در حال پردازش..." else "تهیه پشتیبان", fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp) }
                    OutlinedButton(
                        onClick = {
                            if (passphrase.length < 8) error = "برای بازیابی، عبارت عبور حداقل ۸ نویسه‌ای را وارد کنید."
                            else onRestore(passphrase)
                        },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("بازیابی", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp) }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun VaultFolderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.Forest)
            .border(0.8.dp, if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
