package ru.kumgk.schedule

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class AppTab(val label: String, val icon: ImageVector) {
    SCHEDULE("Сегодня", Icons.Rounded.CalendarToday),
    GROUPS("Группы", Icons.Rounded.Groups),
    DIRECTORY("Поиск", Icons.Rounded.Search),
    BELLS("Звонки", Icons.Rounded.Schedule),
    AI("ИИ", Icons.Rounded.AutoAwesome),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KgkApp(this)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KgkApp(ctx: Context) {
    val prefs = remember { ctx.getSharedPreferences("kgk", Context.MODE_PRIVATE) }
    val notesPrefs = remember { ctx.getSharedPreferences("kgk_notes", Context.MODE_PRIVATE) }
    val clipboard = LocalClipboardManager.current

    var isDark by remember { mutableStateOf(prefs.getString("theme_v2", "light") == "dark") }
    var selectedPalette by remember { mutableStateOf(AppPalette.fromId(prefs.getString("palette", "blue"))) }
    var teacherSession by remember { mutableStateOf(TeacherAuthClient.savedTeacher(ctx)) }
    var userRole by remember {
        mutableStateOf(
            if (prefs.getString("role", "STUDENT") == "TEACHER" && teacherSession != null) {
                UserRole.TEACHER
            } else {
                UserRole.STUDENT
            },
        )
    }
    var selectedGroup by remember { mutableStateOf(prefs.getString("group", null)) }
    var selectedTeacher by remember { mutableStateOf(teacherSession ?: prefs.getString("teacher", null)) }
    var favoriteGroups by remember {
        mutableStateOf(
            prefs.getString("favorites", "").orEmpty()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() },
        )
    }
    var favoriteTeachers by remember {
        mutableStateOf(
            prefs.getString("fav_teachers", "").orEmpty()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() },
        )
    }
    var notesMap by remember {
        mutableStateOf(
            notesPrefs.all.entries
                .mapNotNull { (k, v) -> (v as? String)?.let { k to it } }
                .toMap(),
        )
    }
    var fetchedAtMs by remember { mutableLongStateOf(prefs.getLong("at", 0L)) }
    var publication by remember { mutableStateOf<List<Schedule>>(emptyList()) }
    var sessionPublication by remember { mutableStateOf<SessionPublication?>(null) }
    var sessionLoading by remember { mutableStateOf(false) }
    var sessionGeneration by remember { mutableIntStateOf(0) }
    var selectedDate by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var explicitDateScope by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }

    var activeTab by remember { mutableStateOf(AppTab.SCHEDULE) }
    var loading by remember { mutableStateOf(false) }
    var isOffline by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var showGroupSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showTeacherLoginDialog by remember { mutableStateOf(false) }
    var noticeTarget by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var noticeFeedback by remember { mutableStateOf("") }

    var directoryQuery by remember { mutableStateOf("") }
    var directoryFilter by remember { mutableStateOf(DirFilter.ALL) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val collegeToday = java.time.Instant.ofEpochMilli(nowMillis).atZone(Parser.collegeZone).toLocalDate()
    val allGroupNames = remember(publication, sessionPublication) {
        (publication.flatMap { it.groups.keys } + sessionPublication?.groups.orEmpty()).distinct().sorted()
    }
    val activeGroupName = remember(selectedGroup, allGroupNames) { selectedGroup ?: allGroupNames.firstOrNull() }
    val globalCalendar = activeTab == AppTab.GROUPS || activeTab == AppTab.DIRECTORY
    val dateScope = if (globalCalendar) "directory" else if (userRole == UserRole.STUDENT) "student:" + selectedGroup.orEmpty()
        else "teacher:" + (selectedTeacher ?: teacherSession).orEmpty()
    val requestedDate = selectedDate?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
    val calendarSelection = remember(publication, sessionPublication, collegeToday, userRole, selectedGroup,
        requestedDate, explicitDateScope, dateScope, globalCalendar) {
        NativeInsights.calendarSelection(userRole, selectedGroup, requestedDate, explicitDateScope == dateScope,
            collegeToday, publication, sessionPublication, globalSessionDates=globalCalendar)
    }
    val chosenDate = calendarSelection.chosenDate
    val availableDates = calendarSelection.availableDates
    // Drop a previous profile's automatic session-only choice. Explicit taps in the current
    // profile (for example an unpublished weekday in the weekly view) remain navigable.
    val hasCalendarPublication = publication.isNotEmpty() || sessionPublication != null
    LaunchedEffect(requestedDate, chosenDate, dateScope, hasCalendarPublication) {
        if (hasCalendarPublication && requestedDate != null && requestedDate != chosenDate && selectedDate == requestedDate.toString()) {
            selectedDate = null
            explicitDateScope = null
        }
    }
    fun openCalendarDate(date: String) {
        selectedDate = date
        explicitDateScope = dateScope
    }
    val schedule = remember(publication, sessionPublication, chosenDate) {
        publication.firstOrNull { it.date == chosenDate } ?: if (publication.isEmpty() && sessionPublication == null) null else Schedule(chosenDate,
            chosenDate.format(java.time.format.DateTimeFormatter.ofPattern("dd MMMM yyyy", java.util.Locale.forLanguageTag("ru"))),
            chosenDate.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.forLanguageTag("ru")), emptyList(), emptyMap())
    }


    var notifyEnabled by remember { mutableStateOf(ScheduleNotifier.isEnabled(ctx)) }
    var notifyHint by remember { mutableStateOf("") }
    var newDayBanner by remember { mutableStateOf("") }
    var diffRefreshTick by remember { mutableIntStateOf(0) }
    var copiedDay by remember { mutableStateOf(false) }

    var customBgBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var bgDimPct by remember { mutableIntStateOf(prefs.getInt("bg_dim_pct", 62).coerceIn(15, 92)) }
    var bgBlurDp by remember { mutableIntStateOf(prefs.getInt("bg_blur_dp", 2).coerceIn(0, 16)) }
    var showBgDialog by remember { mutableStateOf(false) }
    var bgBusy by remember { mutableStateOf(false) }
    var bgError by remember { mutableStateOf("") }

    val scheduleListState = rememberLazyListState()
    LaunchedEffect(chosenDate) { scheduleListState.scrollToItem(0) }
    val scope = rememberCoroutineScope()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                bgBusy = true
                bgError = ""
                val loaded = withContext(Dispatchers.IO) {
                    CustomBackgroundStore.saveFromUri(ctx, uri)
                }
                bgBusy = false
                if (loaded != null) {
                    customBgBitmap = loaded
                } else {
                    bgError = "Не удалось загрузить выбранное фото"
                }
            }
        }
    }

    val notifyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            ScheduleNotifier.setEnabled(ctx, true)
            notifyEnabled = true
            notifyHint = "Уведомления включены · проверка каждые 30 мин"
            ScheduleNotifier.showNotification(
                ctx,
                "Уведомления КГК включены",
                "Сообщим, когда появится новый день или замены в расписании.",
            )
        } else {
            ScheduleNotifier.setEnabled(ctx, false)
            notifyEnabled = false
            notifyHint = "Разрешите уведомления в настройках телефона, чтобы получать оповещения."
        }
    }

    fun toggleTheme() {
        val next = !isDark
        isDark = next
        prefs.edit().putString("theme_v2", if (next) "dark" else "light").apply()
    }

    fun selectPalette(p: AppPalette) {
        selectedPalette = p
        prefs.edit().putString("palette", p.id).apply()
    }

    fun toggleNotifications() {
        notifyHint = ""
        if (notifyEnabled) {
            ScheduleNotifier.setEnabled(ctx, false)
            notifyEnabled = false
            notifyHint = "Уведомления об обновлениях отключены."
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ScheduleNotifier.hasNotificationPermission(ctx)
        ) {
            notifyPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ScheduleNotifier.setEnabled(ctx, true)
            notifyEnabled = true
            notifyHint = "Уведомления включены · проверка каждые 30 мин"
        }
    }

    fun switchRole(role: UserRole) {
        if (role == UserRole.TEACHER) {
            val verified = teacherSession
            if (verified == null) {
                showTeacherLoginDialog = true
                return
            }
            if (userRole != UserRole.TEACHER || selectedTeacher != verified) explicitDateScope = null
            selectedTeacher = verified
            userRole = UserRole.TEACHER
            prefs.edit().putString("teacher", verified).putString("role", UserRole.TEACHER.name).apply()
        } else {
            if (userRole != UserRole.STUDENT) explicitDateScope = null
            userRole = UserRole.STUDENT
            prefs.edit().putString("role", UserRole.STUDENT.name).apply()
        }
        ScheduleWidgetProvider.updateAllWidgets(ctx)
    }

    fun selectGroup(group: String) {
        if (group != activeGroupName || userRole != UserRole.STUDENT) explicitDateScope = null
        selectedGroup = group
        prefs.edit().putString("group", group).apply()
        ScheduleWidgetProvider.updateAllWidgets(ctx)
    }

    fun selectTeacherProfile(teacher: String) {
        if (teacherSession == null) {
            showTeacherLoginDialog = true
            return
        }
        if (userRole != UserRole.TEACHER || selectedTeacher != teacher) explicitDateScope = null
        selectedTeacher = teacher
        userRole = UserRole.TEACHER
        prefs.edit().putString("teacher", teacher).putString("role", UserRole.TEACHER.name).apply()
        ScheduleWidgetProvider.updateAllWidgets(ctx)
    }

    fun toggleFavorite(group: String) {
        val next = if (favoriteGroups.contains(group)) {
            favoriteGroups.filter { it != group }
        } else {
            (favoriteGroups + group).take(6)
        }
        favoriteGroups = next
        prefs.edit().putString("favorites", next.joinToString("|")).apply()
    }

    fun toggleFavoriteTeacher(teacher: String) {
        val next = if (favoriteTeachers.contains(teacher)) {
            favoriteTeachers.filter { it != teacher }
        } else {
            (favoriteTeachers + teacher).take(6)
        }
        favoriteTeachers = next
        prefs.edit().putString("fav_teachers", next.joinToString("|")).apply()
    }

    fun saveNote(key: String, text: String) {
        val next = notesMap.toMutableMap()
        if (text.isBlank()) {
            next.remove(key)
            notesPrefs.edit().remove(key).apply()
        } else {
            next[key] = text
            notesPrefs.edit().putString(key, text).apply()
        }
        notesMap = next
    }

    fun loadSchedule() {
        if (loading) return
        loading = true
        sessionLoading = true
        sessionPublication = sessionPublication?.copy(current = false)
        val generation = ++sessionGeneration
        // Independent source even when ordinary rows are unavailable.
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val html = Net.fetchSession()
                    html to NativeInsights.parseSession(html, System.currentTimeMillis())
                }.getOrNull()
            }
            if (generation == sessionGeneration) {
                if (result != null) {
                    sessionPublication = result.second
                    prefs.edit().putString("session_html",result.first).putLong("session_at",result.second.fetchedAtMs).apply()
                }
                sessionLoading = false
            }
        }
        scope.launch {
            var receivedPage = false
            try {
                val html = withContext(Dispatchers.IO) { Net.fetch() }
                receivedPage = true
                val days = withContext(Dispatchers.Default) { Parser.parseDays(html) }
                val parsed = Parser.selectDay(days) ?: throw IllegalStateException("Нет датированного расписания")

                val ts = System.currentTimeMillis()
                val newDateStr = parsed.date?.toString().orEmpty()
                val prevSeenDate = prefs.getString("last_seen_date", null)
                if (newDateStr.isNotEmpty() && prevSeenDate != null && prevSeenDate != newDateStr) {
                    val wd = if (parsed.weekdayText.isNotEmpty()) " (${parsed.weekdayText})" else ""
                    newDayBanner = "Появилось расписание на ${parsed.dateText}$wd"
                }
                if (newDateStr.isNotEmpty()) {
                    prefs.edit().putString("last_seen_date", newDateStr).apply()
                }
                publication = days
                fetchedAtMs = ts
                isOffline = false
                statusMessage = ""
                prefs.edit().putString("html", html).putLong("at", ts).apply()
                withContext(Dispatchers.Default) {
                    ScheduleNotifier.checkAndNotify(ctx, parsed, postNotification = false)
                }
                diffRefreshTick += 1
                ScheduleWidgetProvider.updateAllWidgets(ctx)
            } catch (_: Exception) {
                val cached = prefs.getString("html", null)
                if (publication.isEmpty() && cached != null) {
                    publication = withContext(Dispatchers.Default) { runCatching { Parser.parseDays(cached) }.getOrDefault(emptyList()) }
                }
                isOffline = !receivedPage
                val why = if (receivedPage) "На странице колледжа не удалось разобрать расписание" else "Не удалось связаться с kumgk.ru"
                val stamp = ScheduleHelpers.formatTimestamp(prefs.getLong("at", 0L))
                statusMessage = if (publication.isEmpty()) "$why. Попробуйте обновить позже." else {
                    "$why · показана сохранённая копия" + if (stamp.isBlank()) "" else " ($stamp)"
                }
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val cached = prefs.getString("html", null)
        if (cached != null) {
            publication = withContext(Dispatchers.Default) { runCatching { Parser.parseDays(cached) }.getOrDefault(emptyList()) }
            if (publication.isNotEmpty()) statusMessage = "Сохранённая копия · проверяем обновления"
        }
        val cachedSession = prefs.getString("session_html", null)
        if (cachedSession != null) sessionPublication = withContext(Dispatchers.Default) {
            runCatching { NativeInsights.parseSession(cachedSession,prefs.getLong("session_at",0L)).copy(current=false) }.getOrNull()
        }
        loadSchedule()
        customBgBitmap = withContext(Dispatchers.IO) {
            CustomBackgroundStore.loadBitmap(ctx)
        }
        val verifiedTeacher = withContext(Dispatchers.IO) {
            TeacherAuthClient.checkSession(ctx)
        }
        teacherSession = verifiedTeacher
        if (verifiedTeacher != null) {
            selectedTeacher = verifiedTeacher
        } else if (userRole == UserRole.TEACHER) {
            userRole = UserRole.STUDENT
            prefs.edit().putString("role", UserRole.STUDENT.name).apply()
        }
        if (ScheduleNotifier.isEnabled(ctx)) {
            ScheduleNotifier.ensureChannel(ctx)
            ScheduleNotifier.schedulePeriodicSync(ctx)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    SideEffect {
        val activity = ctx as? ComponentActivity ?: return@SideEffect
        activity.enableEdgeToEdge(
            statusBarStyle = if (isDark) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            },
            navigationBarStyle = if (isDark) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            },
        )
    }

    KgkTheme(
        darkTheme = isDark,
        appPalette = selectedPalette,
        hasCustomBg = customBgBitmap != null,
    ) {
        val c = LocalKgkColors.current
        val hasCustomBg = customBgBitmap != null
        val isDefaultPreview = selectedGroup == null && activeGroupName != null
        val allTeachers = remember(schedule) {
            ScheduleHelpers.buildDirectoryIndex(schedule).first.map { it.name }
        }
        val activeEntity = if (userRole == UserRole.TEACHER) {
            selectedTeacher?.takeIf { it.isNotEmpty() } ?: teacherSession ?: allTeachers.firstOrNull().orEmpty()
        } else {
            activeGroupName.orEmpty()
        }
        val diffDateKey = schedule?.date?.toString() ?: schedule?.dateText.orEmpty().ifEmpty { "nodate" }
        val verifiedDiff = NativeInsights.canTrack(schedule, activeEntity, userRole, nowMillis, fetchedAtMs, isOffline || loading || statusMessage.isNotEmpty())
        val scheduleDiffResult = remember(schedule, userRole, activeEntity, diffRefreshTick, verifiedDiff, fetchedAtMs) {
            val sch = schedule
            if (sch == null || !verifiedDiff) {
                ScheduleDiffResult()
            } else {
                val slots = if (userRole == UserRole.TEACHER) {
                    ScheduleHelpers.buildTeacherSlots(sch, activeEntity)
                } else {
                    sch.groups[activeEntity].orEmpty()
                }
                ScheduleSnapshotStore.recordAndCompute(ctx, diffDateKey, userRole, activeEntity, slots).first
            }
        }

        val inf = rememberInfiniteTransition(label = "headerRefreshSpin")
        val spinDeg by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "spinDeg",
        )

        val currentActiveLessons = remember(schedule, userRole, activeGroupName, selectedTeacher) {
            val sch = schedule ?: return@remember emptyList()
            val raw = if (userRole == UserRole.TEACHER) {
                ScheduleHelpers.buildTeacherSlots(sch, activeEntity)
            } else {
                sch.groups[activeGroupName.orEmpty()]
            }
            if (raw != null) ScheduleHelpers.getVisibleSlots(raw).filter { !it.isEmpty } else emptyList()
        }

        fun copyDaySchedule() {
            val sch = schedule ?: return
            if (currentActiveLessons.isEmpty()) return
            val wd = if (sch.weekdayText.isNotEmpty()) " (${sch.weekdayText})" else ""
            val header = if (userRole == UserRole.TEACHER) {
                "Расписание преподавателя $activeEntity на ${sch.dateText}$wd:"
            } else {
                "Расписание ${activeGroupName.orEmpty()} на ${sch.dateText}$wd:"
            }
            val lines = currentActiveLessons.map { l ->
                val who = if (userRole == UserRole.TEACHER) l.groups else l.teachers
                val meta = (who + listOf(l.rawRoom)).filter { it.isNotEmpty() }.joinToString(", ")
                val pLabel = ScheduleHelpers.formatPairTitle(l.pairNumber, l.label)
                "$pLabel (${l.timeSpan}) · ${l.title}" + if (meta.isNotEmpty()) " ($meta)" else ""
            }
            clipboard.setText(AnnotatedString((listOf(header) + lines).joinToString("\n")))
            copiedDay = true
            scope.launch {
                delay(2000)
                copiedDay = false
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bg),
        ) {
            customBgBitmap?.let { bgBmp ->
                Image(
                    bitmap = bgBmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (bgBlurDp > 0) Modifier.blur(bgBlurDp.dp) else Modifier),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(c.bg.copy(alpha = bgDimPct / 100f)),
                )
            }

            Scaffold(
                containerColor = if (hasCustomBg) Color.Transparent else c.bg,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    val dateLine = remember(schedule) {
                        val parts = listOfNotNull(
                            schedule?.weekdayText?.takeIf { it.isNotEmpty() },
                            schedule?.dateText?.takeIf { it.isNotEmpty() },
                        )
                        if (parts.isNotEmpty()) parts.joinToString(", ") else "Расписание"
                    }
                    val courseNum = remember(activeGroupName, schedule, userRole) {
                        if (userRole == UserRole.STUDENT && activeGroupName != null) {
                            ScheduleHelpers.getCourseNumber(activeGroupName, schedule?.date)
                        } else null
                    }
                    val subtitleText = buildString {
                        append(
                            when {
                                userRole == UserRole.TEACHER -> "Преподаватель"
                                courseNum != null -> "$courseNum курс"
                                else -> "Группа"
                            },
                        )
                        append(", ")
                        append(dateLine)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (hasCustomBg) c.bg.copy(alpha = 0.84f) else c.bg.copy(alpha = 0.94f))
                            .statusBarsPadding(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.gerb),
                                contentDescription = "Герб ГАПОУ КГК",
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { activeTab = AppTab.SCHEDULE },
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showGroupSheet = true }
                                    .padding(vertical = 2.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = activeEntity.ifEmpty { "Выберите группу" },
                                        fontFamily = ManropeFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = if (userRole == UserRole.TEACHER) 16.sp else 19.sp,
                                        color = c.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = c.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = c.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = !loading) { loadSchedule() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Обновить расписание",
                                    tint = c.text,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .rotate(if (loading) spinDeg else 0f),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { showSettingsSheet = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Настройки",
                                    tint = c.text,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }

                        if (activeTab == AppTab.SCHEDULE || globalCalendar) {
                            CalendarRail(availableDates, chosenDate) { openCalendarDate(it) }
                        }
                        if (loading && schedule != null) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp),
                                color = c.accent,
                                trackColor = c.border,
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding()),
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            (fadeIn(tween(220, easing = EditorialEasing)) +
                                slideInVertically(tween(220, easing = EditorialEasing)) { it / 40 })
                                .togetherWith(fadeOut(tween(150)))
                        },
                        label = "tabTransition",
                    ) { tab ->
                        when (tab) {
                            AppTab.SCHEDULE -> ScheduleScreen(
                                schedule = schedule,
                                groupName = activeGroupName,
                                isDefaultPreview = isDefaultPreview,
                                favoriteGroups = favoriteGroups,
                                fetchedAtMs = fetchedAtMs,
                                nowMillis = nowMillis,
                                loading = loading,
                                isOffline = isOffline,
                                statusMessage = statusMessage,
                                onRefresh = { loadSchedule() },
                                onSelectGroup = { selectGroup(it) },
                                onOpenGroupPicker = { showGroupSheet = true },
                                onOpenTeacher = { teacher ->
                                    directoryQuery = teacher
                                    directoryFilter = DirFilter.TEACHERS
                                    activeTab = AppTab.DIRECTORY
                                },
                                onOpenRoom = { room ->
                                    directoryQuery = room
                                    directoryFilter = DirFilter.ROOMS
                                    activeTab = AppTab.DIRECTORY
                                },
                                userRole = userRole,
                                teacherName = selectedTeacher,
                                teacherSession = teacherSession,
                                favoriteTeachers = favoriteTeachers,
                                notesMap = notesMap,
                                onSelectTeacherProfile = { selectTeacherProfile(it) },
                                onSaveNote = { k, v -> saveNote(k, v) },
                                onOpenGroupFromTeacher = { g ->
                                    selectGroup(g)
                                    switchRole(UserRole.STUDENT)
                                },
                                notifyHint = notifyHint,
                                onClearNotifyHint = { notifyHint = "" },
                                newDayBanner = newDayBanner,
                                onDismissNewDayBanner = { newDayBanner = "" },
                                scheduleDiff = scheduleDiffResult,
                                onDismissDiff = {
                                    ScheduleSnapshotStore.dismissDiff(ctx, diffDateKey, userRole, activeEntity)
                                    diffRefreshTick += 1
                                },
                                onOpenNoticeComposer = { grp, pairNum ->
                                    noticeFeedback = ""
                                    noticeTarget = grp to pairNum
                                },
                                noticeFeedback = noticeFeedback,
                                onClearNoticeFeedback = { noticeFeedback = "" },
                                listState = scheduleListState,
                                publication = publication,
                                sessions = sessionPublication,
                                sessionLoading = sessionLoading,
                                onChooseDate = { openCalendarDate(it) },
                                onSwipeDay = { delta -> availableDates.getOrNull(availableDates.indexOf(chosenDate) + delta)?.let { openCalendarDate(it.toString()) } },
                            )

                            AppTab.GROUPS -> GroupsScreen(
                                schedule = schedule,
                                selectedGroup = activeGroupName,
                                favoriteGroups = favoriteGroups,
                                publishedGroups = allGroupNames,
                                sessions = sessionPublication,
                                onSelectGroup = { g ->
                                    selectGroup(g)
                                    selectedDate = NativeInsights.chooseGroupDate(g, chosenDate, collegeToday, publication, sessionPublication).toString()
                                    switchRole(UserRole.STUDENT)
                                    activeTab = AppTab.SCHEDULE
                                },
                                onToggleFavorite = { toggleFavorite(it) },
                            )

                            AppTab.DIRECTORY -> DirectoryScreen(
                                schedule = schedule,
                                initialQuery = directoryQuery,
                                initialFilter = directoryFilter,
                                allGroups = allGroupNames,
                                nowMillis = nowMillis,
                                fetchedAtMs = fetchedAtMs,
                                isOffline = isOffline || loading || statusMessage.isNotEmpty(),
                                sessions = sessionPublication,
                                onJumpToGroup = { g ->
                                    selectGroup(g)
                                    selectedDate = NativeInsights.chooseGroupDate(g, chosenDate, collegeToday, publication, sessionPublication).toString()
                                    switchRole(UserRole.STUDENT)
                                    activeTab = AppTab.SCHEDULE
                                },
                                onClearInitialQuery = { directoryQuery = "" },
                            )

                            AppTab.BELLS -> BellsScreen(
                                schedule = schedule,
                                nowMillis = nowMillis,
                            )
                            AppTab.AI -> {
                                val aiEntity = (if (userRole == UserRole.TEACHER) selectedTeacher else activeGroupName).orEmpty()
                                val aiContext = remember(schedule, userRole, aiEntity, nowMillis, sessionPublication, fetchedAtMs, loading, isOffline, statusMessage) {
                                    val sc = schedule
                                    if (sc == null) {
                                        "Расписание ещё не загружено."
                                    } else if (aiEntity.isBlank()) {
                                        "Группа или преподаватель не выбраны."
                                    } else {
                                        val isTeacher = userRole == UserRole.TEACHER
                                        val slots = if (isTeacher) {
                                            ScheduleHelpers.buildTeacherSlots(sc, aiEntity)
                                        } else {
                                            sc.groups[aiEntity].orEmpty()
                                        }
                                        val lessons = slots.filter { !it.isEmpty }
                                        val nowTime = java.time.Instant.ofEpochMilli(nowMillis)
                                            .atZone(Parser.collegeZone)
                                            .toLocalTime()
                                        val clock = "%02d:%02d".format(nowTime.hour, nowTime.minute)
                                        val lines = mutableListOf(
                                            "Дата: ${sc.dateText} (${sc.weekdayText}), текущее время: $clock.",
                                            if (isTeacher) "Роль: преподаватель $aiEntity." else "Роль: студент, группа $aiEntity.",
                                        )
                                        if (lessons.isEmpty()) {
                                            lines.add("В обычном расписании пар не указано. Это не подтверждает выходной: экзамены и практика публикуются отдельно. Сессия: ${Parser.SESSION_URL}")
                                        } else {
                                            lines.add("Пары:")
                                            for (l in lessons) {
                                                val meta = if (isTeacher) {
                                                    listOf(l.groups.joinToString(", "), l.rawRoom).filter { it.isNotBlank() }.joinToString(" · ")
                                                } else {
                                                    listOf(l.teachers.joinToString(", "), l.rawRoom).filter { it.isNotBlank() }.joinToString(" · ")
                                                }
                                                val suffix = if (meta.isNotBlank()) " — $meta" else ""
                                                lines.add("- ${ScheduleHelpers.formatPairTitle(l.pairNumber, l.label)} (${l.timeSpan}): ${l.title}$suffix")
                                            }
                                        }
                                        val nowMins = nowTime.hour * 60 + nowTime.minute
                                        val nowPair = lessons.firstOrNull { l ->
                                            val sp = ScheduleHelpers.parseSpanMinutes(l.timeSpan)
                                            sp != null && nowMins in sp.first until sp.second
                                        }?.pairNumber ?: lessons.firstOrNull { l ->
                                            val sp = ScheduleHelpers.parseSpanMinutes(l.timeSpan)
                                            sp != null && nowMins < sp.first
                                        }?.pairNumber ?: sc.bells.firstOrNull { b ->
                                            val sp = ScheduleHelpers.parseSpanMinutes(b.timeSpan)
                                            sp != null && nowMins in sp.first until sp.second
                                        }?.pairNumber ?: sc.bells.firstOrNull()?.pairNumber ?: 1
                                        val free = NativeInsights.verifiedFreeRooms(sc, nowPair, nowMillis, fetchedAtMs, isOffline || loading || statusMessage.isNotBlank(), sessionPublication)
                                        if (free.isNotEmpty()) {
                                            val roomList = free.take(18).joinToString(", ") { (r, b) ->
                                                listOf(r, b).filter { it.isNotBlank() }.joinToString(" ")
                                            }
                                            lines.add("Кабинеты без указанной обычной пары (действительная занятость неизвестна) на ${ScheduleHelpers.formatPairTitle(nowPair)} (${free.size}): $roomList.")
                                        }
                                        lines.joinToString("\n").take(5800)
                                    }
                                }
                                AiScreen(
                                    ctx = ctx,
                                    scheduleContext = aiContext,
                                    entityLabel = aiEntity,
                                )
                            }
                        }
                    }
                }
            }

            // Floating pill-rounded Bottom Dock matching kumkgk-web
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.border),
                    shadowElevation = 8.dp,
                    modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        AppTab.values().forEach { tab ->
                            val selected = activeTab == tab
                            val tint = if (selected) c.accentActiveText else c.textSecondary
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(17.dp))
                                    .background(if (selected) c.accentActiveBg else Color.Transparent)
                                    .clickable {
                                        activeTab = tab
                                        if (tab == AppTab.SCHEDULE) {
                                            scope.launch { scheduleListState.animateScrollToItem(0) }
                                        }
                                    }
                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = tint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (showSettingsSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showSettingsSheet = false },
                    sheetState = sheetState,
                    containerColor = c.bg,
                    contentColor = c.text,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    dragHandle = null,
                ) {
                    SettingsSheetContent(
                        selectedPalette = selectedPalette,
                        isDark = isDark,
                        hasCustomBg = hasCustomBg,
                        notifyEnabled = notifyEnabled,
                        hasLessons = currentActiveLessons.isNotEmpty(),
                        copiedDay = copiedDay,
                        isTeacherMode = userRole == UserRole.TEACHER,
                        teacherSession = teacherSession,
                        statusHint = notifyHint,
                        onSelectPalette = { selectPalette(it) },
                        onToggleTheme = { toggleTheme() },
                        onOpenBgPicker = {
                            showSettingsSheet = false
                            showBgDialog = true
                        },
                        onToggleNotifications = { toggleNotifications() },
                        onCopyDay = { copyDaySchedule() },
                        onSwitchToStudent = {
                            switchRole(UserRole.STUDENT)
                            showSettingsSheet = false
                        },
                        onSwitchToTeacher = {
                            showSettingsSheet = false
                            switchRole(UserRole.TEACHER)
                        },
                        onLogoutTeacher = {
                            showSettingsSheet = false
                            scope.launch {
                                withContext(Dispatchers.IO) { TeacherAuthClient.logout(ctx) }
                                teacherSession = null
                                if (userRole == UserRole.TEACHER) {
                                    userRole = UserRole.STUDENT
                                    prefs.edit().putString("role", UserRole.STUDENT.name).apply()
                                    ScheduleWidgetProvider.updateAllWidgets(ctx)
                                }
                            }
                        },
                        onDismiss = { showSettingsSheet = false },
                    )
                }
            }

            if (showGroupSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showGroupSheet = false },
                    sheetState = sheetState,
                    containerColor = c.bg,
                    contentColor = c.text,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    dragHandle = null,
                ) {
                    GroupPickerSheetContent(
                        schedule = schedule,
                        initialRole = userRole,
                        teacherSession = teacherSession,
                        selectedGroup = activeGroupName,
                        selectedTeacher = selectedTeacher,
                        favoriteGroups = favoriteGroups,
                        publishedGroups = allGroupNames,
                        sessions = sessionPublication,
                        onSelectGroup = { g ->
                            selectGroup(g)
                            selectedDate = NativeInsights.chooseGroupDate(g, chosenDate, collegeToday, publication, sessionPublication).toString()
                            switchRole(UserRole.STUDENT)
                            showGroupSheet = false
                        },
                        onSelectTeacher = { t ->
                            selectTeacherProfile(t)
                            showGroupSheet = false
                        },
                        onRequireTeacherLogin = {
                            showGroupSheet = false
                            showTeacherLoginDialog = true
                        },
                        onToggleFavoriteGroup = { toggleFavorite(it) },
                        onDismiss = { showGroupSheet = false },
                    )
                }
            }

            if (showTeacherLoginDialog) {
                TeacherLoginDialog(
                    initialTeacher = teacherSession ?: selectedTeacher ?: APPROVED_TEACHER_ACCOUNTS.first(),
                    onSuccess = { authenticatedTeacher ->
                        teacherSession = authenticatedTeacher
                        selectedTeacher = authenticatedTeacher
                        userRole = UserRole.TEACHER
                        prefs.edit()
                            .putString("teacher", authenticatedTeacher)
                            .putString("role", UserRole.TEACHER.name)
                            .apply()
                        ScheduleWidgetProvider.updateAllWidgets(ctx)
                        showTeacherLoginDialog = false
                    },
                    onSubmitLogin = { teacher, code ->
                        withContext(Dispatchers.IO) {
                            TeacherAuthClient.login(ctx, teacher, code)
                        }
                    },
                    onDismiss = { showTeacherLoginDialog = false },
                )
            }

            val currentNoticeTarget = noticeTarget
            val canSendToday = schedule?.date == collegeToday && !isOffline && !loading && statusMessage.isEmpty() && teacherSession != null
            LaunchedEffect(canSendToday) { if (!canSendToday) noticeTarget = null }
            if (currentNoticeTarget != null && canSendToday) {
                TeacherNoticeDialog(
                    group = currentNoticeTarget.first,
                    pairNumber = currentNoticeTarget.second,
                    onSend = { msg ->
                        if (schedule?.date != java.time.LocalDate.now(Parser.collegeZone)) {
                            Result.failure(IllegalStateException("День изменился. Обновите расписание."))
                        } else withContext(Dispatchers.IO) {
                            TeacherAuthClient.sendAnnouncement(
                                ctx = ctx,
                                group = currentNoticeTarget.first,
                                pairNumber = currentNoticeTarget.second,
                                message = msg,
                            )
                        }
                    },
                    onSuccess = { feedbackMsg ->
                        noticeFeedback = feedbackMsg
                        noticeTarget = null
                    },
                    onSessionExpired = {
                        teacherSession = null
                        userRole = UserRole.STUDENT
                        prefs.edit().putString("role", UserRole.STUDENT.name).apply()
                        noticeTarget = null
                        showTeacherLoginDialog = true
                    },
                    onDismiss = { noticeTarget = null },
                )
            }

            if (showBgDialog) {
                BackgroundPickerDialog(
                    bitmap = customBgBitmap,
                    dimPct = bgDimPct,
                    blurDp = bgBlurDp,
                    busy = bgBusy,
                    error = bgError,
                    onPickPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onResetPhoto = {
                        CustomBackgroundStore.clear(ctx)
                        customBgBitmap = null
                        bgError = ""
                    },
                    onDimChange = { pct ->
                        bgDimPct = pct
                        prefs.edit().putInt("bg_dim_pct", pct).apply()
                    },
                    onBlurChange = { dpVal ->
                        bgBlurDp = dpVal
                        prefs.edit().putInt("bg_blur_dp", dpVal).apply()
                    },
                    onDismiss = { showBgDialog = false },
                )
            }
        }
    }
}

