package ru.kumgk.schedule

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class AiModeOption(
    val apiId: String,
    val label: String,
    val icon: ImageVector,
    val placeholder: String,
    val hint: String,
    val prompts: List<String>,
) {
    SCHEDULE(
        apiId = "schedule",
        label = "Расписание",
        icon = Icons.Rounded.CalendarToday,
        placeholder = "Спросите про пары, кабинеты или перемены…",
        hint = "Отвечает по актуальному расписанию и свободным аудиториям",
        prompts = listOf(
            "Сделай краткую сводку моего дня",
            "Какие кабинеты сейчас свободны?",
            "Есть ли переходы между корпусами?",
            "Когда закончится учебный день?",
        ),
    ),
    SOLVE(
        apiId = "solve",
        label = "Задачи",
        icon = Icons.Rounded.Calculate,
        placeholder = "Введите условие задачи или прикрепите фото…",
        hint = "Пошаговое решение по фото доски, тетради или тексту",
        prompts = listOf(
            "Реши задачу с фото пошагово",
            "Объясни решение простыми словами",
            "Проверь, нет ли ошибки в решении",
        ),
    ),
    SUMMARY(
        apiId = "summary",
        label = "Конспект",
        icon = Icons.Rounded.Description,
        placeholder = "Вставьте текст конспекта или прикрепите фото…",
        hint = "Сокращает длинные лекции и фото записей в тезисы",
        prompts = listOf(
            "Сократи конспект в главные тезисы",
            "Выдели определения и формулы",
            "Сделай короткий план лекции",
        ),
    ),
    QUIZ(
        apiId = "quiz",
        label = "Шпаргалка",
        icon = Icons.Rounded.MenuBook,
        placeholder = "Вставьте тему, конспект или фото для подготовки…",
        hint = "Делает короткую шпаргалку и вопросы для самопроверки",
        prompts = listOf(
            "Сделай шпаргалку и 5 вопросов с ответами",
            "Составь тест по этому конспекту",
        ),
    ),
}

private data class AiChatMsg(
    val id: String,
    val role: String,
    val text: String,
    val mode: String,
    val hasImage: Boolean = false,
)

private data class AiAttachedPhoto(
    val base64: String,
    val bitmap: Bitmap,
    val sizeKb: Int,
)

private const val AI_PREFS = "kgk_ai"
private const val AI_HISTORY_KEY = "history_v1"
private const val MAX_HISTORY = 20

private fun loadAiHistory(ctx: Context): List<AiChatMsg> {
    return try {
        val raw = ctx.getSharedPreferences(AI_PREFS, Context.MODE_PRIVATE).getString(AI_HISTORY_KEY, null)
            ?: return emptyList()
        val arr = JSONArray(raw)
        val out = mutableListOf<AiChatMsg>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            val role = o.optString("role")
            val text = o.optString("text")
            val mode = o.optString("mode", "schedule")
            if (id.isNotBlank() && (role == "user" || role == "assistant") && text.isNotBlank()) {
                out.add(AiChatMsg(id, role, text, mode, o.optBoolean("hasImage", false)))
            }
        }
        out.takeLast(MAX_HISTORY)
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveAiHistory(ctx: Context, messages: List<AiChatMsg>) {
    try {
        val arr = JSONArray()
        for (m in messages.takeLast(MAX_HISTORY)) {
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("role", m.role)
                    .put("text", m.text)
                    .put("mode", m.mode)
                    .put("hasImage", m.hasImage),
            )
        }
        ctx.getSharedPreferences(AI_PREFS, Context.MODE_PRIVATE).edit()
            .putString(AI_HISTORY_KEY, arr.toString())
            .apply()
    } catch (_: Exception) {
    }
}

