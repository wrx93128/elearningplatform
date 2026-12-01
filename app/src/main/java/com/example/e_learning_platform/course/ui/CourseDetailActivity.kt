package com.example.e_learning_platform.course.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.e_learning_platform.course.viewmodel.CourseDetailViewModel
import com.example.e_learning_platform.ui.theme.ElearningplatformTheme

class CourseDetailActivity : ComponentActivity() {

    private val viewModel: CourseDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val courseId = intent.getStringExtra(EXTRA_COURSE_ID) ?: ""
        val preferOffline = intent.getBooleanExtra(EXTRA_PREFER_OFFLINE, false)

        if (savedInstanceState == null && courseId.isNotBlank()) {
            viewModel.loadCourseDetails(courseId, preferOffline = preferOffline)
        }

        setContent {
            ElearningplatformTheme {
                CourseDetailScreen(
                    viewModel = viewModel,
                    courseId = courseId,
                    onBackClick = { finish() }
                )
            }
        }
    }

    companion object {
        private const val EXTRA_COURSE_ID = "extra_course_id"
        private const val EXTRA_PREFER_OFFLINE = "extra_prefer_offline"

        fun createIntent(context: Context, courseId: String, preferOffline: Boolean = false): Intent {
            return Intent(context, CourseDetailActivity::class.java).apply {
                putExtra(EXTRA_COURSE_ID, courseId)
                putExtra(EXTRA_PREFER_OFFLINE, preferOffline)
            }
        }
    }
}
