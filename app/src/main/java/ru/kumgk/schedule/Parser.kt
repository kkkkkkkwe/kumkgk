package ru.kumgk.schedule

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class BellPeriod(
    val pairNumber: Int,
    val timeSpan: String,
    val halves: List<String>,
    val label: String = "",
)

enum class UserRole {
    STUDENT,
    TEACHER,
}

data class LessonSlot(
    val pairNumber: Int,
    val timeSpan: String,
    val halves: List<String>,
    val title: String,
    val teachers: List<String>,
    val details: List<String>,
    val room: String,
    val building: String,
    val rawRoom: String,
    val isEmpty: Boolean,
    val isCustomTime: Boolean,
    val label: String = "",
    val groups: List<String> = emptyList(),
    val sourceIncomplete: Boolean = false,
    val sourceBuilding: String? = null,
)

data class Schedule(
    val date: LocalDate?,
    val dateText: String,
    val weekdayText: String,
    val bells: List<BellPeriod>,
    val groups: Map<String, List<LessonSlot>>,
    val sourceIncomplete: Boolean = false,
)

data class DirectorySlot(
    val pairNumber: Int,
    val timeSpan: String,
    val group: String,
    val title: String,
    val room: String,
    val building: String,
    val teachers: List<String>,
    val label: String = "",
)

data class DirectoryEntry(
    val id: String,
    val name: String,
    val isTeacher: Boolean,
    val building: String,
    val slots: List<DirectorySlot>,
)

enum class LiveKind {
    ACTIVE,
    BREAK,
    UPCOMING,
    FINISHED,
    FUTURE_DAY,
    PAST_DAY,
    UNKNOWN,
}

data class LiveStatus(
    val kind: LiveKind,
    val label: String,
    val sublabel: String,
    val activePairNumber: Int?,
    val nextPairNumber: Int?,
    val progressPercent: Int,
    val isHalfBreak: Boolean = false,
    val breakTotalMinutes: Int = 0,
)

object Net {
    const val KUMGK_URL = "https://kumgk.ru/raspisanie-zanyatij"

    fun fetch(): String = fetchPage(KUMGK_URL)
    fun fetchSession(): String = fetchPage(Parser.SESSION_URL)

    private fun fetchPage(initial: String): String {
        var url = URL(initial)
        repeat(4) {
            require(url.protocol == "https" && url.host.lowercase() in setOf("kumgk.ru", "www.kumgk.ru") &&
                url.port in setOf(-1, 443) && url.userInfo == null) { "Неизвестный адрес источника" }
            val c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15000
            c.readTimeout = 20000
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) KumGKSchedule/2.5")
            c.setRequestProperty("Accept", "text/html,application/xhtml+xml")
            try {
                val status = c.responseCode
                if (status in setOf(301, 302, 303, 307, 308)) {
                    url = URL(url, c.getHeaderField("Location") ?: throw IOException("Нет адреса перенаправления"))
                } else {
                    if (status != 200) throw IOException("HTTP $status")
                    val limit = 8 * 1024 * 1024
                    if (c.contentLengthLong > limit) throw IOException("Слишком большой документ")
                    return c.inputStream.use { input ->
                        val out = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(16384)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            if (out.size() + count > limit) throw IOException("Слишком большой документ")
                            out.write(buffer, 0, count)
                        }
                        out.toString("UTF-8")
                    }
                }
            } finally { c.disconnect() }
        }
        throw IOException("Слишком много перенаправлений")
    }
}

object Parser {
    val defaultBells = listOf(
        BellPeriod(1, "08:30–10:05", listOf("08:30–09:15", "09:20–10:05"), "1 пара"),
        BellPeriod(2, "10:15–11:50", listOf("10:15–11:00", "11:05–11:50"), "2 пара"),
        BellPeriod(3, "12:30–14:05", listOf("12:30–13:15", "13:20–14:05"), "3 пара"),
        BellPeriod(4, "14:15–15:50", listOf("14:15–15:00", "15:05–15:50"), "4 пара"),
        BellPeriod(5, "16:00–17:35", listOf("16:00–16:45", "16:50–17:35"), "5 пара"),
    )

