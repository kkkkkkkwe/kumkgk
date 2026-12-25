package ru.kumgk.schedule

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

val EditorialEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun EditorialSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalKgkColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = c.textSecondary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    color = c.text,
                ),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Очистить",
                    tint = c.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun EditorialIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    content: @Composable () -> Unit,
) {
    val c = LocalKgkColors.current
    val bg by animateColorAsState(
        targetValue = if (active) c.accentActiveBg else c.surface,
        animationSpec = tween(200),
        label = "iconBtnBg",
    )
    val border by animateColorAsState(
        targetValue = if (active) c.accentActiveBg else c.border,
        animationSpec = tween(200),
        label = "iconBtnBorder",
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier.height(40.dp),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun HeroNowPanel(
    statusLabel: String,
    clockStr: String,
    countdownMins: Int?,
    countdownCaption: String?,
    futureFirstTime: String?,
    idleSublabel: String,
    focusLabel: String?,
    focusTitle: String?,
    focusTransition: String?,
    focusRoom: String?,
    focusBuilding: String?,
    dayPercent: Int,
    hasDayBar: Boolean,
    firstTime: String,
    lastTime: String,
    onFocusClick: () -> Unit,
) {
    val c = LocalKgkColors.current
    val inf = rememberInfiniteTransition(label = "dayBarFlow")
    val flowOffset by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "dayBarPhase",
    )
    val animatedDayPct by animateFloatAsState(
        targetValue = (dayPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(700, easing = EditorialEasing),
        label = "dayPct",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(c.heroBg, c.wedge1),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 520f),
                ),
            ),
    ) {
        // Concentric orbital arcs matching the updated kumkgk-web hero
        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(260.dp)
                .height(210.dp),
        ) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c.wedge2.copy(alpha = 0.72f), Color.Transparent),
                    center = Offset(w * 0.98f, h * 0.04f),
                    radius = w * 0.92f,
                ),
                radius = w * 0.92f,
                center = Offset(w * 0.98f, h * 0.04f),
            )
            val cx = w * 0.62f
            val cy = h * 0.44f
            for (i in 0 until 16) {
                val rx = (54f + i * 6.2f) * density
                val ry = (22f + i * 3.5f) * density
                rotate(degrees = -58f + i * 2f, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = c.grad3.copy(alpha = 0.28f),
                        topLeft = Offset(cx - rx, cy - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFF4F8FF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x6605142E))
                        .border(1.dp, Color(0x38FFFFFF), RoundedCornerShape(12.dp))
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = clockStr,
                        fontFamily = ManropeFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = Color(0xFFF4F8FF),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            when {
                countdownMins != null && countdownCaption != null -> {
                    Text(
                        text = ScheduleHelpers.formatMinutesRemaining(countdownMins),
                        fontFamily = ManropeFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 48.sp,
                        lineHeight = 50.sp,
                        letterSpacing = (-1.2).sp,
                        color = Color(0xFFF4F8FF),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = countdownCaption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB3C4E0),
                    )
                }
                futureFirstTime != null -> {
                    Text(
                        text = futureFirstTime,
                        fontFamily = ManropeFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 48.sp,
                        lineHeight = 50.sp,
                        letterSpacing = (-1.2).sp,
                        color = Color(0xFFF4F8FF),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "начало первой пары",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB3C4E0),
                    )
                }
                else -> {
                    Text(
                        text = idleSublabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFB3C4E0),
                        modifier = Modifier.padding(end = 88.dp),
                    )
                }
            }

            if (focusLabel != null && focusTitle != null) {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Color(0x38FFFFFF), thickness = 1.dp)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onFocusClick() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (!focusRoom.isNullOrEmpty()) 12.dp else 0.dp),
                    ) {
                        Text(
                            text = focusLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = Color(0xFFB3C4E0),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = focusTitle,
                            fontFamily = ManropeFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            lineHeight = 23.sp,
                            color = Color(0xFFF4F8FF),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!focusTransition.isNullOrEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = focusTransition,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = Color(0xFFFFD27A),
                            )
                        }
                    }

                    if (!focusRoom.isNullOrEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            modifier = Modifier.widthIn(min = 64.dp, max = 148.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = focusRoom,
                                    fontFamily = ManropeFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    lineHeight = 22.sp,
                                    color = Color(0xFF14223C),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!focusBuilding.isNullOrEmpty()) {
                                    Text(
                                        text = focusBuilding,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF14223C),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (hasDayBar) {
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                        .clickable { onFocusClick() },
                ) {
                    if (animatedDayPct > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedDayPct)
                                .clip(RoundedCornerShape(999.dp)),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val period = 280.dp.toPx().coerceAtLeast(1f)
                                val shift = flowOffset * period
                                val stops = listOf(c.grad1, c.grad2, c.grad3, c.grad2, c.grad1)
                                var x = -period + shift
                                while (x < size.width + period) {
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = stops,
                                            start = Offset(x, 0f),
                                            end = Offset(x + period, 0f),
                                        ),
                                        topLeft = Offset(x, 0f),
                                        size = androidx.compose.ui.geometry.Size(period + 2f, size.height),
                                    )
                                    x += period
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(firstTime, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB3C4E0))
                    Text(lastTime, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB3C4E0))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleScreen(
    schedule: Schedule?,
    groupName: String?,
    isDefaultPreview: Boolean,
    favoriteGroups: List<String>,
    fetchedAtMs: Long,
    nowMillis: Long,
    loading: Boolean,
    isOffline: Boolean,
    statusMessage: String,
    onRefresh: () -> Unit,
    onSelectGroup: (String) -> Unit,
    onOpenGroupPicker: () -> Unit,
    onOpenTeacher: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    userRole: UserRole = UserRole.STUDENT,
    teacherName: String? = null,
    teacherSession: String? = null,
    favoriteTeachers: List<String> = emptyList(),
    notesMap: Map<String, String> = emptyMap(),
    onSelectTeacherProfile: (String) -> Unit = {},
    onSaveNote: (String, String) -> Unit = { _, _ -> },
    onOpenGroupFromTeacher: (String) -> Unit = {},
    notifyHint: String = "",
    onClearNotifyHint: () -> Unit = {},
    newDayBanner: String = "",
    onDismissNewDayBanner: () -> Unit = {},
    scheduleDiff: ScheduleDiffResult = ScheduleDiffResult(),
    onDismissDiff: () -> Unit = {},
    onOpenNoticeComposer: (group: String, pairNumber: Int) -> Unit = { _, _ -> },
    noticeFeedback: String = "",
    onClearNoticeFeedback: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onSwipeDay: (Int) -> Unit = {},
    publication: List<Schedule> = emptyList(),
    onChooseDate: (String) -> Unit = {},
    sessions: SessionPublication? = null,
    sessionLoading: Boolean = false,
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val c = LocalKgkColors.current
    val scope = rememberCoroutineScope()
    var editingNoteKey by remember { mutableStateOf<String?>(null) }
    var editingNoteTitle by remember { mutableStateOf("") }
    var editingNoteText by remember { mutableStateOf("") }

    if (schedule == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = c.surface,
                border = BorderStroke(1.dp, c.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (loading) {
                        Text(
                            text = "Загружаем расписание с kumgk.ru…",
                            style = MaterialTheme.typography.titleLarge,
                            color = c.text,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "После первой загрузки расписание будет доступно и без интернета.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = c.alert,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Не удалось загрузить расписание",
                            style = MaterialTheme.typography.titleLarge,
                            color = c.text,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = statusMessage.ifEmpty { "Проверьте подключение к интернету и повторите попытку." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                        )
                        Spacer(Modifier.height(18.dp))
                        Surface(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(12.dp),
                            color = c.accentActiveBg,
                        ) {
                            Text(
                                text = "Повторить загрузку",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = c.accentActiveText,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val allTeachers = remember(schedule) {
        ScheduleHelpers.buildDirectoryIndex(schedule).first.map { it.name }
    }
    val effectiveGroup = groupName ?: schedule.groups.keys.firstOrNull().orEmpty()
    val effectiveTeacher = teacherName?.takeIf { it.isNotEmpty() } ?: allTeachers.firstOrNull().orEmpty()
    val isTeacherMode = userRole == UserRole.TEACHER

    val rawSlots = remember(schedule, effectiveGroup, effectiveTeacher, isTeacherMode) {
        if (isTeacherMode) {
            ScheduleHelpers.buildTeacherSlots(schedule, effectiveTeacher)
        } else {
            schedule.groups[effectiveGroup]
        }
    }
    val visibleSlots = remember(rawSlots) {
        if (rawSlots != null) ScheduleHelpers.getVisibleSlots(rawSlots) else emptyList()
    }
    val activeLessons = remember(visibleSlots) { visibleSlots.filter { !it.isEmpty } }

    val collegeClock = remember(nowMillis) { java.time.Instant.ofEpochMilli(nowMillis).atZone(Parser.collegeZone) }
    val today = collegeClock.toLocalDate()
    val nowTime = collegeClock.toLocalTime()
    val stale = fetchedAtMs <= 0L || nowMillis - fetchedAtMs !in -60_000L..300_000L
    val liveStatus = remember(schedule, rawSlots, nowMillis, isOffline, statusMessage, stale, loading) {
        if (isOffline || statusMessage.isNotEmpty() || stale || loading) LiveStatus(LiveKind.UNKNOWN, "Сохранённое расписание", "Текущий статус не подтверждён", null, null, 0)
        else if (schedule.sourceIncomplete || rawSlots?.any { it.sourceIncomplete } == true || (userRole == UserRole.TEACHER && schedule.groups.values.flatten().any { it.sourceIncomplete })) LiveStatus(LiveKind.UNKNOWN, "Неполное расписание", "Текущий статус не подтверждён", null, null, 0)
        else ScheduleHelpers.computeLiveStatus(schedule, rawSlots, today, nowTime)
    }
    val isToday = schedule.date == today
    val nowMins = nowTime.hour * 60 + nowTime.minute
    val currentEntity = if (isTeacherMode) effectiveTeacher else effectiveGroup
    val activeFavorites = if (isTeacherMode) favoriteTeachers else favoriteGroups
    val notePrefix = remember(schedule.date, currentEntity, isTeacherMode) {
        "${schedule.date?.toString() ?: "nodate"}_${if (isTeacherMode) "t" else "s"}_$currentEntity"
    }

    val lessonSpans = remember(activeLessons) {
        activeLessons.mapNotNull { slot ->
            ScheduleHelpers.parseSpanMinutes(slot.timeSpan)?.let { slot to it }
        }
    }
    val isLiveDay = isToday && !isOffline && !stale && !loading && statusMessage.isEmpty() && !schedule.sourceIncomplete && rawSlots?.none { it.sourceIncomplete } == true && lessonSpans.isNotEmpty()
    val current = if (isLiveDay) {
        lessonSpans.firstOrNull { nowMins in it.second.first until it.second.second }
    } else null
    val upcoming = if (isLiveDay) {
        lessonSpans.firstOrNull { nowMins < it.second.first }
    } else null
    val focus = current ?: upcoming ?: if (liveStatus.kind == LiveKind.FUTURE_DAY) lessonSpans.firstOrNull() else null
    val focusIndex = focus?.let { visibleSlots.indexOf(it.first) } ?: -1
    val beforeFocus = if (focusIndex > 0) visibleSlots[focusIndex - 1] else null
    val focusBreak = if (focus != null && beforeFocus != null) {
        ScheduleHelpers.computeBreakBetween(beforeFocus.timeSpan, focus.first.timeSpan)?.third
    } else null
    val focusTransition = if (current == null && focus != null && beforeFocus != null) {
        ScheduleHelpers.computeCampusTransition(beforeFocus, focus.first, focusBreak)
    } else null
    val focusBuilding = focus?.first?.let {
        ScheduleHelpers.inferBuilding(it.room.ifEmpty { it.rawRoom }, it.building)
    }?.takeIf { it.isNotEmpty() }

    val countdown: Pair<Int, String>? = when {
        current != null -> {
            val inner = ScheduleHelpers.getInnerBreak(current.first.halves)
            when {
                inner != null && nowMins < inner.first -> (inner.first - nowMins) to "до перемены внутри пары"
                inner != null && nowMins < inner.second -> (inner.second - nowMins) to "до второй половины"
                else -> (current.second.second - nowMins) to "до конца пары"
            }
        }
        upcoming != null -> (upcoming.second.first - nowMins) to "до начала пары"
        else -> null
    }

    val dayStart = lessonSpans.firstOrNull()?.second?.first ?: 0
    val dayEnd = lessonSpans.lastOrNull()?.second?.second ?: 0
    val dayPercent = if (isLiveDay && dayEnd > dayStart) {
        (((nowMins - dayStart).toFloat() / (dayEnd - dayStart).toFloat()).coerceIn(0f, 1f) * 100f).roundToInt()
    } else 0

    val firstTime = activeLessons.firstOrNull()?.timeSpan?.substringBefore("–").orEmpty()
    val lastTime = activeLessons.lastOrNull()?.timeSpan?.substringAfter("–", "").orEmpty()
    val clockStr = remember(nowMillis) { ScheduleHelpers.formatCurrentClock(nowMillis) }
    val updatedStr = remember(fetchedAtMs) { ScheduleHelpers.formatTimestamp(fetchedAtMs) }

    // Count items placed before visibleSlots in LazyColumn so focus click scrolls smoothly to exact index
    val hasOfflineBar = isOffline || statusMessage.isNotEmpty()
    val hasNewDayBanner = newDayBanner.isNotEmpty()
    val hasNotifyHint = notifyHint.isNotEmpty()
    val hasNoticeFeedback = noticeFeedback.isNotEmpty()
    val hasDiffCard = scheduleDiff.totalChanges > 0
    val hasFavStrip = activeFavorites.size > 1
    val hasDefaultPrompt = (isDefaultPreview && !isTeacherMode)
    val prefixItemCount =
        (if (hasOfflineBar) 1 else 0) +
            (if (hasNewDayBanner) 1 else 0) +
            (if (hasNotifyHint) 1 else 0) +
            (if (hasNoticeFeedback) 1 else 0) +
            (if (hasDiffCard) 1 else 0) +
            (if (hasFavStrip) 1 else 0) +
            (if (hasDefaultPrompt) 1 else 0) +
            2 + (if (schedule.date != null) 1 else 0) + (if (!isTeacherMode) 1 else 0) // Refresh, hero, weekly and session panels

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().then(scheduleGestures(listState, loading, onRefresh, onSwipeDay)),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "pull_refresh_hint") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (loading) "Обновляем…" else "↓ Потяните вниз", color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onRefresh, enabled = !loading) { Text("Обновить", color = c.accent) }
            }
        }
        if (hasOfflineBar) {
            item(key = "offline_bar") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.alertSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = statusMessage.ifEmpty {
                            "Показана сохранённая копия расписания ($updatedStr)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.alert,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }

        if (hasNewDayBanner) {
            item(key = "new_day_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.accent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = newDayBanner,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onDismissNewDayBanner() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = c.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (hasNotifyHint) {
            item(key = "notify_hint") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = notifyHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onClearNotifyHint() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = c.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (hasNoticeFeedback) {
            item(key = "notice_feedback") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.accentSoft,
                    border = BorderStroke(1.dp, c.accent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = noticeFeedback,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.accent,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onClearNoticeFeedback() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = c.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (hasDiffCard) {
            item(key = "schedule_diff") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.surface,
                    border = BorderStroke(1.5.dp, c.alert),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Изменения в расписании: ${scheduleDiff.totalChanges}",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.alert,
                            )
                            Surface(
                                onClick = onDismissDiff,
                                shape = RoundedCornerShape(12.dp),
                                color = c.surfaceMuted,
                                border = BorderStroke(1.dp, c.border),
                            ) {
                                Text(
                                    text = "Понятно",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.text,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        scheduleDiff.items.forEach { diffItem ->
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = c.text)) {
                                        append("${diffItem.pairTitle}: ")
                                    }
                                    append(diffItem.summary)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        if (hasDefaultPrompt) {
            item(key = "default_preview_prompt") {
                Surface(
                    onClick = onOpenGroupPicker,
                    shape = RoundedCornerShape(16.dp),
                    color = c.accentSoft,
                    border = BorderStroke(1.dp, c.accent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Показана первая группа · выбрать свою",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accent,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        if (hasFavStrip) {
            item(key = "favorites_strip") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    activeFavorites.forEach { fav ->
                        FilterChipButton(
                            label = fav,
                            selected = fav == currentEntity,
                            onClick = {
                                if (isTeacherMode) onSelectTeacherProfile(fav) else onSelectGroup(fav)
                            },
                        )
                    }
                }
            }
        }

        // HERO "NOW" PANEL
        item(key = "hero_now") {
            val heroTopLabel = when {
                focus != null -> liveStatus.label
                liveStatus.kind == LiveKind.FINISHED -> "Пары закончились"
                else -> liveStatus.label
            }
            val focusSlot = focus?.first
            val focusLabelText = focusSlot?.let {
                "${if (current != null) "Сейчас" else "Дальше"}: ${ScheduleHelpers.formatPairTitle(it.pairNumber, it.label)}"
            }
            HeroNowPanel(
                statusLabel = heroTopLabel,
                clockStr = clockStr,
                countdownMins = countdown?.first,
                countdownCaption = countdown?.second,
                futureFirstTime = if (countdown == null && liveStatus.kind == LiveKind.FUTURE_DAY && firstTime.isNotEmpty()) firstTime else null,
                idleSublabel = if (activeLessons.isNotEmpty()) liveStatus.sublabel else "В обычном расписании пар не указано",
                focusLabel = focusLabelText,
                focusTitle = focusSlot?.title,
                focusTransition = focusTransition,
                focusRoom = focusSlot?.let { it.room.ifEmpty { it.rawRoom } }?.takeIf { it.isNotEmpty() },
                focusBuilding = focusBuilding,
                dayPercent = dayPercent,
                hasDayBar = isLiveDay && dayEnd > dayStart,
                firstTime = firstTime,
                lastTime = lastTime,
                onFocusClick = {
                    if (focusIndex >= 0) {
                        scope.launch {
                            listState.animateScrollToItem(prefixItemCount + focusIndex)
                        }
                    }
                },
            )
        }

        schedule.date?.let { date ->
            item(key = "weekly") { WeeklyOverview(date, publication, effectiveGroup, effectiveTeacher.takeIf { isTeacherMode }, isOffline, onChooseDate, sessions, nowMillis) }
        }

        if (!isTeacherMode) {
            item(key = "session_publication") {
                SessionPanel(schedule.date, effectiveGroup, sessions, sessionLoading, nowMillis, onChooseDate, onOpenRoom)
            }
        }

        // TIMELINE LESSON LIST
        if (rawSlots == null || visibleSlots.isEmpty()) {
            item(key = "no_lessons") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FreeBreakfast,
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(if (rawSlots == null) "Для группы нет публикации" else "Нет опубликованных пар", style = MaterialTheme.typography.titleLarge, color = c.text)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isTeacherMode) {
                                "В обычном расписании на ${schedule.dateText} для $effectiveTeacher пар не указано."
                            } else {
                                "Для $effectiveGroup на ${schedule.dateText} обычные пары не указаны. Возможны экзамены или практика."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                        )
                        androidx.compose.material3.TextButton(onClick = { uriHandler.openUri(Parser.SESSION_URL) }) {
                            Text("Расписание сессии на сайте колледжа")
                        }
                        Spacer(Modifier.height(16.dp))
                        Surface(
                            onClick = onOpenGroupPicker,
                            shape = RoundedCornerShape(12.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                        ) {
                            Text(
                                text = if (isTeacherMode) "Выбрать преподавателя" else "Выбрать другую группу",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.text,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(visibleSlots, key = { _, it -> "slot_${it.pairNumber}" }) { idx, slot ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (idx > 0) {
                        val prevSlot = visibleSlots[idx - 1]
                        val gap = ScheduleHelpers.computeBreakBetween(prevSlot.timeSpan, slot.timeSpan)
                        if (gap != null) {
                            val (bStart, bEnd, bMins) = gap
                            val isBreakNow = isLiveDay && nowMins in bStart until bEnd
                            val spanSlot = ScheduleHelpers.parseSpanMinutes(slot.timeSpan)
                            val isPastGap = isToday && spanSlot != null && nowMins >= spanSlot.second
                            val transition = ScheduleHelpers.computeCampusTransition(prevSlot, slot, bMins)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 64.dp, top = 4.dp, bottom = 6.dp),
                            ) {
                                val breakWord = if (bMins >= 25) "Большая перемена $bMins мин" else "Перемена $bMins мин"
                                val remText = if (isBreakNow) {
                                    ", осталось ${ScheduleHelpers.formatMinutesRemaining(bEnd - nowMins)}"
                                } else ""
                                Text(
                                    text = "$breakWord$remText",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (isBreakNow) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (isBreakNow) c.accent else c.textSecondary,
                                )
                                if (!transition.isNullOrEmpty() && !isPastGap) {
                                    Text(
                                        text = transition,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = c.alert,
                                    )
                                }
                            }
                        }
                    }

                    val span = ScheduleHelpers.parseSpanMinutes(slot.timeSpan)
                    val isNow = !slot.isEmpty && isLiveDay && current?.first == slot
                    val isNext = !slot.isEmpty && isLiveDay && current == null && upcoming?.first == slot
                    val isHalfBreak = !slot.isEmpty && isLiveDay && liveStatus.kind == LiveKind.BREAK && liveStatus.isHalfBreak && liveStatus.activePairNumber == slot.pairNumber
                    val isPast = isToday && span != null && nowMins >= span.second
                    val slotNoteKey = "${notePrefix}_${slot.pairNumber}"
                    val slotNote = notesMap[slotNoteKey].orEmpty()
                    val slotDiff = scheduleDiff.byPair[slot.pairNumber]
                    val startStr = slot.timeSpan.substringBefore("–")
                    val endStr = slot.timeSpan.substringAfter("–", "")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        // Left time column
                        Column(
                            modifier = Modifier
                                .width(52.dp)
                                .padding(top = 12.dp)
                                .alpha(if (isPast && !isNow) 0.5f else 1f),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = startStr,
                                fontFamily = ManropeFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                softWrap = false,
                                color = if (isNow || isNext) c.accent else c.text,
                            )
                            if (endStr.isNotEmpty()) {
                                Text(
                                    text = endStr,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = c.textSecondary,
                                )
                            }
                        }

                        // Right card
                        Box(modifier = Modifier.weight(1f)) {
                            when {
                                slot.isEmpty -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .dashedRoundedBorder(c.dashedBorder, radius = 16.dp)
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.FreeBreakfast,
                                                contentDescription = null,
                                                tint = c.textSecondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Окно, ${ScheduleHelpers.formatPairTitle(slot.pairNumber, slot.label)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = c.textSecondary,
                                            )
                                        }
                                        if (slotDiff != null) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = slotDiff.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.alert,
                                            )
                                        }
                                    }
                                }

                                else -> {
                                    LessonCard(
                                        slot = slot,
                                        isNow = isNow,
                                        isHalfBreak = isHalfBreak,
                                        isPast = isPast,
                                        isNext = isNext,
                                        isTeacherMode = isTeacherMode,
                                        noteText = slotNote,
                                        slotDiff = slotDiff,
                                        onEditNote = {
                                            editingNoteKey = slotNoteKey
                                            editingNoteTitle = "${ScheduleHelpers.formatPairTitle(slot.pairNumber, slot.label)}: ${slot.title}"
                                            editingNoteText = slotNote
                                        },
                                        onSelectGroupFromTeacher = onOpenGroupFromTeacher,
                                        onSelectTeacher = onOpenTeacher,
                                        onSelectRoom = onOpenRoom,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // TEACHER MESSAGING SECTION ("Сообщить группе")
        if (isTeacherMode && teacherSession == effectiveTeacher && isToday && !isOffline && !loading && !stale && statusMessage.isEmpty()) {
            item(key = "teacher_messaging") {
                val targetRows = remember(activeLessons) {
                    activeLessons.flatMap { lesson ->
                        lesson.groups.map { grp -> grp to lesson }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Сообщить группе",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.text,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Вы вошли как $teacherSession — писать можно только группам своих пар.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = c.textSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        if (targetRows.isEmpty()) {
                            Text(
                                text = "Сегодня в расписании нет групп для сообщений.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary,
                                modifier = Modifier.padding(vertical = 6.dp),
                            )
                        } else {
                            targetRows.forEachIndexed { rIdx, (grp, lesson) ->
                                if (rIdx > 0) {
                                    HorizontalDivider(thickness = 1.dp, color = c.borderSubtle)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$grp, ${ScheduleHelpers.formatPairTitle(lesson.pairNumber, lesson.label)}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = c.text,
                                        )
                                        Text(
                                            text = "${lesson.timeSpan} ${lesson.title}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                            color = c.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        onClick = { onOpenNoticeComposer(grp, lesson.pairNumber) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = c.accentActiveBg,
                                    ) {
                                        Text(
                                            text = "Написать",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = c.accentActiveText,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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

    if (editingNoteKey != null) {
        AlertDialog(
            onDismissRequest = { editingNoteKey = null },
            containerColor = c.bg,
            titleContentColor = c.text,
            textContentColor = c.text,
            title = {
                Column {
                    Text("Заметка к паре", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = editingNoteTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            text = {
                EditorialSearchField(
                    value = editingNoteText,
                    onValueChange = { editingNoteText = it },
                    placeholder = "Что принести или запомнить…",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        editingNoteKey?.let { onSaveNote(it, editingNoteText.trim()) }
                        editingNoteKey = null
                    },
                ) {
                    Text("Сохранить", color = c.accent)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingNoteKey?.let { onSaveNote(it, "") }
                        editingNoteKey = null
                    },
                ) {
                    Text("Удалить", color = c.textSecondary)
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonCard(
    slot: LessonSlot,
    isNow: Boolean,
    isHalfBreak: Boolean,
    isPast: Boolean,
    isNext: Boolean,
    isTeacherMode: Boolean = false,
    noteText: String = "",
    slotDiff: SlotDiff? = null,
    onEditNote: () -> Unit = {},
    onSelectGroupFromTeacher: (String) -> Unit = {},
    onSelectTeacher: (String) -> Unit,
    onSelectRoom: (String) -> Unit,
) {
    val c = LocalKgkColors.current
    val borderColor by animateColorAsState(
        targetValue = if (isNow) c.accent else c.border,
        animationSpec = tween(250),
        label = "cardBorder",
    )
    var expanded by remember(slot) { mutableStateOf(false) }
    val innerBreak = remember(slot.halves) { ScheduleHelpers.getInnerBreak(slot.halves) }
    val navHint = remember(slot) { ScheduleHelpers.getRoomNavHint(slot) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = c.surface,
        border = BorderStroke(if (isNow) 2.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Column(
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp)
                    .alpha(if (isPast) 0.6f else 1f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val stateSuffix = when {
                        isNow -> ", идёт"
                        isHalfBreak -> ", перемена"
                        isNext -> ", следующая"
                        isPast -> ", прошла"
                        else -> ""
                    }
                    Text(
                        text = "${ScheduleHelpers.formatPairTitle(slot.pairNumber, slot.label)}$stateSuffix",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isNow || isNext || isHalfBreak) c.accent else c.textSecondary,
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onEditNote() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = if (noteText.isEmpty()) "Добавить заметку" else "Изменить заметку",
                            tint = c.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = slot.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 22.sp),
                    color = c.text,
                )

                if (slotDiff != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.alertSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                    append("${slotDiff.badges.joinToString(", ")}. ")
                                }
                                append(slotDiff.summary)
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = c.alert,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }

                if (slot.details.isNotEmpty() && expanded) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = slot.details.joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                    )
                }

                if (expanded && slot.halves.size > 1) {
                    Spacer(Modifier.height(4.dp))
                    val breakTxt = if (innerBreak != null) ", перемена ${innerBreak.third} мин" else ""
                    Text(
                        text = "Половины: ${slot.halves[0]} и ${slot.halves[1]}$breakTxt",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = c.textSecondary,
                    )
                }

                if (!expanded) {
                    val people = (if (isTeacherMode) slot.groups else slot.teachers).joinToString(", ")
                    if (people.isNotBlank()) Text(people, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(0.dp)) {
                    Text(if (expanded) "Свернуть подробности ▴" else "Подробнее ▾", color = c.accent)
                }
                if (expanded && ((isTeacherMode && slot.groups.isNotEmpty()) || (!isTeacherMode && slot.teachers.isNotEmpty()))) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isTeacherMode) {
                            slot.groups.forEach { grp ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectGroupFromTeacher(grp) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = null,
                                        tint = c.textSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(grp, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                }
                            }
                        } else {
                            slot.teachers.forEach { teacher ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectTeacher(teacher) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = c.textSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(teacher, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            if (noteText.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    onClick = onEditNote,
                    shape = RoundedCornerShape(12.dp),
                    color = c.surfaceMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = noteText,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = c.text,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            Box(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
            ) {
                if (slot.rawRoom.isNotEmpty()) {
                    Surface(
                        onClick = { onSelectRoom(slot.rawRoom) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isNow) c.accentSoft else c.surfaceMuted,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = if (isNow) c.accent else c.text,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = slot.room.ifEmpty { slot.rawRoom },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isNow) c.accent else c.text,
                            )
                            if (navHint != null && navHint.building.isNotEmpty()) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = navHint.building,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = (if (isNow) c.accent else c.text).copy(alpha = 0.75f),
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Аудитория не указана",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = c.textSecondary,
                    )
                }
            }


        }
    }
}

@Composable
fun GroupsScreen(
    schedule: Schedule?,
    selectedGroup: String?,
    favoriteGroups: List<String>,
    onSelectGroup: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    publishedGroups: List<String> = schedule?.groups?.keys?.toList().orEmpty(),
    sessions: SessionPublication? = null,
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val c = LocalKgkColors.current
    var query by remember { mutableStateOf("") }
    var courseFilter by remember { mutableStateOf<Int?>(null) }

    val allGroups = publishedGroups
    val courses = remember(allGroups, schedule) {
        allGroups.mapNotNull { ScheduleHelpers.getCourseNumber(it, schedule?.date) }.distinct().sorted()
    }
    val filtered = remember(allGroups, query, courseFilter, schedule) {
        val normQ = Parser.normGroup(query)
        allGroups.filter { g ->
            val matchesQ = normQ.isEmpty() || g.contains(normQ)
            val matchesC = courseFilter == null || ScheduleHelpers.getCourseNumber(g, schedule?.date) == courseFilter
            matchesQ && matchesC
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "groups_header") {
            Column {
                Text(
                    text = "Группы",
                    style = MaterialTheme.typography.headlineLarge,
                    color = c.text,
                )
                Spacer(Modifier.height(10.dp))
                EditorialSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Например, 2ОИС или 1ТОР",
                )
                if (courses.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChipButton(
                            label = "Все",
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
        }

        if (filtered.isEmpty()) {
            item(key = "groups_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("В опубликованных обычных парах по этому запросу нет групп. Проверьте сессию или практику.", color = c.textSecondary)
                        androidx.compose.material3.TextButton(onClick = { uriHandler.openUri(Parser.SESSION_URL) }) { Text("Расписание сессии") }
                    }
                }
            }
        } else {
            items(filtered, key = { "grp_$it" }) { g ->
                val slots = schedule?.groups?.get(g).orEmpty()
                val active = slots.filter { !it.isEmpty }
                val isCurrent = g == selectedGroup
                val isFav = favoriteGroups.contains(g)
                val course = ScheduleHelpers.getCourseNumber(g, schedule?.date)
                val firstT = active.firstOrNull()?.timeSpan?.substringBefore("–").orEmpty()

                Surface(
                    onClick = { onSelectGroup(g) },
                    shape = RoundedCornerShape(18.dp),
                    color = c.surface,
                    border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) c.accent else c.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = g,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                                    color = c.text,
                                )
                                if (isCurrent) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Выбрана",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.accent,
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            val sessionCount = sessions?.events.orEmpty().count { it.date == schedule?.date && it.group == g }
                            val pairsTxt = when {
                                sessionCount > 0 && active.isEmpty() -> "Сессия на выбранную дату: $sessionCount"
                                schedule?.groups?.containsKey(g) != true -> "Нет публикации на выбранную дату"
                                schedule?.sourceIncomplete == true || slots.any { it.sourceIncomplete } -> "Неполная публикация"
                                active.isNotEmpty() -> "Пар: ${active.size}, с $firstT"
                                else -> "Нет обычных пар"
                            }
                            val crsTxt = if (course != null) "$course курс · " else ""
                            Text(
                                text = "$crsTxt$pairsTxt",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = c.textSecondary,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onToggleFavorite(g) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "Избранное",
                                tint = if (isFav) c.accent else c.textSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class DirFilter(val label: String) {
    ALL("Все"),
    GROUPS("Группы"),
    FREE_ROOMS("Свободные на пару"),
    TEACHERS("Преподаватели"),
    ROOMS("Аудитории"),
    BUILDING_1("Корпус 1"),
    BUILDING_2("Корпус 2"),
}

@Composable
fun DirectoryScreen(
    schedule: Schedule?,
    initialQuery: String,
    initialFilter: DirFilter,
    allGroups: List<String>,
    nowMillis: Long,
    fetchedAtMs: Long,
    isOffline: Boolean,
    sessions: SessionPublication?,
    onJumpToGroup: (String) -> Unit,
    onClearInitialQuery: () -> Unit = {},
) {
    val c = LocalKgkColors.current
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var filter by remember(initialFilter) { mutableStateOf(initialFilter) }
    // Hold only the identity, not an outdated copy of yesterday's schedule.
    var selectedId by remember(initialQuery, schedule?.date) { mutableStateOf<String?>(null) }
    var autoOpen by remember(initialQuery, schedule?.date) { mutableStateOf(initialQuery.isNotBlank()) }
    val bells = schedule?.bells.orEmpty()
    var selectedFreePair by remember(bells) {
        mutableStateOf(bells.firstOrNull { it.pairNumber > 0 }?.pairNumber ?: 1)
    }
    val (teachers, rooms) = remember(schedule, sessions) { NativeInsights.directory(schedule, sessions) }
    val groups = remember(allGroups) { allGroups.distinct().sorted() }
    val ready = NativeInsights.canShowFreeRooms(schedule, nowMillis, fetchedAtMs, isOffline, sessions)
    val freeRooms = remember(schedule, selectedFreePair, nowMillis, fetchedAtMs, isOffline, sessions, filter) {
        if (filter != DirFilter.FREE_ROOMS) emptyList()
        else NativeInsights.verifiedFreeRooms(schedule, selectedFreePair, nowMillis, fetchedAtMs, isOffline, sessions)
    }

    fun sameRoom(entry: DirectoryEntry, name: String, building: String): Boolean =
        NativeInsights.roomKey(entry.name) == NativeInsights.roomKey(name) &&
            NativeInsights.buildingKey(entry.building) == NativeInsights.buildingKey(building)

    val eligibleRooms = rooms.filter { r ->
        when (filter) {
            DirFilter.BUILDING_1 -> NativeInsights.buildingKey(r.building) == "1"
            DirFilter.BUILDING_2 -> NativeInsights.buildingKey(r.building) == "2"
            DirFilter.FREE_ROOMS -> freeRooms.any { (name, bld) -> sameRoom(r, name, bld) }
            DirFilter.ROOMS, DirFilter.ALL -> true
            else -> false
        }
    }
    // Session-only classrooms may not occur in the ordinary directory.
    val freeEntries = freeRooms.map { (name, bld) ->
        rooms.firstOrNull { sameRoom(it, name, bld) }
            ?: DirectoryEntry("free:" + NativeInsights.roomKey(name) + "|" + NativeInsights.buildingKey(bld), name, false, bld, emptyList())
    }
    val scopedRooms = if (filter == DirFilter.FREE_ROOMS) freeEntries else eligibleRooms
    val scopedTeachers = if (filter in listOf(DirFilter.ALL, DirFilter.TEACHERS)) teachers else emptyList()
    val scopedGroups = if (filter in listOf(DirFilter.ALL, DirFilter.GROUPS)) groups else emptyList()
    val hits = remember(query, scopedGroups, scopedTeachers, scopedRooms) {
        if (query.isBlank()) emptyList()
        else NativeInsights.searchDirectory(query, scopedGroups, scopedTeachers, scopedRooms)
    }
    val matchingGroups = if (query.isBlank()) scopedGroups else hits.filter { it.kind == "group" }.map { it.name }
    val matchingTeachers = if (query.isBlank()) scopedTeachers else hits.filter { it.kind == "teacher" }.mapNotNull { it.entry }
    val matchingRooms = if (query.isBlank()) scopedRooms else hits.filter { it.kind == "room" }.mapNotNull { it.entry }

    val autoEntry = if (autoOpen && initialQuery.isNotBlank() && query == initialQuery) {
        (teachers + rooms).filter {
            (if (filter == DirFilter.TEACHERS) it.isTeacher else !it.isTeacher) &&
                it.name.equals(initialQuery, ignoreCase = true)
        }.singleOrNull()
    } else null
    val activeDetail = (teachers + rooms + freeEntries).firstOrNull { it.id == selectedId } ?: autoEntry

    fun availability(room: DirectoryEntry) =
        NativeInsights.roomAvailability(schedule, room.name, room.building, nowMillis, fetchedAtMs, isOffline, sessions).label

    val directoryListState = rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(activeDetail?.id) {
        if (activeDetail != null) directoryListState.animateScrollToItem(0)
    }
    LazyColumn(
        state = directoryListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "dir_header") {
            Column {
                Text("Поиск", style = MaterialTheme.typography.headlineLarge, color = c.text)
                schedule?.dateText?.takeIf { it.isNotBlank() }?.let {
                    Text("Преподаватели и аудитории на $it", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
                Spacer(Modifier.height(10.dp))
                EditorialSearchField(
                    value = query,
                    onValueChange = {
                        query = it; selectedId = null; autoOpen = false
                        if (it.isEmpty() && initialQuery.isNotEmpty()) onClearInitialQuery()
                    },
                    placeholder = "Группа, преподаватель или аудитория",
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DirFilter.values().forEach { f ->
                        FilterChipButton(label = f.label, selected = filter == f, onClick = {
                            filter = f; selectedId = null; autoOpen = false
                        })
                    }
                }
            }
        }

        if (filter == DirFilter.FREE_ROOMS) {
            item(key = "free_pair_chips") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    bells.forEach { b ->
                        FilterChipButton(ScheduleHelpers.formatPairTitle(b.pairNumber, b.label),
                            selectedFreePair == b.pairNumber, onClick = { selectedFreePair = b.pairNumber })
                    }
                }
            }
            item(key = "free_title") {
                Text(
                    text = if (!ready) "Нет актуальных данных для проверки кабинетов"
                    else "Без занятий на выбранной паре · ${matchingRooms.size}",
                    style = MaterialTheme.typography.titleMedium, color = c.text,
                )
                Text("Только по опубликованному расписанию; не подтверждает фактическую занятость.",
                    style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
        }

        if (activeDetail != null) {
            item(key = "dir_detail") {
                DirectoryDetailCard(
                    entry = activeDetail,
                    bells = bells,
                    availability = if (activeDetail.isTeacher) "" else availability(activeDetail),
                    sessionLines = if (activeDetail.isTeacher) emptyList() else sessions?.events.orEmpty().filter {
                        it.date == schedule?.date &&
                        NativeInsights.roomKey(it.room) == NativeInsights.roomKey(activeDetail.name) &&
                        (it.building.isBlank() || activeDetail.building.isBlank() ||
                            NativeInsights.buildingKey(it.building) == NativeInsights.buildingKey(activeDetail.building))
                    }.map {
                        val time = it.start?.let(ScheduleHelpers::formatMinutesToTime) ?: "время не указано"
                        val end = it.end?.let(ScheduleHelpers::formatMinutesToTime) ?: "окончание неизвестно"
                        "Сессия · $time — $end · ${it.group} · ${it.title}"
                    },
                    onClose = {
                        selectedId = null; autoOpen = false
                        if (query == initialQuery && initialQuery.isNotEmpty()) query = ""
                        onClearInitialQuery()
                    },
                    onJumpToGroup = onJumpToGroup,
                )
            }
        }
        if (matchingGroups.isNotEmpty()) {
            item(key = "groups_title") { Text("Группы · ${matchingGroups.size}", style = MaterialTheme.typography.titleMedium, color = c.text) }
            items(matchingGroups, key = { "group:$it" }) { name ->
                Surface(
                    onClick = { onJumpToGroup(name) }, shape = RoundedCornerShape(14.dp),
                    color = c.surface, border = BorderStroke(1.dp, c.border), modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = c.text)
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = c.textSecondary)
                    }
                }
            }
        }
        if (matchingTeachers.isNotEmpty()) {
            item(key = "teachers_title") { Text("Преподаватели · ${matchingTeachers.size}", style = MaterialTheme.typography.titleMedium, color = c.text) }
            items(matchingTeachers, key = { "teacher:" + it.id }) { t ->
                DirectoryEntryRow(entry = t, isSelected = activeDetail?.id == t.id,
                    onClick = { selectedId = t.id; autoOpen = false })
            }
        }
        if (matchingRooms.isNotEmpty()) {
            if (filter != DirFilter.FREE_ROOMS) item(key = "rooms_title") {
                Text("Аудитории · ${matchingRooms.size}", style = MaterialTheme.typography.titleMedium, color = c.text)
            }
            items(matchingRooms, key = { "room:" + it.id }) { r ->
                DirectoryEntryRow(entry = r, isSelected = activeDetail?.id == r.id,
                    availability = availability(r), onClick = { selectedId = r.id; autoOpen = false })
            }
        }
        if (matchingTeachers.isEmpty() && matchingRooms.isEmpty() && matchingGroups.isEmpty()) {
            item(key = "dir_empty") {
                Surface(
                    shape = RoundedCornerShape(14.dp), color = c.surface,
                    border = BorderStroke(1.dp, c.border), modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = when {
                            filter == DirFilter.FREE_ROOMS && !ready -> "Свободные кабинеты не подтверждены."
                            filter == DirFilter.FREE_ROOMS -> "Нет подходящих кабинетов в опубликованных данных."
                            schedule == null -> "Расписание ещё не загружено."
                            else -> "Ничего не найдено. Попробуйте название группы, фамилию или номер аудитории."
                        },
                        style = MaterialTheme.typography.bodyMedium, color = c.textSecondary,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectoryEntryRow(
    entry: DirectoryEntry,
    isSelected: Boolean,
    onClick: () -> Unit,
    availability: String = "",
) {
    val c = LocalKgkColors.current
    val pairsText = entry.slots
        .map { ScheduleHelpers.formatPairCode(it.pairNumber, it.label) }
        .distinct()
        .joinToString(", ")
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = c.surface,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) c.accent else c.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (entry.isTeacher) Icons.Rounded.Person else Icons.Rounded.Business,
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), color = c.text)
                Text(
                    text = if (entry.isTeacher) "Обычные пары: " + pairsText.ifEmpty { "нет записей" }
                    else listOf(entry.building.ifBlank { "Корпус не подтверждён" }, "Обычные пары: " + pairsText.ifEmpty { "нет записей" }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!entry.isTeacher && availability.isNotBlank()) {
                    Text("Сейчас: " + availability, style = MaterialTheme.typography.bodySmall,
                        color = c.accent)
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = c.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun DirectoryDetailCard(
    entry: DirectoryEntry,
    bells: List<BellPeriod>,
    availability: String,
    sessionLines: List<String>,
    onClose: () -> Unit,
    onJumpToGroup: (String) -> Unit,
) {
    val c = LocalKgkColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = c.surface,
        border = BorderStroke(1.5.dp, c.accent),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (entry.isTeacher) "Преподаватель" else "Аудитория · " + entry.building.ifBlank { "корпус не подтверждён" },
                        style = MaterialTheme.typography.labelMedium,
                        color = c.accent,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.text,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.surfaceMuted)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Скрыть",
                        tint = c.text,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (availability.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(availability, style = MaterialTheme.typography.bodyMedium, color = c.accent)
            }
            sessionLines.forEach { line ->
                Spacer(Modifier.height(6.dp))
                Text(line, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = c.border)

            val byPair = entry.slots.groupBy { it.pairNumber }
            val periods = bells
            periods.forEach { bell ->
                val matches = byPair[bell.pairNumber].orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.width(60.dp)) {
                        Text(
                            text = bell.timeSpan.substringBefore("–"),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.text,
                        )
                        Text(
                            text = ScheduleHelpers.formatPairTitle(bell.pairNumber, bell.label),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }

                    if (matches.isEmpty()) {
                        Text(
                            text = "Нет обычной пары в таблице",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            modifier = Modifier.alpha(0.65f),
                        )
                    } else {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            matches.forEach { m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = m.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                            color = c.text,
                                        )
                                        val sub = buildList {
                                            if (entry.isTeacher && m.room.isNotEmpty()) add(m.room)
                                            if (m.building.isNotEmpty()) add(m.building)
                                            if (!entry.isTeacher && m.teachers.isNotEmpty()) add(m.teachers.joinToString(", "))
                                        }.joinToString(", ")
                                        if (sub.isNotEmpty()) {
                                            Text(sub, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = c.textSecondary)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        onClick = { onJumpToGroup(m.group) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = c.surfaceMuted,
                                    ) {
                                        Text(
                                            text = m.group,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.text,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = c.borderSubtle)
            }
        }
    }
}

@Composable
fun BellsScreen(
    schedule: Schedule?,
    nowMillis: Long,
) {
    val c = LocalKgkColors.current
    val bells = schedule?.bells?.ifEmpty { Parser.defaultBells } ?: Parser.defaultBells
    val nowTime = remember(nowMillis) { LocalTime.now(Parser.collegeZone) }
    val nowMins = nowTime.hour * 60 + nowTime.minute

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "bells_header") {
            Text(
                text = "Звонки",
                style = MaterialTheme.typography.headlineLarge,
                color = c.text,
            )
        }

        item(key = "bells_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = c.surface,
                border = BorderStroke(1.dp, c.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    bells.forEachIndexed { idx, bell ->
                        val active = ScheduleHelpers.isBellPeriodActive(bell, nowTime)
                        val innerBreak = remember(bell.halves) { ScheduleHelpers.getInnerBreak(bell.halves) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (active) c.accentSoft else Color.Transparent)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (bell.pairNumber == 0) "КЧ" else bell.pairNumber.toString(),
                                fontFamily = ManropeFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                                color = if (active) c.accent else c.textSecondary,
                                modifier = Modifier.width(36.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bell.timeSpan,
                                    fontFamily = ManropeFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp,
                                    color = c.text,
                                )
                                val halvesLine = buildString {
                                    if (bell.halves.size >= 2) {
                                        append("${bell.halves[0]} и ${bell.halves[1]}")
                                    } else {
                                        append(ScheduleHelpers.formatPairTitle(bell.pairNumber, bell.label))
                                    }
                                    if (innerBreak != null) {
                                        append(", перемена ${innerBreak.third} мин")
                                    }
                                }
                                Text(
                                    text = halvesLine,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = c.textSecondary,
                                )
                            }
                            if (active) {
                                Text(
                                    text = "идёт",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.accent,
                                )
                            }
                        }

                        val nextBell = bells.getOrNull(idx + 1)
                        val gap = if (nextBell != null) {
                            ScheduleHelpers.computeBreakBetween(bell.timeSpan, nextBell.timeSpan)
                        } else null

                        if (gap != null) {
                            val (bStart, bEnd, bMins) = gap
                            val gapNow = nowMins in bStart until bEnd
                            HorizontalDivider(thickness = 1.dp, color = c.borderSubtle)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(c.surfaceMuted.copy(alpha = 0.55f))
                                    .padding(horizontal = 16.dp, vertical = 7.dp),
                            ) {
                                val text = buildString {
                                    append(if (bMins >= 25) "Большая перемена $bMins мин" else "Перемена $bMins мин")
                                    if (gapNow) append(", сейчас")
                                }
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (gapNow) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (gapNow) c.accent else c.textSecondary,
                                )
                            }
                        }

                        if (idx < bells.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = c.borderSubtle)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilterChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalKgkColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) c.primaryBtnBg else c.surface,
        border = if (selected) null else BorderStroke(1.dp, c.border),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp),
            color = if (selected) c.primaryBtnText else c.text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}
