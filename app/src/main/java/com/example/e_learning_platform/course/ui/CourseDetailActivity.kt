package com.example.e_learning_platform.course.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.e_learning_platform.auth.data.SessionManager
import com.example.e_learning_platform.course.viewmodel.CourseDetailViewModel
import com.example.e_learning_platform.ui.theme.ElearningplatformTheme

class CourseDetailActivity : ComponentActivity() {

    private val viewModel: CourseDetailViewModel by viewModels()

    private var courseId: String = ""

    private val editCourseLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && courseId.isNotBlank()) {
            // Po edycji pobieramy świeżą wersję z serwera
            viewModel.loadCourseDetails(courseId, preferOffline = false)
            setResult(Activity.RESULT_OK)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        courseId = intent.getStringExtra(EXTRA_COURSE_ID) ?: ""
        val preferOffline = intent.getBooleanExtra(EXTRA_PREFER_OFFLINE, false)
        val canManageCourses = SessionManager(this).getCurrentUser()?.canManageCourses == true

        if (savedInstanceState == null && courseId.isNotBlank()) {
            viewModel.loadCourseDetails(courseId, preferOffline = preferOffline)
        }

        setContent {
            ElearningplatformTheme {
                val uiState by viewModel.uiState.collectAsState()

                LaunchedEffect(uiState.isDeleted) {
                    if (uiState.isDeleted) {
                        setResult(Activity.RESULT_OK)
                        finish()
                    }
                }

                CourseDetailScreen(
                    viewModel = viewModel,
                    courseId = courseId,
                    onBackClick = { finish() },
                    canManageCourse = canManageCourses,
                    onEditClick = {
                        editCourseLauncher.launch(CourseEditorActivity.createIntent(this, courseId))
                    }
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
