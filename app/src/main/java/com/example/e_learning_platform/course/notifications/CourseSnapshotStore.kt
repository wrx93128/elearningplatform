package com.example.e_learning_platform.course.notifications

import android.content.Context
import com.example.e_learning_platform.network.NetworkClient
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

/** Trwały zapis ostatnio widzianych wersji kursów (courseId -> version). */
interface CourseSnapshotStore {
    fun load(): Map<String, Long>?
    fun save(snapshot: Map<String, Long>)
}

class SharedPrefsCourseSnapshotStore(context: Context) : CourseSnapshotStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val serializer = MapSerializer(String.serializer(), Long.serializer())

    override fun load(): Map<String, Long>? {
        val raw = prefs.getString(KEY_SNAPSHOT, null) ?: return null
        return runCatching { NetworkClient.json.decodeFromString(serializer, raw) }.getOrNull()
    }

    override fun save(snapshot: Map<String, Long>) {
        prefs.edit()
            .putString(KEY_SNAPSHOT, NetworkClient.json.encodeToString(serializer, snapshot))
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "new_materials_snapshot"
        const val KEY_SNAPSHOT = "course_versions"
    }
}
