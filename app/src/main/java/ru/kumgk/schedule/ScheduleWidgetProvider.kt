package ru.kumgk.schedule

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.LocalTime

class ScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
        val prefs = context.getSharedPreferences("kgk", Context.MODE_PRIVATE)
        val lastAt = prefs.getLong("at", 0L)
        val stale = System.currentTimeMillis() - lastAt > 15 * 60 * 1000L
        if (stale) {
            refreshInBackground(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_REFRESH) {
            refreshInBackground(context)
        }
    }

    private fun refreshInBackground(context: Context) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastFetchAt.get() < 15_000 && lastFetchAt.get() != 0L) return
        if (!refreshing.compareAndSet(false, true)) return
        lastFetchAt.set(now)
        val pendingResult = goAsync()
        Thread {
            try {
                val html = Net.fetch()
                val parsed = Parser.parse(html)
                if (parsed.groups.isNotEmpty()) {
                    context.getSharedPreferences("kgk", Context.MODE_PRIVATE)
                        .edit()
                        .putString("html", html)
                        .putLong("at", System.currentTimeMillis())
                        .apply()
                    ScheduleNotifier.checkAndNotify(context.applicationContext, parsed, postNotification = true)
                }
            } catch (_: Exception) {
            } finally {
                updateAllWidgets(context.applicationContext)
                refreshing.set(false)
                pendingResult.finish()
            }
        }.start()
    }

    companion object {
        private val refreshing = java.util.concurrent.atomic.AtomicBoolean(false)
        private val lastFetchAt = java.util.concurrent.atomic.AtomicLong(0)
        const val ACTION_WIDGET_REFRESH = "ru.kumgk.schedule.next.ACTION_WIDGET_REFRESH"

        fun updateAllWidgets(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, ScheduleWidgetProvider::class.java))
            if (ids.isEmpty()) return
            for (id in ids) {
                updateSingleWidget(ctx, mgr, id)
            }
        }

        private fun updateSingleWidget(
            ctx: Context,
            mgr: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val views = RemoteViews(ctx.packageName, R.layout.widget_schedule)

            val openIntent = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                ctx,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            val refreshIntent = Intent(ctx, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            val refreshPi = PendingIntent.getBroadcast(
                ctx,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPi)

            val prefs = ctx.getSharedPreferences("kgk", Context.MODE_PRIVATE)
            val html = prefs.getString("html", null)
            val schedule = html?.let {
                try {
                    Parser.parse(it).takeIf { s -> s.groups.isNotEmpty() }
                } catch (_: Exception) {
                    null
                }
            }

            if (schedule == null) {
                views.setTextViewText(R.id.widget_header, "КГК · Расписание")
                views.setTextViewText(R.id.widget_date, "")
                views.setTextViewText(R.id.widget_status, "Нет сохранённых данных")
                views.setTextColor(R.id.widget_status, ctx.getColor(R.color.widget_accent))
                views.setTextViewText(R.id.widget_title, "Нажмите для загрузки")
                views.setTextViewText(R.id.widget_room, "")
                views.setTextViewText(R.id.widget_time, "")
                mgr.updateAppWidget(appWidgetId, views)
                return
            }

            val role = if (prefs.getString("role", "STUDENT") == "TEACHER") UserRole.TEACHER else UserRole.STUDENT
            val entity = if (role == UserRole.TEACHER) {
                prefs.getString("teacher", null)?.takeIf { it.isNotBlank() }
                    ?: ScheduleHelpers.buildDirectoryIndex(schedule).first.firstOrNull()?.name.orEmpty()
            } else {
                prefs.getString("group", null)?.takeIf { it.isNotBlank() }
                    ?: schedule.groups.keys.firstOrNull().orEmpty()
            }

            val rawSlots = if (role == UserRole.TEACHER) {
                ScheduleHelpers.buildTeacherSlots(schedule, entity)
            } else {
                schedule.groups[entity]
            }
            val activeSlots = rawSlots.orEmpty().filter { !it.isEmpty }
            val today = LocalDate.now(Parser.collegeZone)
            val nowTime = LocalTime.now(Parser.collegeZone)
            val liveStatus = ScheduleHelpers.computeLiveStatus(schedule, rawSlots, today, nowTime)

            views.setTextViewText(
                R.id.widget_header,
                if (entity.isNotEmpty()) "КГК · $entity" else "КГК · Расписание",
            )
            views.setTextViewText(
                R.id.widget_date,
                schedule.dateText.substringBefore(" г.").trim(),
            )

            val targetSlot = when {
                liveStatus.activePairNumber != null ->
                    activeSlots.firstOrNull { it.pairNumber == liveStatus.activePairNumber }
                liveStatus.nextPairNumber != null ->
                    activeSlots.firstOrNull { it.pairNumber == liveStatus.nextPairNumber }
                liveStatus.kind == LiveKind.FUTURE_DAY -> activeSlots.firstOrNull()
                else -> null
            }

            if (targetSlot != null) {
                val pTitle = ScheduleHelpers.formatPairTitle(targetSlot.pairNumber, targetSlot.label)
                val statusLine = when (liveStatus.kind) {
                    LiveKind.ACTIVE -> {
                        val rem = liveStatus.sublabel.substringAfter("· ", "").ifEmpty { liveStatus.sublabel }
                        "Идёт $pTitle · $rem"
                    }
                    LiveKind.BREAK -> {
                        if (liveStatus.isHalfBreak) {
                            "${liveStatus.label} · 2 пол. скоро"
                        } else {
                            "${liveStatus.label} · далее $pTitle"
                        }
                    }
                    LiveKind.UPCOMING -> "${liveStatus.label} · ${liveStatus.sublabel.lowercase()}"
                    LiveKind.FUTURE_DAY -> "Следующий день · $pTitle"
                    else -> pTitle
                }
                val statusColor = when (liveStatus.kind) {
                    LiveKind.ACTIVE -> ctx.getColor(R.color.widget_accent)
                    LiveKind.BREAK, LiveKind.FUTURE_DAY -> ctx.getColor(R.color.widget_pine)
                    else -> ctx.getColor(R.color.widget_text_secondary)
                }

                val nav = ScheduleHelpers.getRoomNavHint(targetSlot)
                val roomStr = listOfNotNull(
                    targetSlot.room.ifEmpty { targetSlot.rawRoom }.takeIf { it.isNotEmpty() },
                    nav?.building?.takeIf { it.isNotEmpty() },
                ).joinToString(" · ")
                val metaExtra = if (role == UserRole.TEACHER && targetSlot.groups.isNotEmpty()) {
                    targetSlot.groups.joinToString(", ")
                } else {
                    targetSlot.teachers.firstOrNull().orEmpty()
                }

                views.setTextViewText(R.id.widget_status, statusLine)
                views.setTextColor(R.id.widget_status, statusColor)
                views.setTextViewText(R.id.widget_title, targetSlot.title)
                views.setTextViewText(
                    R.id.widget_room,
                    roomStr.ifEmpty { metaExtra }.ifEmpty { "Без указания аудитории" },
                )
                views.setTextViewText(R.id.widget_time, targetSlot.timeSpan)
            } else {
                val statusColor = when (liveStatus.kind) {
                    LiveKind.FUTURE_DAY -> ctx.getColor(R.color.widget_pine)
                    else -> ctx.getColor(R.color.widget_text_secondary)
                }
                views.setTextViewText(R.id.widget_status, liveStatus.label)
                views.setTextColor(R.id.widget_status, statusColor)
                views.setTextViewText(
                    R.id.widget_title,
                    if (activeSlots.isEmpty()) "В обычном расписании пар не указано" else liveStatus.sublabel,
                )
                views.setTextViewText(R.id.widget_room, "")
                views.setTextViewText(R.id.widget_time, "")
            }

            mgr.updateAppWidget(appWidgetId, views)
        }
    }
}
