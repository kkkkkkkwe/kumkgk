package ru.kumgk.schedule

import org.jsoup.Jsoup
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import java.text.Normalizer

data class SessionEvent(val date: LocalDate, val group: String, val title: String, val room: String,
                        val building: String, val start: Int?, val end: Int?)
data class SessionPublication(val events: List<SessionEvent>, val groups: Set<String>, val fetchedAtMs: Long, val current: Boolean = true)
data class SearchHit(val kind: String, val name: String, val entry: DirectoryEntry? = null)
data class RoomAvailability(val kind: String, val label: String, val minutes: Int? = null)

object NativeInsights {
    private const val PAIR_TTL = 5 * 60_000L
    private const val SESSION_TTL = 30 * 60_000L
    private val corpus = Regex("""кор(?:п(?:ус(?:е|а)?)?)?\.?\s*№?\s*(\d+)""", RegexOption.IGNORE_CASE)
    private val roomPrefix = Regex("""^(?:аудитория|ауд|кабинет|каб)\.?\s*№?\s*""")
    private val cleanPunct = Regex("""[^\p{L}\p{N}]+""")
    private fun clean(v: String) = Normalizer.normalize(v, Normalizer.Form.NFKC).lowercase(Locale.ROOT).replace('ё','е').trim()
    private fun words(v: String) = clean(v).replace(cleanPunct, " ").trim()
    private fun compact(v: String) = words(v).replace(" ", "")
    private fun groupKey(v: String): String {
        val lookup = "abcehkmoptxy"
        val cyrillic = "авсенкмортху"
        return compact(v).map { if (it in lookup) cyrillic[lookup.indexOf(it)] else it }.joinToString("")
    }
    fun roomKey(v: String) = compact(clean(v).substringBefore('·').replace(corpus, "").replace(roomPrefix, ""))
    fun buildingKey(v: String): String = corpus.find(v)?.groupValues?.get(1) ?: compact(v)
    fun publishedBuilding(v: String): String = corpus.findAll(v).map { it.groupValues[1] }.distinct().toList().singleOrNull()?.let { "Корпус $it" } ?: ""
    fun confirmedBuilding(slot: LessonSlot): String = slot.sourceBuilding ?: slot.building.ifBlank { publishedBuilding(slot.rawRoom) }
    fun searchDirectory(query: String, groups: List<String>, teachers: List<DirectoryEntry>, rooms: List<DirectoryEntry>): List<SearchHit> {
        val normalized = words(query)
        val parts = normalized.split(" ").filter { it.isNotBlank() }.toMutableList()
        val role = when (parts.firstOrNull()) {
            "группа", "группы", "гр" -> "group"
            "преподаватель", "преподаватели", "преп" -> "teacher"
            "аудитория", "ауд", "кабинет", "каб" -> "room"
            else -> null
        }
        if (role != null) parts.removeAt(0)
        val q = parts.joinToString(" ")
        val pool = groups.distinct().map { SearchHit("group", it) } + teachers.map { SearchHit("teacher", it.name, it) } + rooms.map { SearchHit("room", it.name, it) }
        return pool.mapNotNull { hit ->
            if (role != null && role != hit.kind) return@mapNotNull null
            val building = hit.entry?.building.orEmpty()
            val name = if (hit.kind == "group") groupKey(hit.name) else compact(hit.name)
            val term = if (hit.kind == "group") groupKey(q) else compact(q)
            val room = if (hit.kind == "room") roomKey(hit.name) else ""
            val hay = words(hit.name + " " + building).split(" ")
            val score = when {
                q.isEmpty() -> 1
                name == term || room == term -> 110
                name.startsWith(term) -> 90
                name.contains(term) -> 75
                parts.all { p -> hay.any { it.startsWith(p) } } -> 60
                else -> return@mapNotNull null
            }
            hit to (score + if (hit.kind == "room" && room == term && term.all { it.isDigit() }) 15 else 0)
        }.sortedWith(compareByDescending<Pair<SearchHit, Int>> { it.second }.thenBy { it.first.name }).map { it.first }
          .distinctBy { it.entry?.id ?: "g:" + groupKey(it.name) }
    }

    private fun fresh(stamp: Long, now: Long, ttl: Long): Boolean = stamp > 0 && now - stamp in -60_000L..ttl
    private fun completeRow(slots: List<LessonSlot>?, bells: List<BellPeriod>): Boolean =
        slots != null && slots.isNotEmpty() && bells.isNotEmpty() &&
        slots.map { it.pairNumber }.toSet().size == slots.size &&
        bells.map { it.pairNumber }.toSet().size == bells.size &&
        bells.all { b -> slots.any { it.pairNumber == b.pairNumber } } &&
        slots.all { !it.sourceIncomplete && (it.isEmpty || it.title.isNotBlank()) }