@Composable
private fun SettingsSheetContent(
    selectedPalette: AppPalette,
    isDark: Boolean,
    hasCustomBg: Boolean,
    notifyEnabled: Boolean,
    hasLessons: Boolean,
    copiedDay: Boolean,
    isTeacherMode: Boolean,
    teacherSession: String?,
    statusHint: String,
    onSelectPalette: (AppPalette) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenBgPicker: () -> Unit,
    onToggleNotifications: () -> Unit,
    onCopyDay: () -> Unit,
    onSwitchToStudent: () -> Unit,
    onSwitchToTeacher: () -> Unit,
    onLogoutTeacher: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalKgkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Настройки", style = MaterialTheme.typography.titleLarge, color = c.text)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = c.text, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Цвет приложения", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = c.text)
        Spacer(Modifier.height(8.dp))

        val paletteRows = remember { AppPalette.entries.chunked(3) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            paletteRows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { palette ->
                        val active = palette == selectedPalette
                        Surface(
                            onClick = { onSelectPalette(palette) },
                            shape = RoundedCornerShape(14.dp),
                            color = c.surface,
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) c.accent else c.border),
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Brush.linearGradient(palette.swatchColors)),
                                )
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    text = palette.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                                    color = c.text,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        SettingRowItem(
            icon = if (isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
            title = "Тёмная тема",
            value = if (isDark) "Вкл" else "Выкл",
            onClick = onToggleTheme,
        )
        HorizontalDivider(thickness = 1.dp, color = c.borderSubtle)
        SettingRowItem(
            icon = Icons.Rounded.Image,
            title = "Фон приложения",
            value = if (hasCustomBg) "Своё фото" else "Обычный",
            onClick = onOpenBgPicker,
        )
        HorizontalDivider(thickness = 1.dp, color = c.borderSubtle)
        SettingRowItem(
            icon = if (notifyEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
            title = "Уведомления об изменениях",
            value = if (notifyEnabled) "Вкл" else "Выкл",
            onClick = onToggleNotifications,
        )
        if (hasLessons) {
            HorizontalDivider(thickness = 1.dp, color = c.borderSubtle)
            SettingRowItem(
                icon = if (copiedDay) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                title = "Скопировать расписание дня",
                value = if (copiedDay) "Скопировано" else "",
                onClick = onCopyDay,
            )
        }
        HorizontalDivider(thickness = 1.dp, color = c.borderSubtle)
        if (isTeacherMode) {
            SettingRowItem(
                icon = Icons.Rounded.School,
                title = "Режим студента",
                value = "",
                onClick = onSwitchToStudent,
            )
        } else {
            SettingRowItem(
                icon = Icons.Rounded.Person,
                title = if (teacherSession != null) "Кабинет преподавателя" else "Вход для преподавателя",
                value = teacherSession.orEmpty(),
                onClick = onSwitchToTeacher,
            )
        }
        if (teacherSession != null) {
            HorizontalDivider(thickness = 1.dp, color = c.borderSubtle)
            SettingRowItem(
                icon = Icons.Rounded.Close,
                title = "Выйти из кабинета",
                value = "",
                onClick = onLogoutTeacher,
            )
        }

        if (statusHint.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(statusHint, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        }
    }
}

@Composable
private fun SettingRowItem(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    val c = LocalKgkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = c.text,
            modifier = Modifier.weight(1f),
        )
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 140.dp),
            )
        }
    }
}

