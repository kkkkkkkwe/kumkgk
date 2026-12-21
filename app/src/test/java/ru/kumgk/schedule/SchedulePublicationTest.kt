package ru.kumgk.schedule

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class SchedulePublicationTest {
    private val header = "<tr><td>Группа</td><td>1 пара</td></tr><tr><td>Время</td><td>8.30-10.05</td></tr>"
    private fun group(name: String, title: String) = "<tr><td>$name</td><td>$title</td></tr>"
    private fun mark(day: Int) = "<tr><td colspan='2'>$day декабря 2026 г.</td></tr>"
    private val week = "<table>$header" + (21..25).joinToString("") { mark(it) + group("1ГС-26","Предмет $it") } + "</table>"
    private fun d(n:Int) = LocalDate.of(2026,12,n)

    @Test fun fiveDaysCannotOverwriteOneAnother() {
        val days = Parser.parseDays(week)
        assertEquals((21..25).map(::d), days.map { it.date })
        days.forEach { sch ->
            assertEquals(setOf("1ГС-26"), sch.groups.keys)
            assertEquals("Предмет ${sch.date!!.dayOfMonth}", sch.groups.getValue("1ГС-26").single().title)
            assertEquals("08:30–10:05", sch.bells.single().timeSpan)
        }
    }

    @Test fun bridgesSingleDateAndSeparateDatedTables() {
        val html = "<h3>Расписание на 21 декабря 2026</h3><table>$header${group("1А-26","Математика")}</table>" +
          "<h3>Расписание на 22 декабря 2026</h3><table>$header${group("1Б-26","История")}</table>"
        val days = Parser.parseDays(html)
        assertEquals(listOf(d(21),d(22)), days.map { it.date })
        assertEquals(setOf("1Б-26"), days.last().groups.keys)
    }

    @Test fun missingGroupIsUnknownEvenAtAnActiveBell() {
        val today = Parser.parseDays(week).first()
        assertNull(today.groups["1ТОР-23"])
        assertEquals(LiveKind.UNKNOWN, ScheduleHelpers.computeLiveStatus(today,null,d(21),LocalTime.of(9,0)).kind)
    }

    @Test fun emptyDayDoesNotBecomeAnActiveLesson() {
        val day = Parser.parseDays("<p>на 21 декабря 2026</p><table>$header${group("1ГС-26","---")}</table>").single()
        assertEquals(LiveKind.UNKNOWN, ScheduleHelpers.computeLiveStatus(day,day.groups["1ГС-26"],d(21),LocalTime.of(9,0)).kind)
    }

    @Test fun todayThenNextThenLatestArchive() {
        val days = Parser.parseDays(week)
        assertEquals(d(24),Parser.selectDay(days,d(24))?.date)
        assertEquals(d(21),Parser.selectDay(days,d(20))?.date)
        assertEquals(d(25),Parser.selectDay(days,d(26))?.date)
        assertNull(Parser.selectDay(emptyList(),d(20)))
    }

    @Test fun missingDateOrNonSchedulePageIsNotPublished() {
        assertTrue(Parser.parseDays("<table>$header${group("1ГС-26","История")}</table>").isEmpty())
        assertTrue(Parser.parseDays("<h1>Профилактика</h1>").isEmpty())
    }

    @Test fun rereadingCachedHtmlIsStableAcrossDaySelection() {
        val diskCopy = week.toByteArray().toString(Charsets.UTF_8)
        val days = Parser.parseDays(diskCopy)
        assertEquals(Parser.parseDays(week), days)
        assertEquals("Предмет 24",Parser.selectDay(days,d(24))!!.groups.getValue("1ГС-26").first().title)
    }
}
