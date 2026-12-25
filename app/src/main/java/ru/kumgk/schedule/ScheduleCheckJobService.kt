package ru.kumgk.schedule

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

object ScheduleNotifier {
    const val CHANNEL_ID = "kgk_schedule_updates"
    private const val JOB_ID = 4107
    private const val NOTIFY_ID = 4108
    private const val PREF_KGK = "kgk"
    private const val KEY_NOTIFY_ENABLED = "notify_enabled"
    private const val KEY_LAST_SIG = "last_notified_sig"

    fun hasNotificationPermission(ctx: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isEnabled(ctx: Context): Boolean {
        val prefs = ctx.getSharedPreferences(PREF_KGK, Context.MODE_PRIVATE)
        val defaultOn = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        return prefs.getBoolean(KEY_NOTIFY_ENABLED, defaultOn) && hasNotificationPermission(ctx)
    }

    fun setEnabled(ctx: Context, enabled: Boolean) {
        val prefs = ctx.getSharedPreferences(PREF_KGK, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_NOTIFY_ENABLED, enabled).apply()
        if (enabled && hasNotificationPermission(ctx)) {
            ensureChannel(ctx)
            schedulePeriodicSync(ctx)
        } else {
            cancelPeriodicSync(ctx)
        }
    }

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = nm.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Обновления расписания КГК",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Уведомления о новом дне и заменах пар на kumgk.ru"
            }
            nm.createNotificationChannel(ch)
        }
    }

    fun schedulePeriodicSync(ctx: Context) {
        val scheduler = ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (scheduler.getPendingJob(JOB_ID) != null) return
        val job = JobInfo.Builder(JOB_ID, ComponentName(ctx, ScheduleCheckJobService::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(30 * 60 * 1000L)
            .setPersisted(true)
            .build()
        scheduler.schedule(job)
    }

    fun cancelPeriodicSync(ctx: Context) {
        val scheduler = ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        scheduler.cancel(JOB_ID)
    }

    fun checkAndNotify(ctx: Context, schedule: Schedule, postNotification: Boolean = true) {
        if (schedule.groups.isEmpty()) return
        val prefs = ctx.getSharedPreferences(PREF_KGK, Context.MODE_PRIVATE)
        val role = if (prefs.getString("role", "STUDENT") == "TEACHER") UserRole.TEACHER else UserRole.STUDENT
        val entity = if (role == UserRole.TEACHER) {
            prefs.getString("teacher", null)?.takeIf { it.isNotBlank() }
                ?: ScheduleHelpers.buildDirectoryIndex(schedule).first.firstOrNull()?.name.orEmpty()
        } else {
            prefs.getString("group", null)?.takeIf { it.isNotBlank() }
                ?: schedule.groups.keys.firstOrNull().orEmpty()
        }
        if (!NativeInsights.canTrack(schedule, entity, role, System.currentTimeMillis(), System.currentTimeMillis(), false)) return
        if (schedule.date?.isBefore(java.time.LocalDate.now(Parser.collegeZone)) != false) return

        val slots = if (role == UserRole.TEACHER) {
            ScheduleHelpers.buildTeacherSlots(schedule, entity)
        } else {
            schedule.groups[entity].orEmpty()
        }
        val dateKey = schedule.date?.toString() ?: schedule.dateText.ifEmpty { "nodate" }
        val (diff, _) = ScheduleSnapshotStore.recordAndCompute(ctx, dateKey, role, entity, slots)

        val fp = ScheduleSnapshotStore.slotsFingerprint(slots)
        val entityKey = "${role.name}:$entity"
        val currentSig = "$dateKey|$entityKey|$fp"
        val prevSig = prefs.getString(KEY_LAST_SIG, null)
        prefs.edit().putString(KEY_LAST_SIG, currentSig).apply()

        if (!postNotification || prevSig == null || prevSig == currentSig || !isEnabled(ctx)) return

        val prevParts = prevSig.split("|", limit = 3)
        val prevDate = prevParts.getOrNull(0).orEmpty()
        val prevEntityKey = prevParts.getOrNull(1).orEmpty()

        if (prevDate.isNotEmpty() && prevDate != dateKey && schedule.dateText.isNotEmpty()) {
            val activeCount = slots.count { !it.isEmpty }
            val wd = if (schedule.weekdayText.isNotEmpty()) " (${schedule.weekdayText})" else ""
            showNotification(
                ctx = ctx,
                title = "Новое расписание на ${schedule.dateText}$wd",
                body = "$entity · пар по расписанию: $activeCount",
            )
        } else if (prevEntityKey == entityKey && diff.totalChanges > 0) {
            val body = diff.items.take(2).joinToString(" · ") { "${it.pairTitle}: ${it.summary}" }
            showNotification(
                ctx = ctx,
                title = "Изменения в расписании ($entity)",
                body = body,
            )
        }
    }

    fun showNotification(ctx: Context, title: String, body: String) {
        if (!hasNotificationPermission(ctx)) return
        ensureChannel(ctx)
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val openIntent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            ctx,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_kgk)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFY_ID, notification)
    }
}

class ScheduleCheckJobService : JobService() {
    @Volatile
    private var workerThread: Thread? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        workerThread = Thread {
            try {
                val html = Net.fetch()
                val parsed = Parser.parse(html)
                if (parsed.groups.isNotEmpty()) {
                    val prefs = getSharedPreferences("kgk", Context.MODE_PRIVATE)
                    prefs.edit()
                        .putString("html", html)
                        .putLong("at", System.currentTimeMillis())
                        .apply()
                    ScheduleNotifier.checkAndNotify(applicationContext, parsed, postNotification = true)
                    ScheduleWidgetProvider.updateAllWidgets(applicationContext)
                }
            } catch (_: Exception) {
            } finally {
                jobFinished(params, false)
            }
        }.apply { start() }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        workerThread?.interrupt()
        workerThread = null
        return true
    }
}
