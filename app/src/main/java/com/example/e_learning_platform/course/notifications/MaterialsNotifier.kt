package com.example.e_learning_platform.course.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.e_learning_platform.MainActivity
import com.example.e_learning_platform.R
import com.example.e_learning_platform.course.ui.CourseDetailActivity

/** Wyświetla systemowe powiadomienia o nowych / zaktualizowanych materiałach. */
class MaterialsNotifier(context: Context) {

    private val appContext = context.applicationContext

    fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Nowe materiały",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Powiadomienia o nowych i zaktualizowanych kursach"
        }
        appContext.getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(channel)
    }

    fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(appContext).areNotificationsEnabled()
    }

    fun notify(changes: List<MaterialChange>) {
        if (changes.isEmpty() || !canPostNotifications()) return
        ensureChannel()

        val manager = NotificationManagerCompat.from(appContext)
        try {
            if (changes.size <= MAX_INDIVIDUAL_NOTIFICATIONS) {
                changes.forEach { change ->
                    manager.notify(change.courseId.hashCode(), buildSingle(change))
                }
            } else {
                manager.notify(SUMMARY_NOTIFICATION_ID, buildSummary(changes))
            }
        } catch (_: SecurityException) {
            // Uprawnienie cofnięte w trakcie działania — pomijamy powiadomienie.
        }
    }

    private fun buildSingle(change: MaterialChange) =
        NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_book)
            .setContentTitle(
                when (change) {
                    is MaterialChange.NewCourse -> "Nowy kurs"
                    is MaterialChange.UpdatedCourse -> "Zaktualizowano kurs"
                }
            )
            .setContentText(
                when (change) {
                    is MaterialChange.NewCourse -> "Dostępny jest nowy kurs: ${change.courseTitle}"
                    is MaterialChange.UpdatedCourse ->
                        "${change.courseTitle} — nowa wersja v${change.newVersion}"
                }
            )
            .setContentIntent(openCourseIntent(change.courseId))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

    private fun buildSummary(changes: List<MaterialChange>) =
        NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_book)
            .setContentTitle("Nowe materiały (${changes.size})")
            .setContentText(changes.joinToString { it.courseTitle })
            .setStyle(
                NotificationCompat.InboxStyle().also { style ->
                    changes.forEach { change ->
                        val prefix = if (change is MaterialChange.NewCourse) "Nowy" else "Aktualizacja"
                        style.addLine("$prefix: ${change.courseTitle}")
                    }
                }
            )
            .setContentIntent(openMainIntent())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

    private fun openCourseIntent(courseId: String): PendingIntent {
        val intent = CourseDetailActivity.createIntent(appContext, courseId, preferOffline = false)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            appContext,
            courseId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openMainIntent(): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            appContext,
            SUMMARY_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ID = "new_materials"
        private const val SUMMARY_NOTIFICATION_ID = 4200
        private const val MAX_INDIVIDUAL_NOTIFICATIONS = 3
    }
}