    private val months = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря",
    )

    private val pairHeaderRe = Regex("""(\d+)\s*пара""", RegexOption.IGNORE_CASE)
    private val rangeRe = Regex("""(\d{1,2})[.:]\s*(\d{2})\s*[-–—]\s*(\d{1,2})[.:]\s*(\d{2})""")
    private val buildingRe = Regex("""корп(?:ус)?\.?\s*(\d+)""", RegexOption.IGNORE_CASE)
    private val audRe = Regex("""ауд(?:итория)?\.?\s*([0-9а-яёa-z/-]+)""", RegexOption.IGNORE_CASE)
    private val specialRoomRe = Regex(
        """(стол(?:овая)?\.?|спорт\.?\s*зал|акт\.?\s*зал|мастерск(?:ая|ие|их)?\.?|библиот(?:ека)?\.?|дистант|лаб(?:оратория)?\.?\s*\d*)""",
        RegexOption.IGNORE_CASE,
    )
    private val teacherRe = Regex(
        """([А-ЯЁ][а-яё-]{2,})\s*([А-ЯЁ])\.\s*([А-ЯЁ])\.?|([А-ЯЁ][а-яё-]{2,})\s+([А-ЯЁ])([А-ЯЁ])\.?(?=\s|$|,)|([А-ЯЁ][а-яё-]{2,})\s+([А-ЯЁ])\.(?=\s|$|,)""",
    )
    private val dashRe = Regex("""^[-–—.\s]*$""")
    private val trimEdgePunctRe = Regex("""^[,;\s]+|[,;\s]+$""")

    private data class ColumnMeta(
        val colIndex: Int,
        val pairNumber: Int,
        val label: String,
        val isSpacer: Boolean = false,
    )

    fun normGroup(s: String): String = s.replace(Regex("""\s+"""), "").uppercase()

    private fun extractLines(el: Element): List<String> {
        val clone = el.clone()
        clone.select("br").after("\n")
        clone.select("p, div, li").forEach { it.appendText("\n") }
        val text = clone.text().replace('\u00A0', ' ')
        return text
            .split('\n')
            .map { it.replace(Regex("""\s+"""), " ").trim() }
            .filter { it.isNotEmpty() }
    }

    private fun extractTimeRanges(text: String): Pair<String, List<String>> {
        val halves = mutableListOf<String>()
        val allTimes = mutableListOf<String>()
        for (match in rangeRe.findAll(text)) {
            val start = match.groupValues[1].padStart(2, '0') + ":" + match.groupValues[2]
            val end = match.groupValues[3].padStart(2, '0') + ":" + match.groupValues[4]
            halves.add("$start–$end")
            allTimes.add(start)
            allTimes.add(end)
        }
        return if (allTimes.size >= 2) {
            "${allTimes.first()}–${allTimes.last()}" to halves
        } else {
            "" to emptyList()
        }
    }

    private data class RoomParseResult(
        val room: String,
        val building: String,
        val rawRoom: String,
        val cleanedText: String,
    )

    private fun parseRoomAndBuilding(raw: String): RoomParseResult {
        var working = raw
        var building = ""
        var room = ""
        val rawParts = mutableListOf<String>()

        val bMatch = buildingRe.find(working)
        if (bMatch != null) {
            building = "Корпус ${bMatch.groupValues[1]}"
            rawParts.add(bMatch.value.trim())
            working = buildingRe.replaceFirst(working, " ")
        }

        val aMatch = audRe.find(working)
        if (aMatch != null) {
            room = "Ауд. ${aMatch.groupValues[1]}"
            rawParts.add(0, aMatch.value.trim())
            working = audRe.replaceFirst(working, " ")
        } else {
            val sMatch = specialRoomRe.find(working)
            if (sMatch != null) {
                val token = sMatch.groupValues[1].trim()
                room = when {
                    token.startsWith("стол", ignoreCase = true) -> "Столовая"
                    token.startsWith("мастерские", ignoreCase = true) ||
                        token.startsWith("мастерских", ignoreCase = true) -> "Мастерские"
                    token.startsWith("мастерск", ignoreCase = true) -> "Мастерская"
                    token.startsWith("спорт", ignoreCase = true) -> "Спортзал"
                    token.startsWith("акт", ignoreCase = true) -> "Актовый зал"
                    token.startsWith("библиот", ignoreCase = true) -> "Библиотека"
                    else -> token
                }
                rawParts.add(0, token)
                working = specialRoomRe.replaceFirst(working, " ")
            }
        }

        if (building.isEmpty()) {
            val numMatch = Regex("""(\d+)""").find(room)
            val n = numMatch?.groupValues?.get(1)?.toIntOrNull()
            building = when {
                n != null && n in 50..199 -> "Корпус 1"
                n != null && n in 1..49 -> "Корпус 2"
                room.contains("мастерск", ignoreCase = true) ||
                    room.contains("столов", ignoreCase = true) -> "Корпус 2"
                else -> ""
            }
        }

        val joined = listOf(room, building).filter { it.isNotEmpty() }.joinToString(" · ")
        val rawRoom = joined.ifEmpty { rawParts.joinToString(" ").trim() }
        val cleaned = working.replace(Regex("""\s+"""), " ")
            .replace(trimEdgePunctRe, "")
            .trim()
        return RoomParseResult(room, building, rawRoom, cleaned)
    }

    private fun extractTeachers(text: String): Pair<List<String>, String> {
        val teachers = mutableListOf<String>()
        val working = teacherRe.replace(text) { m ->
            val s1 = m.groupValues[1]
            val i1 = m.groupValues[2]
            val i2 = m.groupValues[3]
            val s2 = m.groupValues[4]
            val j1 = m.groupValues[5]
            val j2 = m.groupValues[6]
            val s3 = m.groupValues[7]
            val k1 = m.groupValues[8]

            when {
                s1.isNotEmpty() -> {
                    val formatted = if (i2.isNotEmpty()) "$s1 $i1.$i2." else "$s1 $i1."
                    teachers.add(formatted)
                }
                s2.isNotEmpty() -> teachers.add("$s2 $j1.$j2.")
                s3.isNotEmpty() -> teachers.add("$s3 $k1.")
            }
            " "
        }
        val cleaned = working.replace(Regex("""\s+"""), " ")
            .replace(trimEdgePunctRe, "")
            .trim()
        return teachers to cleaned
    }

    private fun parseHeaderColumns(cells: List<Element>): List<ColumnMeta> {
        val result = mutableListOf<ColumnMeta>()
        var nextAutoPair = 1
        for (i in 1 until cells.size) {
            val txt = cells[i].text().replace('\u00A0', ' ').replace(Regex("""\s+"""), " ").trim()
            val pairMatch = pairHeaderRe.find(txt)
            when {
                txt.contains("класс", ignoreCase = true) -> {
                    result.add(ColumnMeta(colIndex = i, pairNumber = 0, label = "Классный час"))
                }
                pairMatch != null -> {
                    val num = pairMatch.groupValues[1].toIntOrNull() ?: nextAutoPair
                    nextAutoPair = maxOf(nextAutoPair, num + 1)
                    result.add(ColumnMeta(colIndex = i, pairNumber = num, label = "$num пара"))
                }
                txt.isEmpty() || dashRe.matches(txt) -> {
                    result.add(ColumnMeta(colIndex = i, pairNumber = -1, label = "", isSpacer = true))
                }
                else -> {
                    val num = nextAutoPair++
                    result.add(ColumnMeta(colIndex = i, pairNumber = num, label = txt))
                }
            }
        }
        return result
    }

    val collegeZone: ZoneId = ZoneId.of("Asia/Yekaterinburg")
    const val SESSION_URL = "https://kumgk.ru/raspisanie-zanyatij/raspisanie-sessii"

    private val datedLabel = Regex("""(?<![0-9])([0-9]{1,2})\s+([а-яё]+)\s+([0-9]{4})(?![0-9])""", RegexOption.IGNORE_CASE)

    private fun readDate(text: String): LocalDate? {
        val match = datedLabel.find(text.replace('\u00a0', ' ')) ?: return null
        val month = months.indexOf(match.groupValues[2].lowercase()) + 1
        return runCatching { LocalDate.of(match.groupValues[3].toInt(), month, match.groupValues[1].toInt()) }.getOrNull()
    }

    /** Parse publication boundaries before grouping: the same group may occur on five different dates. */
    fun parseDays(html: String): List<Schedule> {
        val doc = Jsoup.parse(html)
        val days = linkedMapOf<LocalDate, Schedule>()
        // Only headings adjacent to a schedule table establish its outside date; never use dates from navigation/footer.
        fun adjacentDate(table: Element): LocalDate? {
            var node: Element? = table
            repeat(3) {
                val current = node ?: return null
                for (prev in current.previousElementSiblings()) {
                    if (prev.tagName() == "table" || prev.selectFirst("table") != null) return null
                    val text = prev.text()
                    if (text.isBlank()) continue
                    if (text.length <= 180) readDate(text)?.let { return it }
                    if (text.length > 180) return null
                }
                node = current.parent()
            }
            return null
        }
        for (table in doc.select("table")) {
            val rows = table.select("tr").toList().filter { it.closest("table") == table }
            val headers = mutableListOf<Element>()
            val data = mutableListOf<Element>()
            var day = adjacentDate(table)
            fun flush() {
                val date = day ?: return
                if (headers.isEmpty() || data.isEmpty()) return
                val parsed = parseDay(date, headers + data)
                if (parsed.groups.isEmpty()) return
                val old = days[date]
                days[date] = if (old == null) parsed else old.copy(groups = old.groups + parsed.groups, sourceIncomplete = old.sourceIncomplete || parsed.sourceIncomplete || old.groups.keys.any { it in parsed.groups })
            }
            for (row in rows) {
                val cells = row.children().toList().filter { it.tagName() == "td" || it.tagName() == "th" }
                val first = cells.firstOrNull()?.text()?.trim().orEmpty()
                if (cells.size == 1) {
                    val marked = readDate(first)
                    if (marked != null) { flush(); data.clear(); day = marked }
                    else if (headers.isNotEmpty() && Regex("""^\d+[\p{L}\p{N}]+[-.]\d{2}$""").matches(normGroup(first))) data.add(row)
                    continue
                }
                if ((first.isBlank() || first.equals("Группа", true)) && cells.any { pairHeaderRe.containsMatchIn(it.text()) }) {
                    if (data.isNotEmpty()) { flush(); data.clear() }
                    headers.clear(); headers.add(row)
                } else if (first.equals("Время", true) && headers.isNotEmpty()) {
                    headers.removeAll { it.children().firstOrNull()?.text()?.trim().equals("Время", true) }
                    headers.add(row)
                } else if (headers.isNotEmpty() && first.isNotBlank()) {
                    data.add(row)
                }
            }
            flush()
        }
        return days.toSortedMap().values.toList()
    }

    fun selectDay(days: List<Schedule>, preferred: LocalDate = LocalDate.now(collegeZone)): Schedule? =
        days.firstOrNull { it.date == preferred } ?: days.firstOrNull { it.date?.isAfter(preferred) == true } ?: days.lastOrNull()

    fun parse(html: String): Schedule = selectDay(parseDays(html)) ?: Schedule(null, "", "", defaultBells, emptyMap())

    private fun parseDay(date: LocalDate, rows: List<Element>): Schedule {
        val dateText = date.format(DateTimeFormatter.ofPattern("dd MMMM yyyy 'г.'", Locale.forLanguageTag("ru")))
        val weekdayText = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("ru"))
        val bells = mutableListOf<BellPeriod>()
        var columnMetas = emptyList<ColumnMeta>()
        val groups = linkedMapOf<String, List<LessonSlot>>()
        var incomplete = false

        for (row in rows) {
            val cells = row.select("> th, > td").ifEmpty { row.select("th, td") }
            if (cells.size < 2) {
                if (cells.size == 1) incomplete = true
                continue
            }

            val firstCellText = cells[0].text().replace('\u00A0', ' ').replace(Regex("""\s+"""), " ").trim()
            if (firstCellText.isEmpty() || firstCellText.equals("Группа", ignoreCase = true)) {
                columnMetas = parseHeaderColumns(cells)
                continue
            }

            if (columnMetas.isNotEmpty() && cells.size != columnMetas.size + 1) incomplete = true
            if (cells.any { c -> listOf("rowspan","colspan").any { c.hasAttr(it) && c.attr(it) != "1" } }) incomplete = true

            if (firstCellText.equals("Время", ignoreCase = true)) {
                bells.clear()
                val activeCols = if (columnMetas.isNotEmpty()) {
                    columnMetas.filter { !it.isSpacer }
                } else {
                    (1 until cells.size).map { idx ->
                        ColumnMeta(colIndex = idx, pairNumber = idx, label = "$idx пара")
                    }
                }
                for (meta in activeCols) {
                    val cell = cells.getOrNull(meta.colIndex)
                    val lines = if (cell != null) extractLines(cell) else emptyList()
                    val (span, halves) = extractTimeRanges(lines.joinToString(" "))
                    if (span.isEmpty()) incomplete = true
                    val fallback = if (meta.pairNumber > 0) {
                        defaultBells.firstOrNull { it.pairNumber == meta.pairNumber }
                    } else {
                        null
                    }
                    bells.add(
                        BellPeriod(
                            pairNumber = meta.pairNumber,
                            timeSpan = span.ifEmpty { fallback?.timeSpan.orEmpty() },
                            halves = halves.ifEmpty { fallback?.halves.orEmpty() },
                            label = meta.label.ifEmpty { fallback?.label.orEmpty() },
                        ),
                    )
                }
                continue
            }

            val groupName = normGroup(firstCellText)
            if (groupName.isEmpty()) continue

            val activeCols = if (columnMetas.isNotEmpty()) {
                columnMetas.filter { !it.isSpacer }
            } else {
                (1 until cells.size).map { idx ->
                    ColumnMeta(colIndex = idx, pairNumber = idx, label = "$idx пара")
                }
            }

            val slots = mutableListOf<LessonSlot>()
            for (meta in activeCols) {
                val bell = bells.firstOrNull { it.pairNumber == meta.pairNumber }
                    ?: if (meta.pairNumber > 0) defaultBells.firstOrNull { it.pairNumber == meta.pairNumber } else null
                val cell = cells.getOrNull(meta.colIndex)
                val lines = if (cell != null) extractLines(cell) else emptyList()
                val rawJoined = lines.joinToString(" ").trim()
                val slotLabel = meta.label.ifEmpty { bell?.label.orEmpty() }

                if (lines.isEmpty() || dashRe.matches(rawJoined)) {
                    slots.add(
                        LessonSlot(
                            pairNumber = meta.pairNumber,
                            timeSpan = bell?.timeSpan.orEmpty(),
                            halves = bell?.halves.orEmpty(),
                            title = "",
                            teachers = emptyList(),
                            details = emptyList(),
                            room = "",
                            building = "",
                            rawRoom = "",
                            isEmpty = true,
                            isCustomTime = false,
                            label = slotLabel,
                            sourceIncomplete = cell == null,
                        ),
                    )
                    continue
                }

                val (customSpan, customHalves) = extractTimeRanges(rawJoined)
                val isCustomTime = customSpan.isNotEmpty()
                val timeSpan = if (isCustomTime) customSpan else bell?.timeSpan.orEmpty()
                val halves = if (isCustomTime) customHalves else bell?.halves.orEmpty()

                var room = ""
                var building = ""
                var rawRoom = ""
                val teachers = mutableListOf<String>()
                val textFragments = mutableListOf<String>()

                for (line in lines) {
                    val withoutTime = rangeRe.replace(line, " ").trim()
                    if (withoutTime.isEmpty()) continue

                    val roomParsed = parseRoomAndBuilding(withoutTime)
                    if (roomParsed.room.isNotEmpty() && room.isEmpty()) room = roomParsed.room
                    if (roomParsed.building.isNotEmpty() && building.isEmpty()) building = roomParsed.building
                    if (roomParsed.rawRoom.isNotEmpty() && rawRoom.isEmpty()) rawRoom = roomParsed.rawRoom

                    if (roomParsed.cleanedText.isNotEmpty()) {
                        val (foundTeachers, cleaned) = extractTeachers(roomParsed.cleanedText)
                        for (t in foundTeachers) {
                            if (!teachers.contains(t)) teachers.add(t)
                        }
                        if (cleaned.isNotEmpty() && cleaned != ".") {
                            textFragments.add(cleaned)
                        }
                    }
                }

                val title = textFragments.firstOrNull()
                    ?: if (teachers.isNotEmpty()) "Занятие" else rawJoined
                val details = textFragments.drop(1)
                val corpora = NativeInsights.publishedBuilding(rawJoined)
                val distinctRooms = (audRe.findAll(rawJoined).map { NativeInsights.roomKey(it.groupValues[1]) }.toList() +
                    specialRoomRe.findAll(rawJoined).map { NativeInsights.roomKey(it.groupValues[1]) }.toList()).distinct()
                val ambiguousRoom = distinctRooms.size > 1 || buildingRe.findAll(rawJoined).map { it.groupValues[1] }.distinct().count() > 1
                val combinedRawRoom = rawRoom.ifEmpty {
                    listOf(room, building).filter { it.isNotEmpty() }.joinToString(" · ")
                }

                slots.add(
                    LessonSlot(
                        pairNumber = meta.pairNumber,
                        timeSpan = timeSpan,
                        halves = halves,
                        title = title,
                        teachers = teachers,
                        details = details,
                        room = room,
                        building = building,
                        rawRoom = combinedRawRoom,
                        isEmpty = false,
                        isCustomTime = isCustomTime,
                        label = slotLabel,
                        sourceBuilding = if (corpora == building) null else corpora,
                        sourceIncomplete = ambiguousRoom,
                    ),
                )
            }

            if (groups.containsKey(groupName)) incomplete = true
            groups[groupName] = slots
        }

        val finalBells = bells.ifEmpty { defaultBells }
        return Schedule(date, dateText, weekdayText, finalBells, groups, incomplete || bells.isEmpty())
    }
}