private fun compressPhotoForAi(ctx: Context, uri: Uri): AiAttachedPhoto? {
    val rawBytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
    val longest = max(bounds.outWidth, bounds.outHeight)
    var sample = 1
    while (longest / sample > 2400) sample *= 2

    val decoded = BitmapFactory.decodeByteArray(
        rawBytes,
        0,
        rawBytes.size,
        BitmapFactory.Options().apply { inSampleSize = sample },
    ) ?: return null

    val exifRot = try {
        val exif = ExifInterface(rawBytes.inputStream())
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } catch (_: Exception) {
        0f
    }

    val rotated = if (exifRot != 0f) {
        val m = Matrix().apply { postRotate(exifRot) }
        val r = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
        if (r != decoded) decoded.recycle()
        r
    } else decoded

    val maxSide = 1280
    val scale = (maxSide.toFloat() / max(rotated.width, rotated.height).coerceAtLeast(1)).coerceAtMost(1f)
    val scaled = if (scale < 1f) {
        val w = (rotated.width * scale).roundToInt().coerceAtLeast(1)
        val h = (rotated.height * scale).roundToInt().coerceAtLeast(1)
        val s = Bitmap.createScaledBitmap(rotated, w, h, true)
        if (s != rotated) rotated.recycle()
        s
    } else rotated

    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
    if (out.size() > 1_400_000) {
        out.reset()
        scaled.compress(Bitmap.CompressFormat.JPEG, 60, out)
    }
    val jpegBytes = out.toByteArray()
    if (jpegBytes.size > 1_500_000) {
        scaled.recycle()
        return null
    }
    val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
    return AiAttachedPhoto(
        base64 = b64,
        bitmap = scaled,
        sizeKb = (jpegBytes.size / 1024).coerceAtLeast(1),
    )
}

