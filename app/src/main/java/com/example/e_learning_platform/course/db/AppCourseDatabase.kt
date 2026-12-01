package com.example.e_learning_platform.course.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.e_learning_platform.course.db.dao.CourseDao
import com.example.e_learning_platform.course.db.entity.CourseEntity
import com.example.e_learning_platform.course.db.entity.CourseSectionEntity

@Database(
    entities = [
        CourseEntity::class,
        CourseSectionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppCourseDatabase : RoomDatabase() {

    abstract fun courseDao(): CourseDao

    companion object {
        @Volatile
        private var INSTANCE: AppCourseDatabase? = null

        fun getInstance(context: Context): AppCourseDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppCourseDatabase::class.java,
                    "elearning_courses.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
