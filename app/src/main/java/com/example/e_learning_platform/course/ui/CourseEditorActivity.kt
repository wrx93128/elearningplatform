package com.example.e_learning_platform.course.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.e_learning_platform.course.model.SectionFormErrors
import com.example.e_learning_platform.course.viewmodel.CourseEditorUiState
import com.example.e_learning_platform.course.viewmodel.CourseEditorViewModel
import com.example.e_learning_platform.course.viewmodel.SectionDraft
import com.example.e_learning_platform.ui.theme.ElearningplatformTheme

/** Tworzenie (bez ID) albo edycja (z ID) kursu. Zwraca RESULT_OK po zapisie. */
class CourseEditorActivity : ComponentActivity() {

    private val viewModel: CourseEditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.init(intent.getStringExtra(EXTRA_COURSE_ID))

        setContent {
            ElearningplatformTheme {
                val uiState by viewModel.uiState.collectAsState()

                LaunchedEffect(uiState.savedCourseId) {
                    val savedId = uiState.savedCourseId ?: return@LaunchedEffect
                    setResult(
                        Activity.RESULT_OK,
                        Intent().putExtra(EXTRA_COURSE_ID, savedId)
                    )
                    finish()
                }

                CourseEditorScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBackClick = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_COURSE_ID = "extra_course_id"

        fun createIntent(context: Context, courseId: String? = null): Intent =
            Intent(context, CourseEditorActivity::class.java).apply {
                if (courseId != null) putExtra(EXTRA_COURSE_ID, courseId)
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseEditorScreen(
    uiState: CourseEditorUiState,
    viewModel: CourseEditorViewModel,
    onBackClick: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.generalError) {
        uiState.generalError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearGeneralError()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditMode) "Edytuj kurs" else "Nowy kurs",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Powrót")
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::save,
                        enabled = !uiState.isSaving && !uiState.isLoading
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Check, contentDescription = "Zapisz kurs")
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Informacje o kursie", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            item {
                FormField(
                    value = uiState.title,
                    onValueChange = viewModel::onTitleChange,
                    label = "Tytuł kursu *",
                    error = uiState.errors.title
                )
            }
            item {
                FormField(
                    value = uiState.description,
                    onValueChange = viewModel::onDescriptionChange,
                    label = "Opis",
                    singleLine = false,
                    minLines = 3
                )
            }
            item {
                FormField(
                    value = uiState.category,
                    onValueChange = viewModel::onCategoryChange,
                    label = "Kategoria",
                    supporting = "Puste pole = \"Ogólne\""
                )
            }
            item {
                FormField(
                    value = uiState.coverImageUrl,
                    onValueChange = viewModel::onCoverImageUrlChange,
                    label = "Adres okładki (URL)",
                    error = uiState.errors.coverImageUrl,
                    keyboardType = KeyboardType.Uri
                )
            }

            item {
                Text(
                    text = "Rozdziały (${uiState.sections.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
                uiState.errors.sections?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            itemsIndexed(uiState.sections, key = { _, section -> section.key }) { index, section ->
                SectionEditorCard(
                    index = index,
                    section = section,
                    errors = uiState.errors.sectionErrors[index],
                    canRemove = uiState.sections.size > 1,
                    canMoveUp = index > 0,
                    canMoveDown = index < uiState.sections.lastIndex,
                    onChange = { transform -> viewModel.updateSection(index, transform) },
                    onRemove = { viewModel.removeSection(index) },
                    onMoveUp = { viewModel.moveSection(index, -1) },
                    onMoveDown = { viewModel.moveSection(index, 1) }
                )
            }

            item {
                OutlinedButton(onClick = viewModel::addSection, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Dodaj rozdział")
                }
            }

            item {
                Button(
                    onClick = viewModel::save,
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 24.dp)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(if (uiState.isEditMode) "Zapisz zmiany" else "Utwórz kurs")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionEditorCard(
    index: Int,
    section: SectionDraft,
    errors: SectionFormErrors?,
    canRemove: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onChange: ((SectionDraft) -> SectionDraft) -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Rozdział ${index + 1}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Przesuń rozdział ${index + 1} w górę")
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Przesuń rozdział ${index + 1} w dół")
                }
                IconButton(onClick = onRemove, enabled = canRemove) {
                    Icon(Icons.Default.Delete, contentDescription = "Usuń rozdział ${index + 1}")
                }
            }
            FormField(
                value = section.title,
                onValueChange = { v -> onChange { it.copy(title = v) } },
                label = "Tytuł rozdziału *",
                error = errors?.title
            )
            FormField(
                value = section.textContent,
                onValueChange = { v -> onChange { it.copy(textContent = v) } },
                label = "Treść *",
                error = errors?.textContent,
                singleLine = false,
                minLines = 4
            )
            FormField(
                value = section.imageUrl,
                onValueChange = { v -> onChange { it.copy(imageUrl = v) } },
                label = "Adres obrazka (URL, opcjonalnie)",
                error = errors?.imageUrl,
                keyboardType = KeyboardType.Uri
            )
            FormField(
                value = section.imageCaption,
                onValueChange = { v -> onChange { it.copy(imageCaption = v) } },
                label = "Podpis obrazka (opcjonalnie)"
            )
        }
    }
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String? = null,
    supporting: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = (error ?: supporting)?.let { text -> { Text(text) } },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth()
    )
}
