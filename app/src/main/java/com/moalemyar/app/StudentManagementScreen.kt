package com.moalemyar.app

import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject
import java.io.File


private data class LocalStudent(val id: String, val name: String, val photoPath: String? = null)

@Composable
fun StudentManagementScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("moalem_yar_students", android.content.Context.MODE_PRIVATE) }
    val db = remember { TeacherLocalDatabase.get(context) }
    val scope = rememberCoroutineScope()
    var students by remember {
        mutableStateOf(runCatching {
            val array = JSONArray(prefs.getString("roster", "[]"))
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                LocalStudent(item.getString("id"), item.getString("name"), item.optString("photo").takeIf { it.isNotBlank() })
            }
        }.getOrDefault(emptyList()))
    }
    var nameDraft by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var photoTargetId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        importLegacyTeacherData(context, db)
        students = db.teacherDao().activeStudents().map { LocalStudent(it.id, it.fullName, it.photoPath) }
    }

    fun saveRoster(updated: List<LocalStudent>) {
        students = updated
        val array = JSONArray()
        updated.forEach { item ->
            array.put(JSONObject().put("id", item.id).put("name", item.name).put("photo", item.photoPath ?: ""))
        }
        prefs.edit().putString("roster", array.toString()).apply()
        scope.launch {
            updated.forEach { item -> db.teacherDao().putStudent(StudentRecord(item.id, item.name, item.photoPath)) }
            (db.teacherDao().activeStudents().map { it.id }.toSet() - updated.map { it.id }.toSet()).forEach { db.teacherDao().archiveStudent(it) }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        val targetId = photoTargetId
        if (uri != null && targetId != null) {
            runCatching {
                val directory = File(context.filesDir, "student_photos").apply { mkdirs() }
                val destination = File(directory, "$targetId.jpg")
                val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: error("Unable to decode selected image")
                saveSquarePhoto(bitmap, destination)
                saveRoster(students.map { if (it.id == targetId) it.copy(photoPath = destination.absolutePath) else it })
            }
        }
        photoTargetId = null
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        val targetId = photoTargetId
        if (bitmap != null && targetId != null) {
            runCatching {
                val directory = File(context.filesDir, "student_photos").apply { mkdirs() }
                val destination = File(directory, "$targetId.jpg")
                saveSquarePhoto(bitmap, destination)
                saveRoster(students.map { if (it.id == targetId) it.copy(photoPath = destination.absolutePath) else it })
            }
        }
        photoTargetId = null
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("دانش‌آموزان", color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("پرونده و تصویر دانش‌آموزان کلاس", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            FilledTonalButton(onClick = { editingId = null; nameDraft = ""; showEditor = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text("افزودن")
            }
        }
        Surface(Modifier.fillMaxWidth().shadow(3.dp, RoundedCornerShape(20.dp)).border(1.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceVariant)), RoundedCornerShape(20.dp)), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Groups, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(25.dp))
                Spacer(Modifier.width(10.dp))
                Text("تعداد دانش‌آموزان", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(students.size.toString(), color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (students.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().weight(1f).shadow(4.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceVariant)), RoundedCornerShape(24.dp)).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(52.dp))
                Spacer(Modifier.height(10.dp))
                Text("هنوز دانش‌آموزی ثبت نشده است", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text("با افزودن دانش‌آموز، می‌توانی برای او عکس اختصاصی انتخاب کنی.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(students, key = { it.id }) { student ->
                    StudentRow(
                        student = student,
                        onCamera = { photoTargetId = student.id; cameraLauncher.launch(null) },
                        onChoosePhoto = {
                            photoTargetId = student.id
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onRemovePhoto = {
                            student.photoPath?.let { runCatching { File(it).delete() } }
                            saveRoster(students.map { if (it.id == student.id) it.copy(photoPath = null) else it })
                        },
                        onEdit = { editingId = student.id; nameDraft = student.name; showEditor = true },
                        onDelete = {
                            student.photoPath?.let { runCatching { File(it).delete() } }
                            saveRoster(students.filterNot { it.id == student.id })
                        }
                    )
                }
            }
        }
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editingId == null) "افزودن دانش‌آموز" else "ویرایش نام دانش‌آموز") },
            text = {
                OutlinedTextField(value = nameDraft, onValueChange = { nameDraft = it }, label = { Text("نام و نام خانوادگی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleanName = nameDraft.trim()
                    if (cleanName.isNotEmpty()) {
                        val id = editingId
                        if (id == null) saveRoster(students + LocalStudent(java.util.UUID.randomUUID().toString(), cleanName))
                        else saveRoster(students.map { if (it.id == id) it.copy(name = cleanName) else it })
                    }
                    showEditor = false
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun StudentRow(student: LocalStudent, onCamera: () -> Unit, onChoosePhoto: () -> Unit, onRemovePhoto: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var showActions by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxWidth().shadow(3.dp, RoundedCornerShape(20.dp)).border(1.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.outline)), RoundedCornerShape(20.dp)), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(58.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable(onClick = onChoosePhoto), contentAlignment = Alignment.Center) {
                if (student.photoPath != null && File(student.photoPath).exists()) {
                    AsyncImage(model = File(student.photoPath), contentDescription = "عکس دانش‌آموز", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icons.Rounded.Person, contentDescription = "بدون عکس", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                }
                Icon(Icons.Rounded.AddAPhoto, contentDescription = "انتخاب عکس", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(21.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(4.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(student.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(if (student.photoPath == null) "برای انتخاب عکس روی تصویر بزن" else "عکس در حافظه دستگاه ذخیره شده", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            Box {
                IconButton(onClick = { showActions = true }) { Icon(Icons.Rounded.Edit, contentDescription = "مدیریت دانش‌آموز", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                    DropdownMenuItem(text = { Text("انتخاب از گالری") }, leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null) }, onClick = { showActions = false; onChoosePhoto() })
                    DropdownMenuItem(text = { Text("گرفتن عکس با دوربین") }, leadingIcon = { Icon(Icons.Rounded.PhotoCamera, null) }, onClick = { showActions = false; onCamera() })
                    if (student.photoPath != null) DropdownMenuItem(text = { Text("حذف عکس") }, leadingIcon = { Icon(Icons.Rounded.RemoveCircleOutline, null) }, onClick = { showActions = false; onRemovePhoto() })
                    DropdownMenuItem(text = { Text("ویرایش نام") }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { showActions = false; onEdit() })
                    DropdownMenuItem(text = { Text("حذف دانش‌آموز") }, leadingIcon = { Icon(Icons.Rounded.Delete, null) }, onClick = { showActions = false; onDelete() })
                }
            }
        }
    }
}


private fun saveSquarePhoto(source: Bitmap, destination: File) {
    val side = minOf(source.width, source.height)
    val left = (source.width - side) / 2
    val top = (source.height - side) / 2
    val square = Bitmap.createBitmap(source, left, top, side, side)
    destination.outputStream().use { square.compress(Bitmap.CompressFormat.JPEG, 88, it) }
    if (square !== source) square.recycle()
    source.recycle()
}