    fun canTrack(schedule: Schedule?, entity: String, role: UserRole, nowMillis: Long,
                 fetchedAtMs: Long, unavailable: Boolean): Boolean {
        if (schedule?.date == null || schedule.sourceIncomplete || unavailable || !fresh(fetchedAtMs, nowMillis, PAIR_TTL) || entity.isBlank()) return false
        return if (role == UserRole.STUDENT) completeRow(schedule.groups[entity],schedule.bells)
        else schedule.groups.isNotEmpty() && schedule.groups.values.all { completeRow(it,schedule.bells) }
    }
    private fun interval(text: String): Pair<Int,Int>? = ScheduleHelpers.parseSpanMinutes(text.replace('—','–'))?.takeIf {
        it.first >= 0 && it.second <= 1439 && it.first < it.second
    }

    // Do not infer a future end for exams or consultation. The official tables often list only start time.
    fun canShowFreeRooms(schedule: Schedule?, nowMillis: Long, fetchedAtMs: Long,
                         isOffline: Boolean, sessions: SessionPublication?): Boolean {
        if (schedule?.date == null || schedule.sourceIncomplete || isOffline || !fresh(fetchedAtMs,nowMillis,PAIR_TTL) ||
            sessions == null || !sessions.current || !fresh(sessions.fetchedAtMs,nowMillis,SESSION_TTL) || schedule.groups.isEmpty()) return false
        if (!schedule.groups.values.all { completeRow(it,schedule.bells) }) return false
        if (schedule.groups.values.flatten().any { !it.isEmpty && (roomKey(it.room.ifBlank { it.rawRoom }).isBlank() || interval(it.timeSpan)==null) }) return false
        return sessions.events.none { it.date == schedule.date && roomKey(it.room).isBlank() }
    }

    private data class Booking(val room: String, val building: String, val from: Int?, val until: Int?)
    private fun bookings(s: Schedule, publication: SessionPublication): List<Booking> {
        val ordinary = s.groups.values.flatten().filterNot { it.isEmpty }.mapNotNull {
            val t = interval(it.timeSpan) ?: return@mapNotNull null
            Booking(it.room.ifBlank { it.rawRoom.substringBefore('·') }, confirmedBuilding(it), t.first, t.second)
        }
        return ordinary + publication.events.filter { it.date == s.date && it.room.isNotBlank() }.map {
            Booking(it.room,it.building,it.start,it.end)
        }
    }
    private fun match(all: List<Booking>, room: String, building: String): List<Booking> {
        val r = roomKey(room); val b = buildingKey(building.ifBlank { publishedBuilding(room) })
        if (r.isBlank() || b.isBlank() || all.none { roomKey(it.room)==r && buildingKey(it.building)==b }) return emptyList()
        return all.filter { roomKey(it.room)==r && (it.building.isBlank() || buildingKey(it.building)==b) }
    }
    fun verifiedFreeRooms(schedule: Schedule?, pairNumber: Int, nowMillis: Long, fetchedAtMs: Long,
                          isOffline: Boolean, sessions: SessionPublication?): List<Pair<String,String>> {
        if (schedule == null || sessions == null || !canShowFreeRooms(schedule,nowMillis,fetchedAtMs,isOffline,sessions)) return emptyList()
        val t = interval(schedule.bells.firstOrNull { it.pairNumber==pairNumber }?.timeSpan.orEmpty()) ?: return emptyList()
        val all = bookings(schedule,sessions)
        return all.filter { it.building.isNotBlank() }.distinctBy { roomKey(it.room)+"|"+buildingKey(it.building) }.filter { b ->
            match(all,b.room,b.building).none { (it.from==null || it.from < t.second) && (it.until==null || it.until > t.first) }
        }.map { it.room to it.building }.sortedWith(compareBy({ it.first }, { it.second }))
    }

