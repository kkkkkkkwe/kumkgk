package ru.kumgk.schedule

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class NativeInsightsTest {
    private val now = Instant.parse("2026-12-26T05:30:00Z").toEpochMilli()
    private val date = LocalDate.parse("2026-12-26")
    private val group = "1ТОР-23"
    private val bell = listOf(BellPeriod(1,"09:00–10:00",emptyList()),BellPeriod(2,"11:00–12:00",emptyList()),BellPeriod(3,"13:00–14:00",emptyList()))
    private fun slot(n:Int,title:String,building:String="Корпус 1",span:String=bell[n-1].timeSpan) =
        LessonSlot(n,span,emptyList(),title,if(title.isBlank())emptyList() else listOf("Семёнов И.И."),emptyList(),
            if(title.isBlank()) "" else "Ауд. 70",building,if(title.isBlank()) "" else "Ауд. 70",title.isBlank(),false)
    private fun base() = Schedule(date,"26 декабря","суббота",bell,mapOf(group to listOf(slot(1,"Физика"),slot(2,"Математика"),slot(3,"")),
        "2ГС-25" to listOf(slot(1,""),slot(2,""),slot(3,"Практика","Корпус 2"))))
    private fun session(events:List<SessionEvent> = emptyList(), stamp:Long=now) = SessionPublication(events,setOf(group),stamp)
    @Test fun normalizedGroupsAndRoomsRemainSeparateByCampus() {
        val s=base()
        val dir=NativeInsights.directory(s, session(listOf(SessionEvent(date,group,"Экзамен","70","корп. 2",800,null))))
        assertEquals(2,dir.second.size)
        assertEquals(2,NativeInsights.searchDirectory("70",listOf(group),dir.first,dir.second).size)
        assertEquals(group,NativeInsights.searchDirectory("1TOP–23",listOf(group),dir.first,dir.second).single().name)
        assertEquals("teacher",NativeInsights.searchDirectory("преподаватель семенов",listOf(group),dir.first,dir.second).single().kind)
    }
    @Test fun onlyAuthoritativeSnapshotCanBeUsed() {
        val s=base()
        assertTrue(NativeInsights.canTrack(s,group,UserRole.STUDENT,now,now,false))
        assertFalse(NativeInsights.canTrack(s,group,UserRole.STUDENT,now,now-300001,false))
        assertFalse(NativeInsights.canTrack(s,group,UserRole.STUDENT,now,now,true))
        assertFalse(NativeInsights.canTrack(s,"unknown",UserRole.STUDENT,now,now,false))
        assertFalse(NativeInsights.canTrack(s.copy(groups=mapOf(group to s.groups.getValue(group).drop(1))),group,UserRole.STUDENT,now,now,false))
    }
    @Test fun absentCellsCannotBecomeCancellationsAndUniqueMoveIsOneChange() {
        val prev=listOf(slot(1,"Физика"),slot(2,""),slot(3,"Математика"))
        assertEquals(0,ScheduleSnapshotStore.computeDiff(prev,prev.dropLast(1),false).totalChanges)
        assertEquals(SlotDiffKind.REMOVED,ScheduleSnapshotStore.computeDiff(prev,prev.map { if(it.pairNumber==1)slot(1,"") else it },false).items.single().kind)
        val moved=listOf(slot(1,""),slot(2,"Физика"),slot(3,"Математика"))
        assertEquals(listOf("Перенос пары"),ScheduleSnapshotStore.computeDiff(prev,moved,false).items.single().badges)
        val different=prev.toMutableList();different[0]=different[0].copy(building="Корпус 2")
        assertEquals(listOf("Смена корпуса"),ScheduleSnapshotStore.computeDiff(prev,different,false).items.single().badges)
    }
    @Test fun parserDistinguishesMissingCellAndPublishedEmptyAndBuilding() {
        fun parse(last:String)=Parser.parseDays("<p>на 26 декабря 2026</p><table><tr><th>Группа</th><th>1 пара</th><th>2 пара</th></tr><tr><td>Время</td><td>09:00–10:00</td><td>11:00–12:00</td></tr><tr><td>$group</td><td>Математика<br>ауд. 70</td>$last</tr></table>").single()
        val partial=parse("")
        assertTrue(partial.groups.getValue(group)[1].sourceIncomplete)
        assertFalse(NativeInsights.canTrack(partial,group,UserRole.STUDENT,now,now,false))
        val explicit=parse("<td>–</td>")
        assertFalse(explicit.groups.getValue(group)[1].sourceIncomplete)
        assertTrue(NativeInsights.canTrack(explicit,group,UserRole.STUDENT,now,now,false))
        assertEquals("",NativeInsights.confirmedBuilding(explicit.groups.getValue(group)[0]))
    }
    @Test fun knownCampusAndMinutesAndOverlaps() {
        val s=base()
        assertEquals(30,NativeInsights.roomAvailability(s,"каб. 70","1",now,now,false,session()).minutes)
        assertEquals(150,NativeInsights.roomAvailability(s,"70","Корпус 2",now,now,false,session()).minutes)
        assertEquals(listOf("Корпус 2"),NativeInsights.verifiedFreeRooms(s,2,now,now,false,session()).map{it.second})
        val late=Instant.parse("2026-12-26T14:00:00Z").toEpochMilli()
        assertEquals("no-more",NativeInsights.roomAvailability(s,"70","1",late,late,false,session(stamp=late)).kind)
        val tomorrow=Instant.parse("2026-12-26T19:00:00Z").toEpochMilli()
        assertEquals("unknown",NativeInsights.roomAvailability(s,"70","1",tomorrow,tomorrow,false,session(stamp=tomorrow)).kind)
        val changed=s.copy(groups=s.groups + (group to listOf(slot(1,"Физика",span="10:30–11:15"),slot(2,""),slot(3,""))))
        assertFalse(NativeInsights.verifiedFreeRooms(changed,2,now,now,false,session()).any { it.second=="Корпус 1" })
    }
    @Test fun unknownOrStaleSessionCannotClaimFreeRoom() {
        val s=base()
        val event=SessionEvent(date,group,"Экзамен","70","Корпус 2",10*60,null)
        assertEquals("unknown",NativeInsights.roomAvailability(s,"70","2",now,now,false,session(listOf(event))).kind)
        assertEquals("unknown",NativeInsights.roomAvailability(s,"70","2",now,now,false,null).kind)
        assertFalse(NativeInsights.canShowFreeRooms(s,now,now,false,session(stamp=now-1800001)))
        assertFalse(NativeInsights.canShowFreeRooms(s,now,now,false,session(listOf(event.copy(room="")))))
    }
    @Test fun sessionParserExplicitStartAndMissingEndAndRowValidation() {
        val html="<table><tr><th>Группа</th><th>26.12.26</th></tr><tr><td>$group</td><td>Экзамен ауд. 44 корп. 2 в 9:00</td></tr></table>"
        val e=NativeInsights.parseSession(html,now).events.single()
        assertEquals(date,e.date);assertEquals(540,e.start);assertNull(e.end);assertEquals("Ауд. 44",e.room);assertEquals("Корпус 2",e.building)
        assertTrue(runCatching{NativeInsights.parseSession(html.replace("<td>Экзамен ауд. 44 корп. 2 в 9:00</td>",""),now)}.isFailure)
    }

    @Test fun ambiguousOrShiftedCellsNeverCertifyVacancy() {
        val head="<p>26 декабря 2026 г.</p><table><tr><td>Группа</td><td>1 пара</td><td>2 пара</td></tr><tr><td>Время</td><td>9:00–10:00</td><td>11:00–12:00</td></tr>"
        val lesson="<tr><td>$group</td><td>Физика ауд. 70 корп. 1</td><td>—</td></tr>"
        val extras=listOf("<td>—</td><td>История ауд. 41 корп. 1<br>История ауд. 70 корп. 1</td>",
            "<td>—</td><td>История ауд. 41 корп. 1</td><td>Практика ауд. 70 корп. 1</td>",
            "<td colspan='2'>История ауд. 41 корп. 1</td><td>История ауд. 70 корп. 1</td>")
        extras.forEach { raw ->
            val s=Parser.parseDays(head+lesson+"<tr><td>2ГС-25</td>"+raw+"</tr></table>").single()
            assertFalse(NativeInsights.canShowFreeRooms(s,now,now,false,session()))
        }
        val mixed=NativeInsights.parseSession("<table><tr><td>Группа</td><td>26.12.26</td></tr><tr><td>$group</td><td>Экзамен ауд.42 корп.1 и ауд.70 корп.1 в 11:00</td></tr></table>",now)
        assertEquals("",mixed.events.single().room)
        val guessed=slot(1,"Физика").copy(sourceBuilding="")
        assertEquals("",NativeInsights.confirmedBuilding(ScheduleSnapshotStore.fromJson(ScheduleSnapshotStore.toJson(listOf(guessed)))!!.single()))
    }

    @Test fun sessionOnlyGroupChoosesActualExamDateAndCachedSessionNeverCertifiesRooms() {
        val exam = SessionEvent(date.plusDays(2),"9ГС-26","Экзамен","44","2",540,null)
        val sessions = SessionPublication(listOf(exam),setOf(exam.group),now)
        assertEquals(exam.date,NativeInsights.chooseGroupDate(exam.group,date,date,listOf(base()),sessions))
        assertEquals("unknown",NativeInsights.roomAvailability(base(),"70","1",now,now,false,sessions.copy(current=false)).kind)
    }

    @Test fun calendarSessionDatesAreScopedButOrdinaryPublicationDatesRemainGlobal() {
        val jan30=LocalDate.parse("2027-01-30")
        val unrelated=listOf(jan30,jan30.plusWeeks(1),jan30.plusWeeks(2),jan30.plusWeeks(3))
        val ordinary=base().copy(date=date.minusDays(1),groups=mapOf("2ГС-25" to base().groups.getValue("2ГС-25")))
        val exam=SessionEvent(date,group,"ПМ.01","Ауд. 44","Корпус 2",540,null)
        val session=SessionPublication(listOf(exam)+unrelated.map { exam.copy(date=it,group="2ГС-25") },setOf(group,"2ГС-25"),now)
        val scope=NativeInsights.calendarSelection(UserRole.STUDENT,group,null,false,date,listOf(ordinary),session)
        assertEquals(listOf(date.minusDays(1),date),scope.availableDates)
        assertEquals(date,scope.chosenDate)
        assertEquals(listOf(date.minusDays(1),date)+unrelated,
            NativeInsights.calendarSelection(UserRole.STUDENT,"2ГС-25",jan30,false,date,listOf(ordinary),session).availableDates)
        assertEquals(listOf(date.minusDays(1),date),
            NativeInsights.calendarSelection(UserRole.TEACHER,group,null,false,date,listOf(ordinary),session).availableDates)
        // No change in global search data or choice of an ordinary day belonging to another group.
        assertEquals(date.minusDays(1),
            NativeInsights.calendarSelection(UserRole.STUDENT,group,date.minusDays(1),false,date,listOf(ordinary),session).chosenDate)
        val directory=NativeInsights.calendarSelection(UserRole.STUDENT,group,jan30,false,date,listOf(ordinary),session,globalSessionDates=true)
        assertEquals(listOf(date.minusDays(1),date)+unrelated,directory.availableDates)
        assertEquals(jan30,directory.chosenDate)
        assertEquals(date,NativeInsights.calendarSelection(UserRole.STUDENT,group,directory.chosenDate,false,date,listOf(ordinary),session).chosenDate)
        assertEquals(unrelated,session.events.filter { it.group=="2ГС-25" }.map { it.date })
    }

    @Test fun oldAutoSelectionClearsButExplicitUnpublishedWeekDateRemainsUsable() {
        val future=date.plusWeeks(5)
        val event=SessionEvent(future,"2ГС-25","Экзамен","44","2",540,null)
        val session=SessionPublication(listOf(event),setOf("2ГС-25"),now)
        val stale=NativeInsights.calendarSelection(UserRole.STUDENT,group,future,false,date,emptyList(),session)
        assertEquals(date,stale.chosenDate)
        assertEquals(listOf(date),stale.availableDates)
        val explicit=NativeInsights.calendarSelection(UserRole.STUDENT,group,future,true,date,emptyList(),session)
        assertEquals(future,explicit.chosenDate)
        assertEquals(listOf(date,future),explicit.availableDates)
        val switched=NativeInsights.calendarSelection(UserRole.STUDENT,"2ГС-25",future,false,date,emptyList(),session)
        assertEquals(future,switched.chosenDate)
        // Cached session entries remain navigable, but may only supply their own group's dates.
        assertEquals(listOf(date,future),NativeInsights.calendarSelection(UserRole.STUDENT,"2ГС-25",null,false,date,emptyList(),session.copy(current=false)).availableDates)
        assertEquals(listOf(date),NativeInsights.calendarSelection(UserRole.STUDENT,null,null,false,date,emptyList(),session).availableDates)
    }
}