object ScheduleHelpers {
    private val spanSep = Regex("""[–-]""")

    fun parseSpanMinutes(span: String): Pair<Int, Int>? {
        val parts = span.split(spanSep)
        if (parts.size != 2) return null
        val s = parseTimeToMinutes(parts[0]) ?: return null
        val e = parseTimeToMinutes(parts[1]) ?: return null
        return s to e
    }

    private fun parseTimeToMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatMinutesToTime(mins: Int): String {
        val h = (mins / 60).coerceIn(0, 23)
        val m = (mins % 60).coerceIn(0, 59)
        return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
    }

    fun formatPairCode(pairNumber: Int, label: String = ""): String {
        if (pairNumber == 0 || label.contains("класс", ignoreCase = true)) return "КЧ"
        return pairNumber.toString().padStart(2, '0')
    }

    fun formatPairTitle(pairNumber: Int, label: String = ""): String {
        if (label.isNotEmpty()) return label
        return if (pairNumber == 0) "Классный час" else "$pairNumber пара"
    }

    private fun formatPairGenitive(pairNumber: Int, label: String = ""): String {
        return if (pairNumber == 0 || label.contains("класс", ignoreCase = true)) {
            "классного часа"
        } else {
            "$pairNumber пары"
        }
    }

    fun getInnerBreak(halves: List<String>): Triple<Int, Int, Int>? {
        if (halves.size < 2) return null
        val first = parseSpanMinutes(halves[0]) ?: return null
        val second = parseSpanMinutes(halves[1]) ?: return null
        val diff = second.first - first.second
        return if (diff > 0) Triple(first.second, second.first, diff) else null
    }

