package ru.kumgk.schedule

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val shortDate = DateTimeFormatter.ofPattern("EEE, dd.MM", Locale.forLanguageTag("ru"))

@Composable
fun CalendarRail(dates: List<LocalDate>, selected: LocalDate?, onDate: (String) -> Unit) {
    val rail = rememberLazyListState()
    LaunchedEffect(dates, selected) {
        val i = dates.indexOf(selected)
        if (i >= 0) rail.animateScrollToItem(i)
    }
    LazyRow(state = rail, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(dates, key = { it.toString() }) { date ->
            FilterChipButton(label = date.format(shortDate), selected = date == selected, onClick = { onDate(date.toString()) })
        }
    }
}

@Composable
fun WeeklyOverview(selected: LocalDate, publication: List<Schedule>, group: String, teacher: String?,
                   offline: Boolean, onChooseDate: (String) -> Unit, sessions: SessionPublication? = null, nowMillis: Long = System.currentTimeMillis()) {
    val c = LocalKgkColors.current
    var open by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val start = selected.minusDays((selected.dayOfWeek.value - 1).toLong())
    Surface(color = c.surface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            TextButton(onClick = { open = !open }, contentPadding = PaddingValues(0.dp)) {
                Text("Неделя · " + start.format(shortDate) + " — " + start.plusDays(6).format(shortDate) + if (open) "  ▴" else "  ▾", color = c.text)
            }
            if (open) (0L..6L).forEach { i ->
                val date = start.plusDays(i)
                val day = publication.firstOrNull { it.date == date }
                val lessons = (if (teacher != null) day?.let { ScheduleHelpers.buildTeacherSlots(it, teacher) } else day?.groups?.get(group)).orEmpty().filterNot { it.isEmpty }
                val exams = if (teacher == null) sessions?.events.orEmpty().filter { it.date == date && it.group == group } else emptyList()
                val ordinary = if (lessons.isEmpty()) "Нет опубликованных обычных пар" else lessons.size.toString() + " пар · " + lessons.joinToString(", ") { it.title }
                val summary = ordinary + if (exams.isEmpty()) "" else " · Сессия: " + exams.joinToString(", ") { it.title } + if (NativeInsights.hasCurrentSession(sessions,nowMillis)) "" else " (требуется обновить)"

                HorizontalDivider(color = c.border)
                Surface(onClick = { onChooseDate(date.toString()) }, color = if (date == selected) c.surfaceMuted else c.surface) {
                    Column(Modifier.fillMaxWidth().padding(10.dp)) {
                        Text(date.format(shortDate), color = if (date == selected) c.accent else c.text, style = MaterialTheme.typography.titleSmall)
                        Text(summary + if (offline && day != null) " · сохранённые данные" else "", color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

// Claim deliberate horizontal gestures before the list can misinterpret them as a tap or scroll.
@Composable
fun scheduleGestures(list: LazyListState, loading: Boolean, onRefresh: () -> Unit, onSwipeDay: (Int) -> Unit): Modifier {
    val refresh by rememberUpdatedState(onRefresh)
    val swipe by rememberUpdatedState(onSwipeDay)
    val busy by rememberUpdatedState(loading)
    return Modifier.pointerInput(list) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val border = 24.dp.toPx()
            var horizontal = false
            var pulling = false
            val canPull = !busy && !list.canScrollBackward
            var rejected = down.position.x < border || down.position.x > size.width - border
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (event.changes.count { it.pressed } > 1) rejected = true
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (!horizontal && !pulling && !rejected && maxOf(abs(dx),abs(dy)) >= viewConfiguration.touchSlop) {
                    horizontal = abs(dx) > abs(dy) * 1.65f
                    pulling = canPull && dy > abs(dx) * 1.65f
                    rejected = !horizontal && !pulling
                }
                if ((horizontal || pulling) && !rejected) change.consume()
                if (!change.pressed) {
                    if (horizontal && !rejected && abs(dx) >= 70.dp.toPx() && abs(dx) > abs(dy) * 1.5f) swipe(if (dx < 0) 1 else -1)
                    if (pulling && !rejected && !busy && dy >= 78.dp.toPx() && dy > abs(dx) * 1.5f) refresh()
                    break
                }
            } while (true)
        }
    }
}

@Composable
fun SessionPanel(date: LocalDate?, group: String, sessions: SessionPublication?, loading: Boolean,
                 nowMillis: Long, onChooseDate: (String) -> Unit, onOpenRoom: (String) -> Unit) {
    val c = LocalKgkColors.current
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val relevant = sessions?.events.orEmpty().filter { it.group == group }.sortedWith(compareBy({ it.date }, { it.start ?: 1440 }))
    val today = relevant.filter { it.date == date }
    val next = relevant.filter { date != null && it.date.isAfter(date) }.firstOrNull()
    val current = NativeInsights.hasCurrentSession(sessions,nowMillis)
    Surface(color = c.surface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("Сессия и практика", color = c.text, style = MaterialTheme.typography.titleMedium)
            Text(when {
                loading -> "Обновляем официальную таблицу…"
                sessions == null -> "Источник сессии недоступен. Проверьте сайт колледжа."
                current -> "Официальная таблица · " + ScheduleHelpers.formatTimestamp(sessions.fetchedAtMs)
                else -> "Сохранённая копия, проверьте актуальность · " + ScheduleHelpers.formatTimestamp(sessions.fetchedAtMs)
            }, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
            if (sessions != null) {
                if (today.isEmpty()) {
                    Text("Для $group нет опубликованных записей сессии на эту дату.", color = c.textSecondary)
                }
                today.forEach { e ->
                    Surface(color = c.surfaceMuted,shape = RoundedCornerShape(10.dp),modifier=Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            val start = e.start?.let(ScheduleHelpers::formatMinutesToTime) ?: "Начало не опубликовано"
                            val end = e.end?.let { " — " + ScheduleHelpers.formatMinutesToTime(it) } ?: " · окончание не указано"
                            Text(start + end, color = c.accent, style = MaterialTheme.typography.labelMedium)
                            Text(e.title, color = c.text, style = MaterialTheme.typography.titleMedium)
                            val location = listOf(e.room,e.building).filter { it.isNotBlank() }.joinToString(" · ")
                            Text(location.ifBlank { "Аудитория не указана" }, color = c.textSecondary)
                            if (e.room.isNotBlank()) TextButton(onClick = { onOpenRoom(location) }) { Text("Аудитория",color=c.accent) }
                        }
                    }
                }
                if (next != null) TextButton(onClick = { onChooseDate(next.date.toString()) }) {
                    Text("Следующая запись · " + next.date.format(shortDate) + " · " + next.title, color=c.accent)
                }
            }
            TextButton(onClick = { uri.openUri(Parser.SESSION_URL) }) { Text("Открыть источник колледжа",color=c.accent) }
        }
    }
}