@Composable
fun AiScreen(
    ctx: Context,
    scheduleContext: String,
    entityLabel: String,
) {
    val c = LocalKgkColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var mode by remember { mutableStateOf(AiModeOption.SCHEDULE) }
    var messages by remember { mutableStateOf(loadAiHistory(ctx)) }
    var input by remember { mutableStateOf("") }
    var attachedPhoto by remember { mutableStateOf<AiAttachedPhoto?>(null) }
    var loading by remember { mutableStateOf(false) }
    var photoBusy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var copiedId by remember { mutableStateOf("") }

    LaunchedEffect(messages.size, loading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size + 2).coerceAtLeast(0))
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                photoBusy = true
                errorMsg = ""
                val prepared = withContext(Dispatchers.IO) {
                    runCatching { compressPhotoForAi(ctx, uri) }.getOrNull()
                }
                photoBusy = false
                if (prepared != null) {
                    attachedPhoto = prepared
                    if (mode == AiModeOption.SCHEDULE) mode = AiModeOption.SOLVE
                } else {
                    errorMsg = "Не удалось подготовить фото (попробуйте другое изображение)."
                }
            }
        }
    }

    fun send(overrideText: String? = null) {
        val prompt = (overrideText ?: input).trim()
        val photo = attachedPhoto
        if (loading || (prompt.isEmpty() && photo == null)) return

        val finalPrompt = prompt.ifEmpty { "Разбери это фото." }
        val userMsg = AiChatMsg(
            id = "u-${System.currentTimeMillis()}",
            role = "user",
            text = finalPrompt,
            mode = mode.apiId,
            hasImage = photo != null,
        )
        val historySlice = messages.filter { it.mode == mode.apiId }.takeLast(6)
            .map { it.role to it.text }

        errorMsg = ""
        loading = true
        input = ""
        attachedPhoto = null
        val updated = (messages + userMsg).takeLast(MAX_HISTORY)
        messages = updated
        saveAiHistory(ctx, updated)

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                AiClient.ask(
                    mode = mode.apiId,
                    message = finalPrompt,
                    scheduleContext = if (mode == AiModeOption.SCHEDULE) scheduleContext else null,
                    history = historySlice,
                    imageBase64 = photo?.base64,
                    imageMimeType = if (photo != null) "image/jpeg" else null,
                )
            }
            loading = false
            result.onSuccess { reply ->
                val botMsg = AiChatMsg(
                    id = "a-${System.currentTimeMillis()}",
                    role = "assistant",
                    text = reply,
                    mode = mode.apiId,
                )
                val next = (messages + botMsg).takeLast(MAX_HISTORY)
                messages = next
                saveAiHistory(ctx, next)
            }.onFailure { err ->
                errorMsg = err.message ?: "Не удалось связаться с ИИ."
                if (overrideText == null) input = prompt
                if (photo != null) attachedPhoto = photo
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "ИИ-помощник",
                                style = MaterialTheme.typography.headlineMedium,
                                color = c.text,
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = c.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (mode == AiModeOption.SCHEDULE && entityLabel.isNotBlank()) {
                                "Контекст: $entityLabel"
                            } else {
                                mode.hint
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }
                    if (messages.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier.clickable {
                                messages = emptyList()
                                errorMsg = ""
                                saveAiHistory(ctx, emptyList())
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Delete, null, tint = c.textSecondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Очистить", style = MaterialTheme.typography.labelSmall, color = c.text)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AiModeOption.values().forEach { opt ->
                        val selected = mode == opt
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) c.text else c.surface,
                            border = BorderStroke(1.dp, if (selected) c.text else c.border),
                            modifier = Modifier.clickable {
                                mode = opt
                                errorMsg = ""
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = opt.icon,
                                    contentDescription = null,
                                    tint = if (selected) c.bg else c.text,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = if (selected) c.bg else c.text,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    mode.prompts.forEach { prompt ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.accentSoft,
                            modifier = Modifier.clickable(enabled = !loading) { send(prompt) },
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                                color = c.accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            if (messages.isEmpty() && !loading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Чем помочь?", style = MaterialTheme.typography.titleMedium, color = c.text)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Отвечаю по расписанию и свободным аудиториям, решаю задачи пошагово, сокращаю конспекты и разбираю фото тетради или доски.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary,
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                if (msg.role == "user") {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = c.primaryBtnBg,
                            modifier = Modifier.padding(start = 32.dp),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                if (msg.hasImage) {
                                    Text(
                                        text = "Фото прикреплено",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.primaryBtnText.copy(alpha = 0.85f),
                                    )
                                    Spacer(Modifier.height(3.dp))
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.primaryBtnText,
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.fillMaxWidth().padding(end = 10.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = c.accent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Gemini", style = MaterialTheme.typography.labelSmall, color = c.accent)
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("AI", msg.text))
                                            copiedId = msg.id
                                            scope.launch {
                                                delay(1800)
                                                if (copiedId == msg.id) copiedId = ""
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        if (copiedId == msg.id) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        null,
                                        tint = if (copiedId == msg.id) c.accent else c.textSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (copiedId == msg.id) "Скопировано" else "Копировать",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (copiedId == msg.id) c.accent else c.textSecondary,
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = msg.text.replace("**", ""),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                color = c.text,
                            )
                        }
                    }
                }
            }

            if (loading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, c.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = c.accent)
                            Spacer(Modifier.width(10.dp))
                            Text("Готовлю ответ…", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        }
                    }
                }
            }

            if (errorMsg.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.alertSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.alert,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }

        // Composer card anchored cleanly above the floating bottom dock
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 92.dp),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                attachedPhoto?.let { photo ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surfaceMuted)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            bitmap = photo.bitmap.asImageBitmap(),
                            contentDescription = "Прикреплённое фото",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Фото готово", style = MaterialTheme.typography.labelLarge, color = c.text)
                            Text("Сжато до ${photo.sizeKb} КБ", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c.surface)
                                .clickable { attachedPhoto = null },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, "Убрать", tint = c.text, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp, max = 96.dp)) {
                    if (input.isEmpty()) {
                        Text(
                            text = mode.placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { if (it.length <= 8000) input = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.surfaceMuted,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.clickable(enabled = !photoBusy && !loading) {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Image, null, tint = c.text, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (photoBusy) "Сжатие…" else "Фото",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = c.text,
                            )
                        }
                    }

                    Button(
                        onClick = { send() },
                        enabled = !loading && (input.isNotBlank() || attachedPhoto != null),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.primaryBtnBg,
                            contentColor = c.primaryBtnText,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Отправить", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