    fun computeBreakBetween(prevSpan: String, nextSpan: String): Triple<Int, Int, Int>? {
        val prev = parseSpanMinutes(prevSpan) ?: return null
        val next = parseSpanMinutes(nextSpan) ?: return null
        val diff = next.first - prev.second
        return if (diff > 0) Triple(prev.second, next.first, diff) else null
    }

    fun getRelativeDayLabel(date: LocalDate?, today: LocalDate = LocalDate.now(Parser.collegeZone)): String {
        if (date == null) return "Расписание"
        return when {
            date == today -> "Сегодня"
            date == today.plusDays(1) -> "Завтра"
            date == today.minusDays(1) -> "Вчера"
            date.isAfter(today) -> "Предстоящее"
            else -> "Архив"
        }
    }

    fun formatMinutesRemaining(mins: Int): String {
        if (mins <= 1) return "менее 1 мин"
        val h = mins / 60
        val m = mins % 60
        return when {
            h > 0 && m > 0 -> "$h ч $m мин"
            h > 0 -> "$h ч"
            else -> "$m мин"
        }
    }

    fun getVisibleSlots(slots: List<LessonSlot>): List<LessonSlot> {
        val lastNonEmpty = slots.indexOfLast { !it.isEmpty }
        if (lastNonEmpty < 0) return emptyList()
        return slots.subList(0, lastNonEmpty + 1)
    }

    fun getCourseNumber(groupName: String, scheduleDate: LocalDate?): Int? {
        val m = Regex("""-(\d{2})$""").find(groupName) ?: return null
        val admitYear = 2000 + (m.groupValues[1].toIntOrNull() ?: return null)
        val ref = scheduleDate ?: LocalDate.now(Parser.collegeZone)
        val academicStartYear = if (ref.monthValue >= 9) ref.year else ref.year - 1
        val course = academicStartYear - admitYear + 1
        return if (course in 1..5) course else null
    }

    fun formatTimestamp(ms: Long): String {
        if (ms <= 0L) return ""
        return Instant.ofEpochMilli(ms)
            .atZone(Parser.collegeZone)
            .format(DateTimeFormatter.ofPattern("dd.MM, HH:mm"))
    }

    fun formatCurrentClock(ms: Long): String =
        Instant.ofEpochMilli(ms)
            .atZone(Parser.collegeZone)
            .format(DateTimeFormatter.ofPattern("HH:mm"))

    fun isBellPeriodActive(bell: BellPeriod, now: LocalTime = LocalTime.now(Parser.collegeZone)): Boolean {
        val (s, e) = parseSpanMinutes(bell.timeSpan) ?: return false
        val nowMins = now.hour * 60 + now.minute
        return nowMins in s until e
    }

    fun computeLiveStatus(
        schedule: Schedule?,
        groupSlots: List<LessonSlot>?,
        today: LocalDate = LocalDate.now(Parser.collegeZone),
        now: LocalTime = LocalTime.now(Parser.collegeZone),
    ): LiveStatus {
        if (schedule == null) {
            return LiveStatus(LiveKind.UNKNOWN, "Нет данных", "Загрузите расписание", null, null, 0)
        }
        if (groupSlots == null) return LiveStatus(LiveKind.UNKNOWN, "Нет публикации", "Для выбранной группы нет обычного расписания", null, null, 0)
        if (groupSlots.none { !it.isEmpty }) return LiveStatus(LiveKind.UNKNOWN, "Нет опубликованных пар", "В обычном расписании пар не указано", null, null, 0)
        val d = schedule.date
        if (d != null && d.isAfter(today)) {
            val count = groupSlots?.count { !it.isEmpty } ?: 0
            val label = "${getRelativeDayLabel(d, today)} · ${schedule.dateText}"
            val sub = if (count > 0) "Запланировано пар: $count" else "Расписание опубликовано"
            return LiveStatus(LiveKind.FUTURE_DAY, label, sub, null, null, 0)
        }
        if (d != null && d.isBefore(today)) {
            return LiveStatus(
                LiveKind.PAST_DAY,
                "Архив · ${schedule.dateText}",
                "На сайте предыдущий учебный день",
                null,
                null,
                100,
            )
        }

        val nowMins = now.hour * 60 + now.minute
        val activeSlots = groupSlots.orEmpty().filter { !it.isEmpty }

        data class Period(
            val pairNumber: Int,
            val label: String,
            val timeSpan: String,
            val halves: List<String>,
            val title: String?,
            val start: Int,
            val end: Int,
        )

        val periods = if (activeSlots.isNotEmpty()) {
            activeSlots.mapNotNull { slot ->
                val span = parseSpanMinutes(slot.timeSpan) ?: return@mapNotNull null
                Period(slot.pairNumber, slot.label, slot.timeSpan, slot.halves, slot.title, span.first, span.second)
            }
        } else {
            schedule.bells.mapNotNull { bell ->
                val span = parseSpanMinutes(bell.timeSpan) ?: return@mapNotNull null
                Period(bell.pairNumber, bell.label, bell.timeSpan, bell.halves, null, span.first, span.second)
            }
        }.sortedBy { it.start }

        if (periods.isEmpty()) {
            return LiveStatus(LiveKind.FINISHED, "Занятий нет", "Свободный день по расписанию", null, null, 0)
        }

        for (i in periods.indices) {
            val cur = periods[i]
            val curTitle = formatPairTitle(cur.pairNumber, cur.label)
            val curGenitive = formatPairGenitive(cur.pairNumber, cur.label)

            if (nowMins in cur.start until cur.end) {
                val halfSpans = cur.halves.mapNotNull { parseSpanMinutes(it) }
                if (halfSpans.size >= 2) {
                    for (hIdx in halfSpans.indices) {
                        val h = halfSpans[hIdx]
                        if (nowMins in h.first until h.second) {
                            val total = (h.second - h.first).coerceAtLeast(1)
                            val pct = (((nowMins - h.first) * 100f) / total).toInt().coerceIn(0, 100)
                            val rem = h.second - nowMins
                            val titlePart = if (!cur.title.isNullOrEmpty()) "${cur.title} · " else ""
                            val remPrefix = if (hIdx == 0 && halfSpans.getOrNull(1)?.let { it.first > h.second } == true) {
                                "1 пол. · до перемены"
                            } else {
                                "${hIdx + 1} пол. · до конца"
                            }
                            return LiveStatus(
                                kind = LiveKind.ACTIVE,
                                label = "Идёт $curTitle",
                                sublabel = "$titlePart$remPrefix ${formatMinutesRemaining(rem)}",
                                activePairNumber = cur.pairNumber,
                                nextPairNumber = periods.getOrNull(i + 1)?.pairNumber,
                                progressPercent = pct,
                            )
                        }
                        val nextHalf = halfSpans.getOrNull(hIdx + 1)
                        if (nextHalf != null && nowMins in h.second until nextHalf.first) {
                            val totalBreak = (nextHalf.first - h.second).coerceAtLeast(1)
                            val pct = (((nowMins - h.second) * 100f) / totalBreak).toInt().coerceIn(0, 100)
                            val wait = nextHalf.first - nowMins
                            return LiveStatus(
                                kind = LiveKind.BREAK,
                                label = "Сейчас перемена · $totalBreak мин",
                                sublabel = "Внутри $curGenitive · до ${hIdx + 2} пол.: ${formatMinutesRemaining(wait)}",
                                activePairNumber = cur.pairNumber,
                                nextPairNumber = cur.pairNumber,
                                progressPercent = pct,
                                isHalfBreak = true,
                                breakTotalMinutes = totalBreak,
                            )
                        }
                    }
                }

                val total = (cur.end - cur.start).coerceAtLeast(1)
                val pct = (((nowMins - cur.start) * 100f) / total).toInt().coerceIn(0, 100)
                val rem = cur.end - nowMins
                val titlePart = if (!cur.title.isNullOrEmpty()) "${cur.title} · " else ""
                return LiveStatus(
                    kind = LiveKind.ACTIVE,
                    label = "Идёт $curTitle",
                    sublabel = "${titlePart}до конца ${formatMinutesRemaining(rem)}",
                    activePairNumber = cur.pairNumber,
                    nextPairNumber = periods.getOrNull(i + 1)?.pairNumber,
                    progressPercent = pct,
                )
            }
            if (nowMins < cur.start) {
                val prev = periods.getOrNull(i - 1)
                if (prev != null && nowMins >= prev.end) {
                    val totalBreak = (cur.start - prev.end).coerceAtLeast(1)
                    val pct = (((nowMins - prev.end) * 100f) / totalBreak).toInt().coerceIn(0, 100)
                    val wait = cur.start - nowMins
                    val breakLabel = if (totalBreak >= 25) {
                        "Большая перемена · $totalBreak мин"
                    } else {
                        "Сейчас перемена · $totalBreak мин"
                    }
                    return LiveStatus(
                        kind = LiveKind.BREAK,
                        label = breakLabel,
                        sublabel = "До $curGenitive: ${formatMinutesRemaining(wait)}",
                        activePairNumber = null,
                        nextPairNumber = cur.pairNumber,
                        progressPercent = pct,
                        isHalfBreak = false,
                        breakTotalMinutes = totalBreak,
                    )
                }
                val wait = cur.start - nowMins
                val startStr = cur.timeSpan.substringBefore("–")
                return LiveStatus(
                    kind = LiveKind.UPCOMING,
                    label = "Начало в $startStr",
                    sublabel = "До $curGenitive: ${formatMinutesRemaining(wait)}",
                    activePairNumber = null,
                    nextPairNumber = cur.pairNumber,
                    progressPercent = 0,
                )
            }
        }

        val lastEnd = periods.last().timeSpan.substringAfter("–", "")
        return LiveStatus(
            kind = LiveKind.FINISHED,
            label = "Занятия завершены",
            sublabel = "Последнее занятие закончилось в $lastEnd",
            activePairNumber = null,
            nextPairNumber = null,
            progressPercent = 100,
        )
    }