@Composable
private fun TeacherLoginDialog(
    initialTeacher: String,
    onSuccess: (String) -> Unit,
    onSubmitLogin: suspend (teacher: String, code: String) -> Result<String>,
    onDismiss: () -> Unit,
) {
    val c = LocalKgkColors.current
    val scope = rememberCoroutineScope()
    var selectedName by remember {
        mutableStateOf(
            APPROVED_TEACHER_ACCOUNTS.firstOrNull { it == initialTeacher } ?: APPROVED_TEACHER_ACCOUNTS.first(),
        )
    }
    var dropdownOpen by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    fun submit() {
        val trimmed = code.trim()
        if (busy || trimmed.length < 8) return
        scope.launch {
            busy = true
            errorMsg = ""
            val res = onSubmitLogin(selectedName, trimmed)
            busy = false
            res.onSuccess { authTeacher ->
                onSuccess(authTeacher)
            }.onFailure { err ->
                errorMsg = err.message ?: "Не удалось войти"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.bg,
        titleContentColor = c.text,
        textContentColor = c.text,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Вход преподавателя", style = MaterialTheme.typography.titleLarge, color = c.text)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Выберите своё ФИО и введите личный код",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = c.text, modifier = Modifier.size(16.dp))
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Преподаватель", style = MaterialTheme.typography.labelMedium, color = c.text)
                Box {
                    Surface(
                        onClick = { dropdownOpen = true },
                        shape = RoundedCornerShape(14.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(selectedName, style = MaterialTheme.typography.bodyLarge, color = c.text)
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = dropdownOpen,
                        onDismissRequest = { dropdownOpen = false },
                        modifier = Modifier
                            .background(c.surface)
                            .heightIn(max = 300.dp),
                    ) {
                        APPROVED_TEACHER_ACCOUNTS.forEach { name ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = name,
                                        color = if (name == selectedName) c.accent else c.text,
                                        fontWeight = if (name == selectedName) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                onClick = {
                                    selectedName = name
                                    dropdownOpen = false
                                },
                            )
                        }
                    }
                }

                Text("Личный код", style = MaterialTheme.typography.labelMedium, color = c.text)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surface)
                        .border(1.dp, c.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (code.isEmpty()) {
                            Text("Введите код доступа", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        }
                        BasicTextField(
                            value = code,
                            onValueChange = { if (it.length <= 64) code = it },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { submit() }),
                            textStyle = TextStyle(
                                fontFamily = InterFamily,
                                fontSize = 15.sp,
                                color = c.text,
                            ),
                            cursorBrush = SolidColor(c.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (errorMsg.isNotEmpty()) {
                    Text(errorMsg, style = MaterialTheme.typography.bodySmall, color = c.alert)
                }

                Surface(
                    onClick = { submit() },
                    enabled = !busy && code.trim().length >= 8,
                    shape = RoundedCornerShape(12.dp),
                    color = if (!busy && code.trim().length >= 8) c.accentActiveBg else c.surfaceMuted,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (busy) "Проверяем код…" else "Войти в кабинет",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            color = if (!busy && code.trim().length >= 8) c.accentActiveText else c.textSecondary,
                        )
                    }
                }
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun TeacherNoticeDialog(
    group: String,
    pairNumber: Int,
    onSend: suspend (String) -> Result<String>,
    onSuccess: (String) -> Unit,
    onSessionExpired: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalKgkColors.current
    val scope = rememberCoroutineScope()
    val templates = remember {
        listOf(
            "Пары не будет" to "Сегодня пары не будет.",
            "Переносится" to "Занятие переносится. О новой дате сообщу дополнительно.",
            "Начнём позже" to "Занятие начнётся позже. Пожалуйста, ожидайте уточнения.",
        )
    }
    var text by remember { mutableStateOf("Сегодня пары не будет.") }
    var sending by remember { mutableStateOf(false) }
    var aiBusy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    fun send() {
        val trimmed = text.trim()
        if (sending || trimmed.length < 3) return
        scope.launch {
            sending = true
            errorMsg = ""
            val res = onSend(trimmed)
            sending = false
            res.onSuccess { msg ->
                onSuccess(msg)
            }.onFailure { err ->
                val m = err.message ?: "Ошибка отправки"
                if (m.contains("истекла", ignoreCase = true) || m.contains("401")) {
                    onSessionExpired()
                } else {
                    errorMsg = m
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.bg,
        titleContentColor = c.text,
        textContentColor = c.text,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Сообщение группе $group", style = MaterialTheme.typography.titleLarge, color = c.text)
                    Spacer(Modifier.height(2.dp))
                    Text(ScheduleHelpers.formatPairTitle(pairNumber), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = c.text, modifier = Modifier.size(16.dp))
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    templates.forEach { (label, value) ->
                        FilterChipButton(
                            label = label,
                            selected = text == value,
                            onClick = { text = value },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 104.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surface)
                        .border(1.dp, c.border, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    if (text.isEmpty()) {
                        Text("Текст сообщения для группы…", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = { if (it.length <= 280) text = it },
                        textStyle = TextStyle(
                            fontFamily = InterFamily,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            color = c.text,
                        ),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = c.accentSoft,
                        modifier = Modifier.clickable(enabled = !aiBusy && !sending) {
                            scope.launch {
                                aiBusy = true
                                errorMsg = ""
                                val res = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    AiClient.ask(
                                        mode = "notice",
                                        message = "Составь короткое вежливое сообщение группе $group по ${ScheduleHelpers.formatPairTitle(pairNumber)}. Черновик преподавателя: ${text.trim().ifEmpty { "Сегодня занятие переносится." }}",
                                    )
                                }
                                aiBusy = false
                                res.onSuccess { reply ->
                                    text = reply.take(280)
                                }.onFailure { err ->
                                    errorMsg = err.message ?: "Не удалось обратиться к ИИ."
                                }
                            }
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = c.accent, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (aiBusy) "Пишем…" else "Улучшить с ИИ",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.accent,
                            )
                        }
                    }
                    Text(
                        text = "${text.length}/280",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }

                if (errorMsg.isNotEmpty()) {
                    Text(errorMsg, style = MaterialTheme.typography.bodySmall, color = c.alert)
                }

                Surface(
                    onClick = { send() },
                    enabled = !sending && text.trim().length >= 3,
                    shape = RoundedCornerShape(12.dp),
                    color = if (!sending && text.trim().length >= 3) c.accentActiveBg else c.surfaceMuted,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (sending) "Отправляем…" else "Отправить группе",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            color = if (!sending && text.trim().length >= 3) c.accentActiveText else c.textSecondary,
                        )
                    }
                }
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun BackgroundPickerDialog(
    bitmap: ImageBitmap?,
    dimPct: Int,
    blurDp: Int,
    busy: Boolean,
    error: String,
    onPickPhoto: () -> Unit,
    onResetPhoto: () -> Unit,
    onDimChange: (Int) -> Unit,
    onBlurChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalKgkColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.bg,
        titleContentColor = c.text,
        textContentColor = c.text,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Фон приложения", style = MaterialTheme.typography.titleLarge, color = c.text)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(c.surface)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = c.text,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surfaceMuted)
                        .border(1.dp, c.border, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (blurDp > 0) Modifier.blur(blurDp.dp) else Modifier),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(c.bg.copy(alpha = dimPct / 100f)),
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier.padding(horizontal = 24.dp),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Text("1 пара · 08:30–10:00", style = MaterialTheme.typography.labelSmall, color = c.accent)
                                Text("Пример карточки пары", style = MaterialTheme.typography.titleMedium, color = c.text)
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = c.textSecondary,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Стандартный фон темы",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = { if (!busy) onPickPhoto() },
                        shape = RoundedCornerShape(12.dp),
                        color = c.accentActiveBg,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = c.accentActiveText,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    busy -> "Загрузка…"
                                    bitmap != null -> "Заменить фото"
                                    else -> "Выбрать фото"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = c.accentActiveText,
                            )
                        }
                    }

                    if (bitmap != null) {
                        Surface(
                            onClick = onResetPhoto,
                            shape = RoundedCornerShape(12.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Сбросить",
                                    tint = c.alert,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Сброс", style = MaterialTheme.typography.labelMedium, color = c.alert)
                            }
                        }
                    }
                }

                if (error.isNotEmpty()) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = c.alert)
                }

                if (bitmap != null) {
                    HorizontalDivider(thickness = 1.dp, color = c.border)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Вуаль (читаемость)", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            Text("$dimPct%", style = MaterialTheme.typography.labelMedium, color = c.text)
                        }
                        Slider(
                            value = dimPct.toFloat(),
                            onValueChange = { onDimChange(it.roundToInt().coerceIn(15, 92)) },
                            valueRange = 15f..92f,
                            colors = SliderDefaults.colors(
                                thumbColor = c.accent,
                                activeTrackColor = c.accent,
                            ),
                        )
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Размытие фона", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            Text("$blurDp dp", style = MaterialTheme.typography.labelMedium, color = c.text)
                        }
                        Slider(
                            value = blurDp.toFloat(),
                            onValueChange = { onBlurChange(it.roundToInt().coerceIn(0, 16)) },
                            valueRange = 0f..16f,
                            colors = SliderDefaults.colors(
                                thumbColor = c.accent,
                                activeTrackColor = c.accent,
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {},
    )
}

private object CustomBackgroundStore {
    private const val FILE_NAME = "custom_bg.jpg"
    private const val MAX_DIM = 1600

    fun loadBitmap(ctx: Context): ImageBitmap? {
        return try {
            val file = File(ctx.filesDir, FILE_NAME)
            if (!file.exists()) return null
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    fun saveFromUri(ctx: Context, uri: Uri): ImageBitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val srcMax = max(boundsOpts.outWidth, boundsOpts.outHeight)
            if (srcMax <= 0) return null

            var sample = 1
            while (srcMax / sample > MAX_DIM * 2) {
                sample *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = ctx.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotationDeg = try {
                ctx.contentResolver.openInputStream(uri)?.use { stream ->
                    when (
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL,
                        )
                    ) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            } catch (_: Exception) {
                0f
            }

            val oriented = if (rotationDeg != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDeg) }
                val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (rotated != decoded) decoded.recycle()
                rotated
            } else {
                decoded
            }

            val curMax = max(oriented.width, oriented.height)
            val finalBmp = if (curMax > MAX_DIM) {
                val scale = MAX_DIM.toFloat() / curMax.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    oriented,
                    max(1, (oriented.width * scale).roundToInt()),
                    max(1, (oriented.height * scale).roundToInt()),
                    true,
                )
                if (scaled != oriented) oriented.recycle()
                scaled
            } else {
                oriented
            }

            val outFile = File(ctx.filesDir, FILE_NAME)
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 85, fos)
            }
            finalBmp.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    fun clear(ctx: Context) {
        try {
            File(ctx.filesDir, FILE_NAME).delete()
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun GroupPickerSheetContent(
    schedule: Schedule?,
    initialRole: UserRole,
    teacherSession: String?,
    selectedGroup: String?,
    selectedTeacher: String?,
    favoriteGroups: List<String>,
    onSelectGroup: (String) -> Unit,
    onSelectTeacher: (String) -> Unit,
    onRequireTeacherLogin: () -> Unit,
    onToggleFavoriteGroup: (String) -> Unit,
    onDismiss: () -> Unit,
    publishedGroups: List<String> = schedule?.groups?.keys?.toList().orEmpty(),
    sessions: SessionPublication? = null,
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val c = LocalKgkColors.current
    var pickerRole by remember(initialRole, teacherSession) {
        mutableStateOf(if (initialRole == UserRole.TEACHER && teacherSession != null) UserRole.TEACHER else UserRole.STUDENT)
    }
    var query by remember { mutableStateOf("") }
    var courseFilter by remember { mutableStateOf<Int?>(null) }

    val allGroups = publishedGroups
    val allTeachers = remember(schedule) {
        ScheduleHelpers.buildDirectoryIndex(schedule).first
    }
    val courses = remember(allGroups, schedule) {
        allGroups.mapNotNull { ScheduleHelpers.getCourseNumber(it, schedule?.date) }.distinct().sorted()
    }
    val filteredGroups = remember(allGroups, query, courseFilter, schedule) {
        val normQ = Parser.normGroup(query)
        allGroups.filter { g ->
            val matchQ = normQ.isEmpty() || g.contains(normQ)
            val matchC = courseFilter == null || ScheduleHelpers.getCourseNumber(g, schedule?.date) == courseFilter
            matchQ && matchC
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.84f)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (pickerRole == UserRole.TEACHER) "Преподаватель" else "Ваша группа",
                style = MaterialTheme.typography.titleLarge,
                color = c.text,
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Закрыть",
                    tint = c.text,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Segmented 2-tab pill control matching kumkgk-web
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.surfaceMuted)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val isStud = pickerRole == UserRole.STUDENT
            Surface(
                onClick = {
                    pickerRole = UserRole.STUDENT
                    query = ""
                },
                shape = RoundedCornerShape(11.dp),
                color = if (isStud) c.surface else Color.Transparent,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Студент",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = if (isStud) c.text else c.textSecondary,
                    )
                }
            }
            Surface(
                onClick = {
                    if (teacherSession == null) {
                        onRequireTeacherLogin()
                    } else {
                        pickerRole = UserRole.TEACHER
                        query = ""
                    }
                },
                shape = RoundedCornerShape(11.dp),
                color = if (!isStud) c.surface else Color.Transparent,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (teacherSession != null) "Моё расписание" else "Вход преподавателя",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = if (!isStud) c.text else c.textSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (pickerRole == UserRole.TEACHER && teacherSession != null) {
            val matchedTeacher = allTeachers.firstOrNull { it.name == teacherSession }
            val pairCount = matchedTeacher?.slots?.map { it.pairNumber }?.distinct()?.size ?: 0
            val pairText = when (pairCount) {
                0 -> "сегодня пар нет"
                1 -> "1 пара сегодня"
                2, 3, 4 -> "$pairCount пары сегодня"
                else -> "$pairCount пар сегодня"
            }
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Surface(
                    onClick = { onSelectTeacher(teacherSession) },
                    shape = RoundedCornerShape(18.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, if (selectedTeacher == teacherSession) c.accent else c.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = teacherSession,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = pairText,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = c.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                EditorialSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Например, 2ОИС",
                )
                if (courses.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChipButton(
                            label = "Все курсы",
                            selected = courseFilter == null,
                            onClick = { courseFilter = null },
                        )
                        courses.forEach { crs ->
                            FilterChipButton(
                                label = "$crs курс",
                                selected = courseFilter == crs,
                                onClick = { courseFilter = crs },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = c.border)

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (filteredGroups.isEmpty()) {
                    item(key = "sheet_empty") {
                        Text(
                            text = "В обычном расписании по запросу нет групп. Проверьте сессию или практику.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                        androidx.compose.material3.TextButton(onClick = { uriHandler.openUri(Parser.SESSION_URL) }) { Text("Расписание сессии") }
                    }
                } else {
                    items(filteredGroups, key = { "sheet_$it" }) { g ->
                        val activeCount = schedule?.groups?.get(g)?.count { !it.isEmpty } ?: 0
                        val isSelected = g == selectedGroup
                        val isFav = favoriteGroups.contains(g)
                        val course = ScheduleHelpers.getCourseNumber(g, schedule?.date)

                        Surface(
                            onClick = { onSelectGroup(g) },
                            shape = RoundedCornerShape(16.dp),
                            color = c.surface,
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) c.accent else c.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(g, style = MaterialTheme.typography.titleMedium, color = c.text)
                                        if (isSelected) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = c.accent,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    val examCount = sessions?.events.orEmpty().count { it.date == schedule?.date && it.group == g }
                                    val pairText = when {
                                        examCount > 0 && activeCount == 0 -> "Сессия на выбранную дату: $examCount"
                                        schedule?.groups?.containsKey(g) != true -> "нет публикации на выбранную дату"
                                        schedule?.groups?.get(g)?.any { it.sourceIncomplete } == true || schedule?.sourceIncomplete == true -> "неполная публикация"
                                        activeCount == 0 -> "нет обычных пар"
                                        activeCount == 1 -> "1 пара"
                                        activeCount in 2..4 -> "$activeCount пары"
                                        else -> "$activeCount пар"
                                    }
                                    /* Old wording removed: a group may only appear in the session calendar. */
                                    Text(
                                        text = (if (course != null) "$course курс · " else "") + pairText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary,
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable { onToggleFavoriteGroup(g) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "Избранное",
                                        tint = if (isFav) c.accent else c.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
