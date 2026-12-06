package com.moalemyar.app

import com.moalemyar.MoalemIcon
import com.moalemyar.TeacherIcon

import com.moalemyar.app.ui.theme.subtleNeonCardBorder
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val AI_CHAT_ID = "teacher-assistant-main"

@Composable
fun AssistantScreen() {
    val context = LocalContext.current
    val dao = remember { TeacherLocalDatabase.get(context).teacherDao() }
    val prefs = remember { context.getSharedPreferences("moalem_yar_ai_settings", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf<List<AssistantMessageRecord>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var contextNote by remember { mutableStateOf("") }
    var endpoint by remember { mutableStateOf(prefs.getString("endpoint", "") ?: "") }
    var model by remember { mutableStateOf(prefs.getString("model", "") ?: "") }
    var apiKey by remember { mutableStateOf("") }
    var hasKey by remember { mutableStateOf(AiKeyVault.hasKey(context)) }
    var settingsOpen by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        messages = withContext(Dispatchers.IO) { dao.assistantMessages(AI_CHAT_ID) }
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || sending) return
        if (!AiKeyVault.hasKey(context) || endpoint.isBlank() || model.isBlank()) {
            status = "ابتدا اتصال دستیار را در تنظیمات پیکربندی کن."
            settingsOpen = true
            return
        }
        if (!endpoint.trim().startsWith("https://")) {
            status = "برای امنیت کلید، فقط نشانی HTTPS پذیرفته می‌شود."
            settingsOpen = true
            return
        }
        val payloadText = if (contextNote.isBlank()) clean else "$clean\n\nزمینه انتخابی معلم (بدون اطلاعات هویتی):\n${contextNote.trim()}"
        val user = AssistantMessageRecord(UUID.randomUUID().toString(), AI_CHAT_ID, "user", payloadText)
        val prior = messages.takeLast(14).map { it.role to it.content }
        messages = messages + user
        draft = ""
        status = ""
        sending = true
        scope.launch {
            withContext(Dispatchers.IO) { dao.putAssistantMessage(user) }
            try {
                val savedKey = withContext(Dispatchers.IO) { AiKeyVault.read(context) }
                val answer = requestAi(endpoint.trim(), model.trim(), savedKey, prior + ("user" to payloadText))
                val reply = AssistantMessageRecord(UUID.randomUUID().toString(), AI_CHAT_ID, "assistant", answer)
                withContext(Dispatchers.IO) { dao.putAssistantMessage(reply) }
                messages = messages + reply
            } catch (e: Exception) {
                status = e.message?.take(220) ?: "ارتباط با سرویس برقرار نشد."
            } finally { sending = false }
        }
    }

    val suggestions = listOf(
        "طرح درس" to "برای یک جلسه ۴۵ دقیقه‌ای دوره ابتدایی، طرح درس مرحله‌به‌مرحله با اهداف قابل سنجش، فعالیت دانش‌آموزمحور و ارزشیابی پایانی طراحی کن.",
        "کاربرگ" to "کاربرگی جذاب و قابل چاپ با ۸ تمرین سطح‌بندی‌شده، پاسخ‌نامه و راهنمای کوتاه معلم طراحی کن.",
        "کلاس چندپایه" to "برای کلاس چندپایه فعالیت‌های مستقل و هم‌زمان طراحی کن تا هر گروه هنگام آموزش گروه دیگر یادگیری هدفمند داشته باشد.",
        "ارزشیابی" to "چک‌لیست ارزشیابی توصیفی با شاخص‌های روشن و سه سطح عملکرد طراحی کن."
    )

    Column(Modifier.fillMaxSize().padding(horizontal = 13.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.size(45.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary))), contentAlignment = Alignment.Center) {
                TeacherIcon(MoalemIcon.NAV_ASSISTANT, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("دستیار هوشمند معلم", color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("همراه طراحی، تدریس و ارزشیابی", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            IconButton(onClick = { settingsOpen = true }) { TeacherIcon(MoalemIcon.ASSISTANT_CONFIG, "تنظیمات اتصال", tint = MaterialTheme.colorScheme.primary) }
            IconButton(onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) { dao.clearAssistantMessages(AI_CHAT_ID) }
                    messages = emptyList()
                    status = "گفت‌وگو پاک شد."
                }
            }) { TeacherIcon(MoalemIcon.CLEAR_CHAT, "پاک کردن گفت‌وگو", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            TeacherIcon(MoalemIcon.PRIVACY_LOCK, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text("گفت‌وگو روی دستگاه ذخیره می‌شود؛ دستیار بدون اجازه معلم پرونده‌ای را تغییر نمی‌دهد.", color = MaterialTheme.colorScheme.onSurface, fontSize = 9.sp)
        }

        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (messages.isEmpty()) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(20.dp)).padding(14.dp)) {
                    Text("امروز چه چیزی را طراحی کنیم؟", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("از طرح درس و تمرین تا ارزشیابی توصیفی و ایده‌های کلاس چندپایه؛ درخواستت را بنویس یا پیشنهادها را انتخاب کن.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 17.sp)
                }
                suggestions.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        pair.forEach { (label, prompt) ->
                            AssistChip(onClick = { draft = prompt }, label = { Text(label, fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                messages.forEach { message ->
                    val teacher = message.role == "user"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (teacher) Arrangement.Start else Arrangement.End) {
                        Column(Modifier.fillMaxWidth(0.94f).clip(RoundedCornerShape(17.dp)).background(if (teacher) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface).border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(17.dp)).padding(11.dp)) {
                            Text(if (teacher) "درخواست شما" else "دستیار معلم‌یار", color = MaterialTheme.colorScheme.primary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(message.content, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, lineHeight = 19.sp)
                        }
                    }
                }
                if (sending) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.size(17.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                    Text("در حال آماده‌سازی پاسخ...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
            }
        }

        OutlinedTextField(contextNote, { contextNote = it }, Modifier.fillMaxWidth(),
            placeholder = { Text("زمینه اختیاری: پایه، درس یا موضوع؛ بدون نام دانش‌آموز", fontSize = 10.sp) },
            singleLine = true, textStyle = LocalTextStyle.current.copy(fontSize = 11.sp))
        if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.tertiary, fontSize = 10.sp)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(18.dp)).padding(6.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(draft, { draft = it }, Modifier.weight(1f), placeholder = { Text("درخواستت را بنویس...", fontSize = 11.sp) }, minLines = 1, maxLines = 4, textStyle = LocalTextStyle.current.copy(fontSize = 12.sp), shape = RoundedCornerShape(14.dp))
            FilledIconButton(onClick = { send(draft) }, enabled = draft.isNotBlank() && !sending, colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary), modifier = Modifier.size(43.dp)) {
                TeacherIcon(MoalemIcon.SEND_MESSAGE, "ارسال", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
        Text("پاسخ هوش مصنوعی را بازبینی کن؛ اطلاعات هویتی کودکان را ارسال نکن.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, modifier = Modifier.fillMaxWidth())
    }

    if (settingsOpen) {
        AlertDialog(
            onDismissRequest = { settingsOpen = false },
            title = { Text("تنظیم اتصال هوش مصنوعی", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("یک سرویس سازگار با قالب OpenAI Chat Completions وارد کن. معلم‌یار سرور واسط ندارد.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    OutlinedTextField(endpoint, { endpoint = it }, Modifier.fillMaxWidth(), label = { Text("نشانی پایه HTTPS") }, placeholder = { Text("https://provider.example/v1") }, singleLine = true)
                    OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), label = { Text("شناسه مدل") }, singleLine = true)
                    OutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth(), label = { Text(if (hasKey) "کلید جدید؛ خالی بماند تا حفظ شود" else "کلید API") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                    if (hasKey) Text("کلید فعلی با Android Keystore رمزنگاری شده است.", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp)
                    Text("هزینه و سیاست نگهداری داده تابع ارائه‌دهنده انتخابی توست.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = endpoint.trim().trimEnd('/')
                    if (!clean.startsWith("https://") || model.isBlank()) status = "نشانی HTTPS و شناسه مدل را کامل کن."
                    else {
                        prefs.edit().putString("endpoint", clean).putString("model", model.trim()).apply()
                        endpoint = clean
                        if (apiKey.isNotBlank()) {
                            runCatching { AiKeyVault.save(context, apiKey.trim()) }
                                .onSuccess { hasKey = true; apiKey = ""; settingsOpen = false; status = "تنظیمات اتصال ذخیره شد." }
                                .onFailure { status = "ذخیره امن کلید ناموفق بود: ${it.message}" }
                        } else if (hasKey) { settingsOpen = false; status = "تنظیمات اتصال ذخیره شد." }
                        else status = "کلید API را وارد کن."
                    }
                }) { Text("ذخیره اتصال") }
            },
            dismissButton = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasKey) TextButton(onClick = { AiKeyVault.clear(context); hasKey = false; apiKey = ""; status = "کلید پاک شد." }) { Text("حذف کلید", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { settingsOpen = false }) { Text("بستن") }
                }
            }
        )
    }
}

private suspend fun requestAi(endpoint: String, model: String, apiKey: String, history: List<Pair<String, String>>): String = withContext(Dispatchers.IO) {
    val url = URL(endpoint.trimEnd('/') + "/chat/completions")
    require(url.protocol.equals("https", true)) { "فقط اتصال HTTPS پذیرفته می‌شود." }
    val connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"; connectTimeout = 20_000; readTimeout = 60_000; doOutput = true; instanceFollowRedirects = false
        setRequestProperty("Authorization", "Bearer $apiKey")
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("Accept", "application/json")
    }
    try {
        val payload = JSONObject().put("model", model).put("temperature", 0.6).put("messages", JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", "تو دستیار تخصصی معلمان دوره ابتدایی ایران هستی. فارسی روان و کاربردی پاسخ بده. طرح درس را با هدف، زمان‌بندی، فعالیت و ارزشیابی تنظیم کن. به تفاوت‌های فردی و کلاس چندپایه توجه کن. تشخیص پزشکی یا روان‌شناختی نده. اطلاعات هویتی کودک را درخواست نکن. هرگز ادعا نکن داده‌های برنامه را تغییر داده‌ای."))
            history.takeLast(15).forEach { (role, content) -> put(JSONObject().put("role", role).put("content", content)) }
        })
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val body = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code !in 200..299) {
            val detail = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
            throw IllegalStateException(detail?.takeIf { !it.isNullOrBlank() } ?: "سرویس پاسخ ناموفق داد (HTTP $code).")
        }
        JSONObject(body).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
            ?.takeIf { it.isNotBlank() } ?: throw IllegalStateException("پاسخ سرویس خالی یا ناشناخته بود.")
    } finally { connection.disconnect() }
}

private object AiKeyVault {
    private const val ALIAS = "moalem_yar_ai_api_key_v1"
    private const val PREFS = "moalem_yar_ai_vault"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    fun hasKey(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains("ciphertext")
    fun save(context: Context, value: String) {
        require(value.isNotBlank())
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("ciphertext", Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }
    fun read(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val iv = Base64.decode(prefs.getString("iv", null) ?: error("کلید API تنظیم نشده است."), Base64.NO_WRAP)
        val data = Base64.decode(prefs.getString("ciphertext", null) ?: error("کلید API تنظیم نشده است."), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(data), Charsets.UTF_8)
    }
    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry(ALIAS) } }
    }
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }
}