    fun buildDirectoryIndex(schedule: Schedule?): Pair<List<DirectoryEntry>, List<DirectoryEntry>> {
        if (schedule == null) return emptyList<DirectoryEntry>() to emptyList()
        val teacherMap = linkedMapOf<String, MutableList<DirectorySlot>>()
        val teacherDisplay = linkedMapOf<String, String>()
        val teacherBuilding = linkedMapOf<String, String>()

        val roomMap = linkedMapOf<String, MutableList<DirectorySlot>>()
        val roomDisplay = linkedMapOf<String, String>()
        val roomBuilding = linkedMapOf<String, String>()

        for ((group, slots) in schedule.groups) {
            for (slot in slots) {
                if (slot.isEmpty) continue
                val inferredBld = ScheduleHelpers.inferBuilding(slot.room.ifEmpty { slot.rawRoom }, slot.building)
                val dirSlot = DirectorySlot(
                    pairNumber = slot.pairNumber,
                    timeSpan = slot.timeSpan,
                    group = group,
                    title = slot.title,
                    room = slot.room,
                    building = inferredBld,
                    teachers = slot.teachers,
                    label = slot.label,
                )
                for (t in slot.teachers) {
                    val key = t.lowercase()
                    teacherDisplay.putIfAbsent(key, t)
                    if (inferredBld.isNotEmpty()) teacherBuilding.putIfAbsent(key, inferredBld)
                    teacherMap.getOrPut(key) { mutableListOf() }.add(dirSlot)
                }
                if (slot.rawRoom.isNotEmpty() || slot.room.isNotEmpty()) {
                    val building = NativeInsights.confirmedBuilding(slot)
                    val name = if (slot.sourceBuilding != null) listOf(slot.room, building).filter { it.isNotBlank() }.joinToString(" · ") else slot.rawRoom.ifEmpty { slot.room }
                    val key = NativeInsights.roomKey(slot.room.ifEmpty { name }) + "|" + NativeInsights.buildingKey(building)
                    roomDisplay.putIfAbsent(key, name)
                    if (building.isNotEmpty()) roomBuilding.putIfAbsent(key, building)
                    roomMap.getOrPut(key) { mutableListOf() }.add(dirSlot.copy(building = building))
                }
            }
        }

        val ruCompare = Comparator<DirectoryEntry> { a, b -> a.name.compareTo(b.name, ignoreCase = true) }

        val teachers = teacherMap.map { (k, v) ->
            DirectoryEntry(
                id = "t:$k",
                name = teacherDisplay[k].orEmpty(),
                isTeacher = true,
                building = teacherBuilding[k].orEmpty(),
                slots = v.sortedBy { it.pairNumber },
            )
        }.sortedWith(ruCompare)

        val rooms = roomMap.map { (k, v) ->
            DirectoryEntry(
                id = "r:$k",
                name = roomDisplay[k].orEmpty(),
                isTeacher = false,
                building = roomBuilding[k].orEmpty(),
                slots = v.sortedBy { it.pairNumber },
            )
        }.sortedWith(ruCompare)

        return teachers to rooms
    }

    fun buildTeacherSlots(schedule: Schedule?, teacherName: String): List<LessonSlot> {
        if (schedule == null || teacherName.isBlank()) return emptyList()
        val key = teacherName.trim().lowercase()
        val bells = schedule.bells.ifEmpty { Parser.defaultBells }

        data class MatchItem(val group: String, val slot: LessonSlot)
        val byPair = linkedMapOf<Int, MutableList<MatchItem>>()
        for ((group, slots) in schedule.groups) {
            for (slot in slots) {
                if (slot.isEmpty) continue
                if (slot.teachers.any { it.lowercase() == key }) {
                    byPair.getOrPut(slot.pairNumber) { mutableListOf() }.add(MatchItem(group, slot))
                }
            }
        }

        val allPairNumbers = (bells.map { it.pairNumber } + byPair.keys).distinct().sorted()
        return allPairNumbers.map { pairNum ->
            val bell = bells.firstOrNull { it.pairNumber == pairNum }
            val matches = byPair[pairNum].orEmpty()
            if (matches.isEmpty()) {
                LessonSlot(
                    pairNumber = pairNum,
                    timeSpan = bell?.timeSpan.orEmpty(),
                    halves = bell?.halves.orEmpty(),
                    title = "",
                    teachers = emptyList(),
                    details = emptyList(),
                    room = "",
                    building = "",
                    rawRoom = "",
                    isEmpty = true,
                    isCustomTime = false,
                    label = bell?.label.orEmpty(),
                    groups = emptyList(),
                )
            } else {
                val first = matches.first().slot
                val mergedGroups = matches.map { it.group }.distinct()
                val mergedRooms = matches.mapNotNull { it.slot.room.takeIf { r -> r.isNotEmpty() } }.distinct()
                val mergedBuildings = matches.mapNotNull { it.slot.building.takeIf { b -> b.isNotEmpty() } }.distinct()
                val mergedRawRooms = matches.mapNotNull { it.slot.rawRoom.takeIf { r -> r.isNotEmpty() } }.distinct()
                val mergedDetails = matches.flatMap { it.slot.details }.distinct()
                val mergedTitles = matches.map { it.slot.title }.distinct()
                LessonSlot(
                    pairNumber = pairNum,
                    timeSpan = first.timeSpan.ifEmpty { bell?.timeSpan.orEmpty() },
                    halves = first.halves.ifEmpty { bell?.halves.orEmpty() },
                    title = mergedTitles.joinToString(" / "),
                    teachers = listOf(teacherName),
                    details = mergedDetails,
                    room = mergedRooms.joinToString(", "),
                    building = mergedBuildings.joinToString(", "),
                    rawRoom = mergedRawRooms.joinToString(", "),
                    isEmpty = false,
                    isCustomTime = first.isCustomTime,
                    label = first.label.ifEmpty { bell?.label.orEmpty() },
                    groups = mergedGroups,
                )
            }
        }
    }