    private fun unknown(label: String = "Занятость не подтверждена") = RoomAvailability("unknown",label)
    private fun time(n:Int) = "%02d:%02d".format(Locale.ROOT,n/60,n%60)
    fun roomAvailability(schedule: Schedule?, room:String, building:String, nowMillis:Long,
                         fetchedAtMs:Long, isOffline:Boolean, sessions:SessionPublication?): RoomAvailability {
        if (schedule == null || sessions == null || !canShowFreeRooms(schedule,nowMillis,fetchedAtMs,isOffline,sessions)) return unknown()
        val now = Instant.ofEpochMilli(nowMillis).atZone(Parser.collegeZone)
        if (schedule.date != now.toLocalDate()) return unknown("Таймер доступен только на сегодня")
        val min = now.hour*60+now.minute
        val matching = match(bookings(schedule,sessions),room,building)
        if (matching.isEmpty()) return unknown()
        val active = matching.filter { (it.from==null || it.from <= min) && (it.until==null || it.until > min) }
        if (active.any { it.from != null && it.until != null && it.building.isNotBlank() }) return RoomAvailability("busy","Сейчас идёт занятие")
        if (active.isNotEmpty()) return unknown(if (active.any { it.from != null && it.until==null && it.building.isNotBlank() }) "Время окончания не опубликовано" else "Занятость не подтверждена")
        val next = matching.mapNotNull { it.from }.filter { it > min }.minOrNull()
            ?: return RoomAvailability("no-more","На сегодня больше нет опубликованных занятий")
        val remain = next-min
        return RoomAvailability("free-until","По расписанию свободна до "+time(next)+" · $remain мин",remain)
    }

    data class CalendarSelection(val chosenDate:LocalDate, val availableDates:List<LocalDate>)

    // Ordinary publication dates remain global so users may inspect a published day even if
    // their group has no row. Session dates are evidence only for their own published group.
    // A manually opened unpublished day remains accessible, but may not leak to a new profile.
    fun calendarSelection(role:UserRole, group:String?, picked:LocalDate?, explicitForScope:Boolean,
                          today:LocalDate, days:List<Schedule>, sessions:SessionPublication?,
                          globalSessionDates:Boolean=false):CalendarSelection {
        val ordinary = days.mapNotNull { it.date }
        val groupSessions = when {
            globalSessionDates -> sessions?.events.orEmpty().map { it.date }
            role == UserRole.STUDENT && !group.isNullOrBlank() -> sessions?.events.orEmpty().filter { it.group == group }.map { it.date }
            else -> emptyList()
        }
        val published = (ordinary + groupSessions + today).distinct()
        val chosen = picked?.takeIf { explicitForScope || it in published } ?: today
        return CalendarSelection(chosen,(published + chosen).distinct().sorted())
    }

    fun chooseGroupDate(group:String, selected:LocalDate, today:LocalDate, days:List<Schedule>, sessions:SessionPublication?):LocalDate {
        val known = (days.filter { group in it.groups }.mapNotNull { it.date } +
            sessions?.events.orEmpty().filter { it.group == group }.map { it.date }).distinct().sorted()
        return if (selected in known) selected else known.firstOrNull { !it.isBefore(today) } ?: known.lastOrNull() ?: selected
    }
    fun hasCurrentSession(sessions:SessionPublication?, nowMillis:Long):Boolean =
        sessions != null && sessions.current && fresh(sessions.fetchedAtMs,nowMillis,SESSION_TTL)

    fun directory(schedule: Schedule?, sessions: SessionPublication?): Pair<List<DirectoryEntry>,List<DirectoryEntry>> {
        val (teachers,rooms) = ScheduleHelpers.buildDirectoryIndex(schedule)
        val seen = rooms.associateBy { roomKey(it.name)+"|"+buildingKey(it.building) }.toMutableMap()
        sessions?.events.orEmpty().filter { it.date == schedule?.date && it.room.isNotBlank() }.forEach { e ->
            val key = roomKey(e.room)+"|"+buildingKey(e.building)
            seen.putIfAbsent(key,DirectoryEntry("r:$key",listOf(e.room,e.building).filter { it.isNotBlank() }.joinToString(" · "),false,e.building,emptyList()))
        }
        return teachers to seen.values.sortedBy { it.name }
    }

