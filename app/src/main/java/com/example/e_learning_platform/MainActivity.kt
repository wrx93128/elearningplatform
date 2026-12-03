package com.example.e_learning_platform

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.e_learning_platform.course.notifications.MaterialsNotifier
import com.example.e_learning_platform.course.notifications.NewMaterialsScheduler
import com.example.e_learning_platform.auth.ui.AuthContainerScreen
import com.example.e_learning_platform.auth.viewmodel.AuthSessionState
import com.example.e_learning_platform.auth.viewmodel.AuthViewModel
import com.example.e_learning_platform.course.ui.CourseDetailActivity
import com.example.e_learning_platform.course.ui.CourseListScreen
import com.example.e_learning_platform.course.viewmodel.CourseListViewModel
import com.example.e_learning_platform.quiz.api.QuizApiService
import com.example.e_learning_platform.quiz.model.QuizSummary
import com.example.e_learning_platform.quiz.ui.CreateQuizActivity
import com.example.e_learning_platform.quiz.ui.QuizTakingActivity
import com.example.e_learning_platform.ui.theme.ElearningplatformTheme
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.Insights
import com.example.e_learning_platform.course.ui.CourseEditorActivity
import com.example.e_learning_platform.quiz.ui.ProgressScreen
import com.example.e_learning_platform.quiz.viewmodel.ProgressViewModel
import androidx.compose.material.icons.filled.AccountCircle
import com.example.e_learning_platform.auth.model.User
import com.example.e_learning_platform.auth.ui.ProfileScreen
import com.example.e_learning_platform.auth.viewmodel.ProfileViewModel
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import com.example.e_learning_platform.auth.model.UserRole
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()
    private val courseListViewModel: CourseListViewModel by viewModels()
    private val progressViewModel: ProgressViewModel by viewModels()
    private val profileViewModel: ProfileViewModel by viewModels()

    /** Zwiększany po powrocie z innego ekranu, żeby odświeżyć listy (quizy, kursy, wyniki). */
    private val refreshKey = mutableIntStateOf(0)

    override fun onRestart() {
        super.onRestart()
        refreshKey.intValue++
        courseListViewModel.loadCourses()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ElearningplatformTheme {
                val authUiState by authViewModel.uiState.collectAsState()

                when (val sessionState = authUiState.sessionState) {
                    AuthSessionState.Checking -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    AuthSessionState.Unauthenticated -> {
                        AuthContainerScreen(
                            authViewModel = authViewModel,
                            uiState = authUiState
                        )
                    }
                    is AuthSessionState.Authenticated -> {
                        NewMaterialsNotificationsEffect()
                        MainScreen(
                            sessionState = sessionState,
                            courseListViewModel = courseListViewModel,
                            progressViewModel = progressViewModel,
                            profileViewModel = profileViewModel,
                            onUserUpdated = authViewModel::updateCurrentUser,
                            refreshKey = refreshKey.intValue,
                            onNavigateToCreateCourse = {
                                startActivity(CourseEditorActivity.createIntent(this))
                            },
                            onLogout = {
                                NewMaterialsScheduler.cancelAll(this)
                                authViewModel.logout()
                            },
                            onNavigateToCreateQuiz = {
                                startActivity(Intent(this, CreateQuizActivity::class.java))
                            },
                            onNavigateToEditQuiz = { quizId ->
                                startActivity(CreateQuizActivity.createIntent(this, quizId))
                            },
                            onNavigateToTakeQuiz = { quizId ->
                                startActivity(QuizTakingActivity.createIntent(this, quizId))
                            },
                            onNavigateToCourse = { courseId, preferOffline ->
                                startActivity(CourseDetailActivity.createIntent(this, courseId, preferOffline))
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Po zalogowaniu: tworzy kanał powiadomień, prosi o uprawnienie POST_NOTIFICATIONS (Android 13+)
 * i planuje cykliczne sprawdzanie nowych materiałów w tle (WorkManager).
 */
@Composable
private fun NewMaterialsNotificationsEffect() {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Odmowa jest obsługiwana w MaterialsNotifier — powiadomienia po prostu nie są wysyłane. */ }

    LaunchedEffect(Unit) {
        MaterialsNotifier(context).ensureChannel()
        NewMaterialsScheduler.schedulePeriodic(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    sessionState: AuthSessionState.Authenticated,
    courseListViewModel: CourseListViewModel,
    progressViewModel: ProgressViewModel,
    profileViewModel: ProfileViewModel,
    onUserUpdated: (User) -> Unit,
    refreshKey: Int,
    onNavigateToCreateCourse: () -> Unit,
    onLogout: () -> Unit,
    onNavigateToCreateQuiz: () -> Unit,
    onNavigateToEditQuiz: (String) -> Unit,
    onNavigateToTakeQuiz: (String) -> Unit,
    onNavigateToCourse: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var quizzes by remember { mutableStateOf<List<QuizSummary>>(emptyList()) }
    var quizToDelete by remember { mutableStateOf<QuizSummary?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val currentUser = sessionState.user

    fun loadQuizzes() {
        coroutineScope.launch {
            val result = QuizApiService.default.getQuizzes()
            quizzes = result.getOrDefault(emptyList())
        }
    }

    fun canModifyQuiz(quiz: QuizSummary): Boolean =
        currentUser.role == UserRole.ADMIN || (quiz.createdById != null && quiz.createdById == currentUser.id)

    quizToDelete?.let { quiz ->
        AlertDialog(
            onDismissRequest = { quizToDelete = null },
            title = { Text("Usunąć quiz?") },
            text = { Text("Quiz \"${quiz.title}\" zostanie trwale usunięty razem z wynikami wszystkich podejść. Tej operacji nie można cofnąć.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        quizToDelete = null
                        coroutineScope.launch {
                            QuizApiService.default.deleteQuiz(quiz.id)
                                .onSuccess {
                                    Toast.makeText(context, "Usunięto quiz '${quiz.title}'.", Toast.LENGTH_SHORT).show()
                                    loadQuizzes()
                                }
                                .onFailure { error ->
                                    Toast.makeText(context, "Nie udało się usunąć quizu: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
                                }
                        }
                    }
                ) { Text("Usuń", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { quizToDelete = null }) { Text("Anuluj") } }
        )
    }

    LaunchedEffect(refreshKey) {
        loadQuizzes()
    }

    LaunchedEffect(selectedTab, refreshKey) {
        if (selectedTab == TAB_PROGRESS || selectedTab == TAB_PROFILE) progressViewModel.load()
        if (selectedTab == TAB_PROFILE) profileViewModel.refresh(sessionState.user, onUserUpdated)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Quiz, contentDescription = null) },
                    label = { Text("Quizy") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Book, contentDescription = null) },
                    label = { Text("Kursy") }
                )
                NavigationBarItem(
                    selected = selectedTab == TAB_PROGRESS,
                    onClick = { selectedTab = TAB_PROGRESS },
                    icon = { Icon(Icons.Default.Insights, contentDescription = null) },
                    label = { Text("Wyniki") }
                )
                NavigationBarItem(
                    selected = selectedTab == TAB_PROFILE,
                    onClick = { selectedTab = TAB_PROFILE },
                    icon = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
                    label = { Text("Profil") }
                )
            }
        }
    ) { innerPadding ->
        if (selectedTab == 0) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = "E-Learning Platform",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = onLogout
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Wyloguj się"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            ) { quizPadding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(quizPadding)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Witaj, ${sessionState.user.name}!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            AssistChip(
                                onClick = {},
                                label = { Text(sessionState.user.email) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )

                            Text(
                                text = "Przeglądaj materiały szkoleniowe offline oraz rozwiązuj interaktywne quizy wiedzy.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Dostępne quizy (${quizzes.size})",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )

                            Button(
                                onClick = onNavigateToCreateQuiz
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Nowy quiz")
                            }
                        }
                    }

                    items(quizzes, key = { it.id }) { quizSummary ->
                        QuizCardItem(
                            quiz = quizSummary,
                            onSolveClick = { onNavigateToTakeQuiz(quizSummary.id) },
                            canModify = canModifyQuiz(quizSummary),
                            onEditClick = { onNavigateToEditQuiz(quizSummary.id) },
                            onDeleteClick = { quizToDelete = quizSummary }
                        )
                    }
                }
            }
        } else if (selectedTab == 1) {
            Box(modifier = Modifier.padding(innerPadding)) {
                CourseListScreen(
                    viewModel = courseListViewModel,
                    onOpenCourse = { courseId, preferOffline ->
                        onNavigateToCourse(courseId, preferOffline)
                    },
                    canManageCourses = sessionState.user.canManageCourses,
                    onCreateCourse = onNavigateToCreateCourse
                )
            }
        } else if (selectedTab == TAB_PROGRESS) {
            Box(modifier = Modifier.padding(innerPadding)) {
                ProgressScreen(
                    viewModel = progressViewModel,
                    onReLogin = onLogout
                )
            }
        } else {
            val progressState by progressViewModel.uiState.collectAsState()
            Box(modifier = Modifier.padding(innerPadding)) {
                ProfileScreen(
                    sessionUser = sessionState.user,
                    viewModel = profileViewModel,
                    progressStats = progressState.stats,
                    onRefresh = {
                        progressViewModel.load()
                        profileViewModel.refresh(sessionState.user, onUserUpdated)
                    },
                    onLogout = onLogout
                )
            }
        }
    }
}

private const val TAB_PROGRESS = 2
private const val TAB_PROFILE = 3

@Composable
fun QuizCardItem(
    quiz: QuizSummary,
    onSolveClick: () -> Unit,
    modifier: Modifier = Modifier,
    canModify: Boolean = false,
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = quiz.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                if (canModify) {
                    IconButton(onClick = onEditClick) {
                        Icon(Icons.Default.Edit, contentDescription = "Edytuj quiz ${quiz.title}")
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Usuń quiz ${quiz.title}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                if (quiz.timeLimitMinutes != null) {
                    AssistChip(
                        onClick = {},
                        label = { Text("${quiz.timeLimitMinutes} min") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Timer,
                                contentDescription = null,
                                modifier = Modifier.height(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }

            if (quiz.description.isNotBlank()) {
                Text(
                    text = quiz.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pytania: ${quiz.questionCount} • Punkty: ${quiz.totalPoints}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Button(onClick = onSolveClick) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rozwiąż quiz")
                }
            }
        }
    }
}