    fun inferBuilding(room: String, explicitBuilding: String = ""): String {
        val b = explicitBuilding.trim()
        if (b.isNotEmpty()) return b
        val r = room.trim()
        if (r.isEmpty()) return ""
        val n = Regex("""(\d+)""").find(r)?.groupValues?.get(1)?.toIntOrNull()
        if (n != null) {
            if (n in 50..199) return "Корпус 1"
            if (n in 1..49) return "Корпус 2"
        }
        if (r.contains("мастерск", ignoreCase = true) || r.contains("столов", ignoreCase = true)) {
            return "Корпус 2"
        }
        return ""
    }

    data class RoomNavHint(
        val building: String,
        val zoneLabel: String,
    )

    fun getRoomNavHint(slot: LessonSlot): RoomNavHint? {
        val building = inferBuilding(slot.room.ifEmpty { slot.rawRoom }, slot.building)
        val roomLower = slot.room.ifEmpty { slot.rawRoom }.lowercase()
        if (building.isEmpty() && roomLower.isEmpty()) return null
        val zoneLabel = when {
            roomLower.contains("мастерск") -> "учебные мастерские"
            roomLower.contains("столов") -> "столовая · 2 корпус"
            roomLower.contains("спорт") -> "спортивный зал"
            roomLower.contains("акт") -> "актовый зал"
            roomLower.contains("дистант") -> "онлайн-формат"
            building.contains("1") -> "главный корпус (ауд. 50+)"
            building.contains("2") -> "второй корпус (ауд. 1–49)"
            else -> ""
        }
        return RoomNavHint(building = building, zoneLabel = zoneLabel)
    }

    fun computeCampusTransition(prev: LessonSlot?, next: LessonSlot?, breakMinutes: Int? = null): String? {
        if (prev == null || next == null || prev.isEmpty || next.isEmpty) return null
        val b1 = inferBuilding(prev.room.ifEmpty { prev.rawRoom }, prev.building)
        val b2 = inferBuilding(next.room.ifEmpty { next.rawRoom }, next.building)
        if (b1.isEmpty() || b2.isEmpty() || b1 == b2) return null
        return when {
            breakMinutes != null && breakMinutes <= 10 -> "Переход: $b1 → $b2 · короткая перемена $breakMinutes мин"
            breakMinutes != null && breakMinutes >= 25 -> "Переход: $b1 → $b2 · успеете и перейти, и пообедать"
            else -> "Переход: $b1 → $b2"
        }
    }


}

enum class SlotDiffKind {
    ADDED,
    REMOVED,
    CHANGED,
}

data class SlotDiff(
    val pairNumber: Int,
    val pairTitle: String,
    val kind: SlotDiffKind,
    val badges: List<String>,
    val summary: String,
)

data class ScheduleDiffResult(
    val byPair: Map<Int, SlotDiff> = emptyMap(),
    val items: List<SlotDiff> = emptyList(),
) {
    val totalChanges: Int get() = items.size
}

object ScheduleSnapshotStore {
    private const val PREF_DIFFS = "kgk_diffs"

    fun slotsFingerprint(slots: List<LessonSlot>): String {
        return slots.joinToString(";;") { s ->
            val bld = NativeInsights.confirmedBuilding(s)
            listOf(
                s.pairNumber.toString(),
                if (s.isEmpty) "1" else "0",
                s.timeSpan,
                s.title,
                s.rawRoom.ifEmpty { s.room },
                bld,
                s.teachers.sorted().joinToString(","),
                s.groups.sorted().joinToString(","),
            ).joinToString("|")
        }
    }

    fun toJson(slots: List<LessonSlot>): String {
        val arr = org.json.JSONArray()
        for (s in slots) {
            val obj = org.json.JSONObject()
            obj.put("p", s.pairNumber)
            obj.put("l", s.label)
            obj.put("t", s.timeSpan)
            obj.put("ti", s.title)
            obj.put("r", s.room)
            obj.put("rr", s.rawRoom)
            obj.put("b", s.building)
            obj.put("sb", s.sourceBuilding ?: org.json.JSONObject.NULL)
            obj.put("partial", s.sourceIncomplete)
            obj.put("e", s.isEmpty)
            obj.put("tc", org.json.JSONArray(s.teachers))
            obj.put("gr", org.json.JSONArray(s.groups))
            arr.put(obj)
        }
        return arr.toString()
    }