    // Strict official session table format; reject partial or shifted rows, do not assume success for unrelated page.
    private val headingDate = Regex("""^(\d{1,2})\.(\d{1,2})\.(20\d\d|\d\d)(?!\d)""")
    private val groupPattern = Regex("""\d{1,2}[\p{L}]{1,12}-\d{2}""")
    private val location = Regex("""(?:(?:а\s*у|у\s*а)\s*д(?:итори[яи])?|каб(?:инет)?)\.?\s*№?\s*(\d{1,3}(?:[/-]\d+)?[а-яa-z]?)(?=\s|[,.;)]|кор|$)""", RegexOption.IGNORE_CASE)
    private val namedLocation = Regex("""(?:мастерски[ех]|мастерская|спортзал|актовый\s+зал|библиотека)""", RegexOption.IGNORE_CASE)
    private val clock = Regex("""(?:^|\s)(?:(?:начало|в|с)\s+(\d{1,2}[.:]\d{2})|(\d{1,2}:\d{2}))(?![.\d])(?:\s*[-–—]\s*(\d{1,2}[.:]\d{2}))?""", RegexOption.IGNORE_CASE)
    private fun minutes(v:String):Int? {
        val p=v.trim().split(':','.')
        val h=p.getOrNull(0)?.toIntOrNull() ?: return null
        val m=p.getOrNull(1)?.toIntOrNull() ?: return null
        return (h*60+m).takeIf { h in 0..23 && m in 0..59 }
    }
    fun parseSession(html: String, fetchedAtMs: Long): SessionPublication {
        val events = mutableListOf<SessionEvent>()
        val groups = mutableSetOf<String>()
        val doc = Jsoup.parse(html)
        for (table in doc.select("table")) {
            val footer = buildString {
                for (s in table.nextElementSiblings()) {
                    val text = s.text()
                    if (s.tagName()=="table" || Regex("утверждено|расписание\\s+сессии|приказ\\s+от",RegexOption.IGNORE_CASE).containsMatchIn(text)) break
                    append(text).append(' ')
                }
            }
            fun commonStart(kind:String):Int? = Regex("начало\\s+"+kind+"\\s*[:–—-]?\\s*(\\d{1,2}[:.]\\d{2})(?!\\d)",RegexOption.IGNORE_CASE)
                .findAll(footer).map { minutes(it.groupValues[1]) }.distinct().toList().singleOrNull()
            val exam = commonStart("экзамен(?:а|ов)")
            val consult = commonStart("консультаци[ийя]+")
            var dates = emptyList<LocalDate?>()
            for (row in table.select("tr").toList().filter { it.closest("table")==table }) {
                val cells = row.children().toList().filter { it.tagName() in setOf("td","th") }
                val labels = cells.map { it.text().replace('\u00a0',' ').trim() }
                if (labels.firstOrNull()?.matches(Regex("групп[аы]",RegexOption.IGNORE_CASE)) == true) {
                    dates=labels.map { s -> headingDate.find(s.replace(Regex("\\s+"),""))?.let { m ->
                        val y=m.groupValues[3].toInt()
                        runCatching { LocalDate.of(if(y<100)2000+y else y,m.groupValues[2].toInt(),m.groupValues[1].toInt()) }.getOrNull()
                    } }
                    require(dates.any { it!=null } && labels.indices.none { i -> labels[i].firstOrNull()?.isDigit()==true && dates[i]==null })
                    continue
                }
                if (dates.isEmpty() || labels.all { it.isBlank() }) continue
                require(cells.size==dates.size && cells.none { c -> listOf("rowspan","colspan").any { c.hasAttr(it) && c.attr(it)!="1" } })
                val group = labels[0].uppercase(Locale.ROOT).replace(Regex("\\s+"),"").replace(Regex("[–—−‑]"),"-")
                require(groupPattern.matches(group))
                groups.add(group)
                dates.forEachIndexed { i,date ->
                    val raw=labels[i]
                    if (date!=null && raw.isNotBlank() && !Regex("[-–—]+").matches(raw)) {
                        val loc=location.find(raw)
                        val named=namedLocation.find(raw)
                        val roomTokens = (location.findAll(raw).map { roomKey(it.groupValues[1]) }.toList() +
                            namedLocation.findAll(raw).map { roomKey(it.value) }.toList()).distinct()
                        // Session record still displays title, but unknown room prevents any certainty about vacancies.
                        val room = if (roomTokens.size > 1) "" else loc?.groupValues?.get(1)?.let { "Ауд. $it" } ?: named?.value.orEmpty()
                        val building=publishedBuilding(raw)
                        val c=clock.find(raw)
                        val start=if(c!=null) minutes(c.groupValues[1].ifBlank { c.groupValues[2] }) else if(raw.contains("консультаци",true)) consult else exam
                        val end=c?.groupValues?.get(3)?.let(::minutes)?.takeIf { start!=null && it>start }
                        val title=raw.replace(location," ").replace(corpus," ").replace(namedLocation," ").replace(Regex("\\s+")," ").trim(' ', ',', ';').ifBlank { raw }
                        events.add(SessionEvent(date,group,title,room,building,start,end))
                    }
                }
            }
        }
        require(groups.isNotEmpty() && events.isNotEmpty()) { "Официальная таблица сессии не найдена" }
        return SessionPublication(events,groups,fetchedAtMs)
    }
}