    fun fromJson(raw: String?): List<LessonSlot>? {
        if (raw.isNullOrBlank()) return null
        return try {
            val arr = org.json.JSONArray(raw)
            val list = mutableListOf<LessonSlot>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val teachersArr = obj.optJSONArray("tc") ?: org.json.JSONArray()
                val groupsArr = obj.optJSONArray("gr") ?: org.json.JSONArray()
                val teachers = (0 until teachersArr.length()).map { teachersArr.optString(it) }.filter { it.isNotEmpty() }
                val groups = (0 until groupsArr.length()).map { groupsArr.optString(it) }.filter { it.isNotEmpty() }
                list.add(
                    LessonSlot(
                        pairNumber = obj.optInt("p", 0),
                        timeSpan = obj.optString("t", ""),
                        halves = emptyList(),
                        title = obj.optString("ti", ""),
                        teachers = teachers,
                        details = emptyList(),
                        room = obj.optString("r", ""),
                        building = obj.optString("b", ""),
                        rawRoom = obj.optString("rr", ""),
                        isEmpty = obj.optBoolean("e", true),
                        isCustomTime = false,
                        label = obj.optString("l", ""),
                        groups = groups,
                        sourceBuilding = if (obj.isNull("sb")) null else obj.optString("sb"),
                        sourceIncomplete = obj.optBoolean("partial", false),
                    ),
                )
            }
            list
        } catch (_: Exception) {
            null
        }
    }

    fun computeDiff(
        prevSlots: List<LessonSlot>?,
        currSlots: List<LessonSlot>?,
        isTeacherMode: Boolean,
    ): ScheduleDiffResult {
        if (prevSlots == null || currSlots == null) return ScheduleDiffResult()
        val prevMap = prevSlots.associateBy { it.pairNumber }
        val currMap = currSlots.associateBy { it.pairNumber }
        val allPairs = (prevMap.keys intersect currMap.keys).sorted()
        val byPair = linkedMapOf<Int, SlotDiff>()
        val items = mutableListOf<SlotDiff>()

        for (pairNum in allPairs) {
            val prev = prevMap[pairNum]
            val curr = currMap[pairNum]
            if (prev?.sourceIncomplete == true || curr?.sourceIncomplete == true) continue
            val pairTitle = ScheduleHelpers.formatPairTitle(pairNum, curr?.label?.ifEmpty { prev?.label.orEmpty() } ?: prev?.label.orEmpty())
            val prevActive = prev != null && !prev.isEmpty
            val currActive = curr != null && !curr.isEmpty

            if (!prevActive && currActive && curr != null) {
                val roomPart = if (curr.rawRoom.isNotEmpty()) " (${curr.rawRoom})" else ""
                val diff = SlotDiff(
                    pairNumber = pairNum,
                    pairTitle = pairTitle,
                    kind = SlotDiffKind.ADDED,
                    badges = listOf("Добавлена пара"),
                    summary = "Назначено: ${curr.title}$roomPart",
                )
                byPair[pairNum] = diff
                items.add(diff)
                continue
            }

            if (prevActive && !currActive && prev != null) {
                val roomPart = if (prev.rawRoom.isNotEmpty()) " (${prev.rawRoom})" else ""
                val diff = SlotDiff(
                    pairNumber = pairNum,
                    pairTitle = pairTitle,
                    kind = SlotDiffKind.REMOVED,
                    badges = listOf("Пара снята"),
                    summary = "Было: ${prev.title}$roomPart",
                )
                byPair[pairNum] = diff
                items.add(diff)
                continue
            }

            if (prevActive && currActive && prev != null && curr != null) {
                val badges = mutableListOf<String>()
                val parts = mutableListOf<String>()
                if (prev.title != curr.title) {
                    badges.add("Замена предмета")
                    parts.add("Предмет: ${prev.title} → ${curr.title}")
                }
                val prevRoom = prev.rawRoom.ifEmpty { prev.room }
                val currRoom = curr.rawRoom.ifEmpty { curr.room }
                if (prevRoom != currRoom) {
                    badges.add("Смена кабинета")
                    parts.add("Кабинет: ${prevRoom.ifEmpty { "—" }} → ${currRoom.ifEmpty { "—" }}")
                }
                if (NativeInsights.buildingKey(NativeInsights.confirmedBuilding(prev)) != NativeInsights.buildingKey(NativeInsights.confirmedBuilding(curr)) &&
                    "Смена кабинета" !in badges) {
                    badges.add("Смена корпуса")
                    parts.add("Корпус: ${NativeInsights.confirmedBuilding(prev).ifEmpty { "—" }} → ${NativeInsights.confirmedBuilding(curr).ifEmpty { "—" }}")
                }
                if (prev.timeSpan != curr.timeSpan) {
                    badges.add("Новое время")
                    parts.add("Время: ${prev.timeSpan.ifEmpty { "—" }} → ${curr.timeSpan.ifEmpty { "—" }}")
                }
                if (isTeacherMode) {
                    val g1 = prev.groups.sorted().joinToString(", ")
                    val g2 = curr.groups.sorted().joinToString(", ")
                    if (g1 != g2) {
                        badges.add("Другие группы")
                        parts.add("Группы: ${g1.ifEmpty { "—" }} → ${g2.ifEmpty { "—" }}")
                    }
                } else {
                    val t1 = prev.teachers.sorted().joinToString(", ")
                    val t2 = curr.teachers.sorted().joinToString(", ")
                    if (t1 != t2) {
                        badges.add("Замена преподавателя")
                        parts.add("Преподаватель: ${t1.ifEmpty { "—" }} → ${t2.ifEmpty { "—" }}")
                    }
                }
                if (badges.isNotEmpty()) {
                    val diff = SlotDiff(
                        pairNumber = pairNum,
                        pairTitle = pairTitle,
                        kind = SlotDiffKind.CHANGED,
                        badges = badges,
                        summary = parts.joinToString(" · "),
                    )
                    byPair[pairNum] = diff
                    items.add(diff)
                }
            }
        }
        // Only a unique before/after identity at an explicitly vacated destination is a move.
        fun identity(s: LessonSlot) = listOf(s.title, s.teachers.sorted(), s.groups.sorted())
        val source = prevSlots.filter { !it.isEmpty }.groupBy(::identity)
        val target = currSlots.filter { !it.isEmpty }.groupBy(::identity)
        val moves = mutableMapOf<Int, SlotDiff>()
        val replaced = mutableSetOf<Int>()
        for (diff in items.filter { it.kind == SlotDiffKind.REMOVED }) {
            val a = prevMap[diff.pairNumber] ?: continue
            val key = identity(a)
            if (source[key]?.size != 1 || target[key]?.size != 1) continue
            val dst = target.getValue(key).single()
            if (byPair[dst.pairNumber]?.kind != SlotDiffKind.ADDED) continue
            replaced.add(a.pairNumber)
            moves[dst.pairNumber] = SlotDiff(dst.pairNumber, ScheduleHelpers.formatPairTitle(dst.pairNumber, dst.label),
                SlotDiffKind.CHANGED, listOf("Перенос пары"), a.title + ": " + a.timeSpan + " → " + dst.timeSpan)
        }
        val confirmed = items.filterNot { it.pairNumber in replaced }.map { moves[it.pairNumber] ?: it }
        return ScheduleDiffResult(byPair = confirmed.associateBy { it.pairNumber }, items = confirmed)
    }

    fun recordAndCompute(
        ctx: android.content.Context,
        dateKey: String,
        role: UserRole,
        entity: String,
        slots: List<LessonSlot>,
    ): Pair<ScheduleDiffResult, Boolean> {
        if (entity.isBlank()) return ScheduleDiffResult() to false
        val prefs = ctx.getSharedPreferences(PREF_DIFFS, android.content.Context.MODE_PRIVATE)
        val snapKey = "${dateKey}_${role.name}_$entity"
        // Keep old snapshots, but don't treat pre-v2 incomplete/cached rows as verified baselines.
        val currJsonKey = "curr_verified3_$snapKey"
        val prevJsonKey = "prev_verified3_$snapKey"
        val dismissedKey = "dis_verified3_$snapKey"

        val oldCurr = fromJson(prefs.getString(currJsonKey, null))
        val newJson = toJson(slots)
        val isTeacher = role == UserRole.TEACHER

        return if (oldCurr == null) {
            prefs.edit()
                .putString(currJsonKey, newJson)
                .remove(prevJsonKey)
                .putBoolean(dismissedKey, false)
                .apply()
            ScheduleDiffResult() to false
        } else if (slotsFingerprint(oldCurr) != slotsFingerprint(slots)) {
            val oldCurrJson = prefs.getString(currJsonKey, null)
            prefs.edit()
                .putString(prevJsonKey, oldCurrJson)
                .putString(currJsonKey, newJson)
                .putBoolean(dismissedKey, false)
                .apply()
            computeDiff(oldCurr, slots, isTeacher) to false
        } else {
            val prevSaved = fromJson(prefs.getString(prevJsonKey, null))
            val dismissed = prefs.getBoolean(dismissedKey, false)
            if (prevSaved == null || dismissed) {
                ScheduleDiffResult() to dismissed
            } else {
                computeDiff(prevSaved, slots, isTeacher) to false
            }
        }
    }

    fun dismissDiff(ctx: android.content.Context, dateKey: String, role: UserRole, entity: String) {
        if (entity.isBlank()) return
        val prefs = ctx.getSharedPreferences(PREF_DIFFS, android.content.Context.MODE_PRIVATE)
        prefs.edit().putBoolean("dis_verified3_${dateKey}_${role.name}_$entity", true).apply()
    }
}

val APPROVED_TEACHER_ACCOUNTS = listOf(
    "Барсукова М.П.",
    "Ефимов В.Н.",
    "Иванова К.А.",
    "Идрисова Л.Л.",
    "Исхакова Г.Г.",
    "Каннуников С.В.",
    "Корчагина Е.И.",
    "Макеева Е.А.",
    "Максимова Т.",
    "Максимова Т.Н.",
    "Сагдатова О.А.",
    "Сидоренко Е.В.",
    "Симонова М.И.",
    "Скучилова Т.В.",
    "Титова В.А.",
    "Хакимова О.Ф.",
    "Юсупова А.Н.",
    "Яковлева И.В.",
    "Якшибаева А.И.",
    "Якшибаева И.И.",
    "Яппаров Ф.К.",
)

private fun readBoundedJsonBody(input: java.io.InputStream?): String {
    if (input == null) return ""
    return input.use {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = it.read(buffer)
            if (n < 0) break
            if (out.size() + n > 2 * 1024 * 1024) throw IOException("Слишком большой ответ сервера")
            out.write(buffer,0,n)
        }
        out.toString("UTF-8")
    }
}

object TeacherAuthClient {
    private const val BASE_URL = "https://kumkgk-web.vercel.app"
    private const val PREF_AUTH = "kgk_auth"
    private const val KEY_COOKIE = "teacher_cookie"
    private const val KEY_TEACHER = "teacher_name"

    fun savedTeacher(ctx: android.content.Context): String? {
        val p = ctx.getSharedPreferences(PREF_AUTH, android.content.Context.MODE_PRIVATE)
        val cookie = p.getString(KEY_COOKIE, null)
        val name = p.getString(KEY_TEACHER, null)
        return if (!cookie.isNullOrBlank() && !name.isNullOrBlank()) name else null
    }

    private fun readCookie(ctx: android.content.Context): String? =
        ctx.getSharedPreferences(PREF_AUTH, android.content.Context.MODE_PRIVATE)
            .getString(KEY_COOKIE, null)

    private fun saveSession(ctx: android.content.Context, cookie: String, teacher: String) {
        ctx.getSharedPreferences(PREF_AUTH, android.content.Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_COOKIE, cookie)
            .putString(KEY_TEACHER, teacher)
            .apply()
    }

    private fun clearSession(ctx: android.content.Context) {
        ctx.getSharedPreferences(PREF_AUTH, android.content.Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_COOKIE)
            .remove(KEY_TEACHER)
            .apply()
    }

    private fun extractSessionCookie(conn: HttpURLConnection): String? {
        val setCookies = conn.headerFields.entries
            .firstOrNull { it.key != null && it.key.equals("set-cookie", ignoreCase = true) }
            ?.value
            ?: return null
        for (raw in setCookies) {
            val part = raw.substringBefore(";").trim()
            if (part.startsWith("kgk_teacher_session=")) {
                val v = part.substringAfter("=")
                if (v.isNotEmpty()) return part
            }
        }
        return null
    }

    private fun readJsonResponse(conn: HttpURLConnection): Pair<Int, org.json.JSONObject> {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = readBoundedJsonBody(stream)
        val obj = try {
            if (text.isNotBlank()) org.json.JSONObject(text) else org.json.JSONObject()
        } catch (_: Exception) {
            org.json.JSONObject()
        }
        return code to obj
    }

    fun checkSession(ctx: android.content.Context): String? {
        val cookie = readCookie(ctx) ?: return null
        val conn = (URL("$BASE_URL/api/teacher-auth").openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cookie", cookie)
        }
        return try {
            val (code, json) = readJsonResponse(conn)
            if (code == 200 && json.optBoolean("authenticated", false)) {
                val teacher = json.optString("teacher", "")
                if (teacher.isNotEmpty()) {
                    saveSession(ctx, cookie, teacher)
                    teacher
                } else {
                    clearSession(ctx)
                    null
                }
            } else {
                if (code == 200 || code == 401 || code == 403) clearSession(ctx)
                null
            }
        } catch (_: Exception) {
            savedTeacher(ctx)
        } finally {
            conn.disconnect()
        }
    }

    fun login(ctx: android.content.Context, teacher: String, personalCode: String): Result<String> {
        val conn = (URL("$BASE_URL/api/teacher-auth").openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 12000
            readTimeout = 15000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val payload = org.json.JSONObject()
                .put("action", "login")
                .put("teacher", teacher)
                .put("code", personalCode.trim())
                .toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val (code, json) = readJsonResponse(conn)
            val cookie = extractSessionCookie(conn)
            if (code in 200..299 && json.optBoolean("authenticated", false) && cookie != null) {
                val authTeacher = json.optString("teacher", teacher)
                saveSession(ctx, cookie, authTeacher)
                Result.success(authTeacher)
            } else {
                val err = json.optString("error", "").ifBlank {
                    "Не удалось войти (код $code). Проверьте персональный код."
                }
                Result.failure(IOException(err))
            }
        } catch (e: Exception) {
            Result.failure(IOException("Нет связи с сервером входа: ${e.message ?: "проверьте интернет"}"))
        } finally {
            conn.disconnect()
        }
    }

    fun logout(ctx: android.content.Context) {
        val cookie = readCookie(ctx)
        clearSession(ctx)
        if (cookie.isNullOrBlank()) return
        val conn = (URL("$BASE_URL/api/teacher-auth").openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Cookie", cookie)
        }
        try {
            val payload = org.json.JSONObject().put("action", "logout").toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            conn.responseCode
        } catch (_: Exception) {
        } finally {
            conn.disconnect()
        }
    }

    fun sendAnnouncement(
        ctx: android.content.Context,
        group: String,
        pairNumber: Int,
        message: String,
    ): Result<String> {
        val cookie = readCookie(ctx)
            ?: return Result.failure(IOException("Сессия преподавателя истекла. Войдите заново."))
        val conn = (URL("$BASE_URL/api/teacher-announcement").openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 12000
            readTimeout = 18000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cookie", cookie)
        }
        return try {
            val payload = org.json.JSONObject()
                .put("group", group)
                .put("pairNumber", pairNumber)
                .put("message", message.trim())
                .toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val (code, json) = readJsonResponse(conn)
            if (code in 200..299 && json.optBoolean("success", false)) {
                val msg = json.optString("message", "").ifBlank {
                    "Отправлено: ${json.optInt("sent", 0)}"
                }
                Result.success(msg)
            } else {
                if (code == 401) clearSession(ctx)
                val err = json.optString("error", "").ifBlank {
                    "Не удалось отправить уведомление (HTTP $code)."
                }
                Result.failure(IOException(err))
            }
        } catch (e: Exception) {
            Result.failure(IOException("Ошибка отправки: ${e.message ?: "проверьте интернет"}"))
        } finally {
            conn.disconnect()
        }
    }
}

object AiClient {
    private const val BASE_URL = "https://kumkgk-web.vercel.app"

    fun ask(
        mode: String,
        message: String,
        scheduleContext: String? = null,
        history: List<Pair<String, String>> = emptyList(),
        imageBase64: String? = null,
        imageMimeType: String? = null,
    ): Result<String> {
        val url = URL("$BASE_URL/api/ai")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15000
            readTimeout = 45000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-KGK-Client", "android")
        }
        return try {
            val payload = org.json.JSONObject()
                .put("mode", mode)
                .put("message", message)
            if (!scheduleContext.isNullOrBlank()) {
                payload.put("scheduleContext", scheduleContext.take(5800))
            }
            if (history.isNotEmpty()) {
                val arr = org.json.JSONArray()
                for ((role, text) in history.takeLast(6)) {
                    arr.put(
                        org.json.JSONObject()
                            .put("role", role)
                            .put("text", text.take(4000)),
                    )
                }
                payload.put("history", arr)
            }
            if (!imageBase64.isNullOrBlank() && !imageMimeType.isNullOrBlank()) {
                payload.put(
                    "image",
                    org.json.JSONObject()
                        .put("mimeType", imageMimeType)
                        .put("data", imageBase64),
                )
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = readBoundedJsonBody(stream)
            val json = runCatching { org.json.JSONObject(body) }.getOrNull()
            if (code in 200..299) {
                val reply = json?.optString("reply", "").orEmpty().trim()
                if (reply.isNotEmpty()) Result.success(reply)
                else Result.failure(IOException("Пустой ответ от ИИ."))
            } else {
                val err = json?.optString("error", "").orEmpty()
                    .ifBlank { "Ошибка ИИ-сервера (HTTP $code)." }
                Result.failure(IOException(err))
            }
        } catch (e: Exception) {
            Result.failure(IOException("Нет связи с ИИ-сервером: ${e.message ?: "проверьте интернет"}"))
        } finally {
            conn.disconnect()
        }
    }
}


