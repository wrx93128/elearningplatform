package com.example.e_learning_platform.course.api

import com.example.e_learning_platform.course.model.Course
import com.example.e_learning_platform.course.model.CourseSection
import com.example.e_learning_platform.course.model.CourseSummary
import com.example.e_learning_platform.course.model.CourseUpsertRequest
import com.example.e_learning_platform.course.model.toUpsertRequest
import java.util.UUID
import com.example.e_learning_platform.course.model.CourseVersionInfo
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.format.DateTimeFormatter

class MockCourseApiService : CourseApiService {

    private val mutex = Mutex()
    private val coursesMap = mutableMapOf<String, Course>()
    private var isSimulatedOffline = false

    init {
        val course1Id = "course-android-101"
        coursesMap[course1Id] = Course(
            id = course1Id,
            title = "Nowoczesny Android z Jetpack Compose",
            description = "Kompleksowy kurs tworzenia aplikacji mobilnych w języku Kotlin z wykorzystaniem Jetpack Compose oraz architektur rekomendowanych przez Google.",
            category = "Android & Kotlin",
            coverImageUrl = "https://images.unsplash.com/photo-1607252650355-f7fd0460ccdb",
            version = 1L,
            updatedAt = DateTimeFormatter.ISO_INSTANT.format(Instant.now()),
            sections = listOf(
                CourseSection(
                    id = "sec-1",
                    title = "1. Wprowadzenie do deklaratywnego UI",
                    order = 1,
                    textContent = "Jetpack Compose to nowoczesny pakiet narzędzi firmy Google do budowania natywnego interfejsu użytkownika systemu Android. Upraszcza i przyspiesza tworzenie UI na Androidzie dzięki mniejszej ilości kodu, potężnym narzędziom i intuicyjnym interfejsom API w języku Kotlin.",
                    imageUrl = "https://developer.android.com/static/images/jetpack/compose-hero.png",
                    imageCaption = "Architektura deklaratywna Jetpack Compose"
                ),
                CourseSection(
                    id = "sec-2",
                    title = "2. Stan w Jetpack Compose (State & Recomposition)",
                    order = 2,
                    textContent = "Stan w aplikacji określa, co jest wyświetlane na ekranie w dowolnym momencie. Compose wykorzystuje funkcje remember oraz mutableStateOf do śledzenia zmian stanu i automatycznego przerysowywania (rekompozycji) tylko tych elementów UI, które tego wymagają.",
                    imageUrl = "https://developer.android.com/static/images/jetpack/compose-state.png",
                    imageCaption = "Cykl rekompozycji i zarządzanie stanem"
                ),
                CourseSection(
                    id = "sec-3",
                    title = "3. Zarządzanie danymi offline i Room DB",
                    order = 3,
                    textContent = "Aplikacje mobilne powinny działać niezawodnie bez dostępu do sieci. Lokalny zapis danych pozwala na zachowanie treści kursów, preferencji oraz postępów użytkownika w bazie danych Room lub plikach lokalnych.",
                    imageUrl = "https://developer.android.com/static/images/topic/libraries/architecture/room-architecture.png",
                    imageCaption = "Przepływ danych z wykorzystaniem lokalnej bazy danych"
                )
            )
        )

        val course2Id = "course-kotlin-coroutines"
        coursesMap[course2Id] = Course(
            id = course2Id,
            title = "Kotlin Coroutines & Flow w praktyce",
            description = "Dowiedz się, jak pisać wydajny kod asynchroniczny bez blokowania wątku głównego (UI Thread) za pomocą wielowątkowości w Kotlinie.",
            category = "Kotlin",
            coverImageUrl = "https://images.unsplash.com/photo-1555066931-4365d14bab8c",
            version = 1L,
            updatedAt = DateTimeFormatter.ISO_INSTANT.format(Instant.now()),
            sections = listOf(
                CourseSection(
                    id = "kc-sec-1",
                    title = "1. Podstawy korutyn i Dyspozytory",
                    order = 1,
                    textContent = "Korutyny w Kotlinie pozwalają na wykonywanie długotrwałych operacji (np. pobieranie danych z sieci, odczyt z dysku) w sposób współbieżny bez blokowania wątku UI. Kluczowe dyspozytory to Dispatchers.Main, Dispatchers.IO oraz Dispatchers.Default.",
                    imageUrl = "https://kotlinlang.org/docs/images/coroutines-diagram.png",
                    imageCaption = "Dyspozytory wątków w Kotlin Coroutines"
                ),
                CourseSection(
                    id = "kc-sec-2",
                    title = "2. Reaktywne strumienie danych z Kotlin Flow",
                    order = 2,
                    textContent = "Flow to asynchroniczny strumień danych emitujący wartości w sposób zimny (cold stream). Pozwala na transformację, filtrowanie i bezpieczną obsługę błędów w czasie rzeczywistym.",
                    imageUrl = null,
                    imageCaption = null
                )
            )
        )
    }

    fun setSimulatedOffline(offline: Boolean) {
        isSimulatedOffline = offline
    }

    suspend fun updateCourseContentOnServer(
        courseId: String,
        newTitle: String? = null,
        addedSections: List<CourseSection> = emptyList()
    ): Result<Course> = mutex.withLock {
        val existing = coursesMap[courseId]
            ?: return@withLock Result.failure(NoSuchElementException("Course not found: $courseId"))

        val updatedVersion = existing.version + 1
        val updatedSections = existing.sections + addedSections
        val updatedCourse = existing.copy(
            title = newTitle ?: existing.title,
            version = updatedVersion,
            updatedAt = DateTimeFormatter.ISO_INSTANT.format(Instant.now()),
            sections = updatedSections
        )

        coursesMap[courseId] = updatedCourse
        Result.success(updatedCourse)
    }

    override suspend fun getCourses(): Result<List<CourseSummary>> = mutex.withLock {
        if (isSimulatedOffline) {
            return@withLock Result.failure(IllegalStateException("Simulated offline: Network unavailable"))
        }
        val summaries = coursesMap.values.map { course ->
            CourseSummary(
                id = course.id,
                title = course.title,
                description = course.description,
                category = course.category,
                coverImageUrl = course.coverImageUrl,
                version = course.version,
                updatedAt = course.updatedAt,
                sectionCount = course.sections.size,
                estimatedReadTimeMinutes = course.estimatedReadTimeMinutes
            )
        }
        Result.success(summaries)
    }

    override suspend fun getCourseDetails(id: String): Result<Course> = mutex.withLock {
        if (isSimulatedOffline) {
            return@withLock Result.failure(IllegalStateException("Simulated offline: Network unavailable"))
        }
        val course = coursesMap[id]
            ?: return@withLock Result.failure(NoSuchElementException("Course '$id' not found"))
        Result.success(course)
    }

    override suspend fun getCourseVersion(id: String): Result<CourseVersionInfo> = mutex.withLock {
        if (isSimulatedOffline) {
            return@withLock Result.failure(IllegalStateException("Simulated offline: Network unavailable"))
        }
        val course = coursesMap[id]
            ?: return@withLock Result.failure(NoSuchElementException("Course '$id' not found"))

        val hash = "${course.id}_v${course.version}_s${course.sections.size}"
        Result.success(
            CourseVersionInfo(
                courseId = course.id,
                version = course.version,
                updatedAt = course.updatedAt,
                contentHash = hash
            )
        )
    }

    override suspend fun downloadImageBytes(imageUrl: String): Result<ByteArray> = mutex.withLock {
        if (isSimulatedOffline) {
            return@withLock Result.failure(IllegalStateException("Simulated offline: Network unavailable"))
        }
        val mockPngBytes = byteArrayOf(
            0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte(), 0x0D.toByte(), 0x0A.toByte(), 0x1A.toByte(), 0x0A.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x0D.toByte(), 0x49.toByte(), 0x48.toByte(), 0x44.toByte(), 0x52.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x01.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x01.toByte(),
            0x08.toByte(), 0x06.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x1F.toByte(), 0x15.toByte(), 0xC4.toByte(),
            0x89.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x0A.toByte(), 0x49.toByte(), 0x44.toByte(), 0x41.toByte(),
            0x54.toByte(), 0x78.toByte(), 0x9C.toByte(), 0x63.toByte(), 0x00.toByte(), 0x01.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x05.toByte(), 0x00.toByte(), 0x01.toByte(), 0x0D.toByte(), 0x0A.toByte(), 0x2D.toByte(), 0xB4.toByte(), 0x00.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x49.toByte(), 0x45.toByte(), 0x4E.toByte(), 0x44.toByte(), 0xAE.toByte(),
            0x42.toByte(), 0x60.toByte(), 0x82.toByte()
        )
        Result.success(mockPngBytes)
    }

    override suspend fun createCourse(request: CourseUpsertRequest): Result<Course> = mutex.withLock {
        if (isSimulatedOffline) {
            return@withLock Result.failure(IllegalStateException("Simulated offline: Network unavailable"))
        }
        val id = "course-" + UUID.randomUUID().toString().take(8)
        val course = courseFromRequest(id, request, version = 1L)
        coursesMap[id] = course
        Result.success(course)
    }

    override suspend fun updateCourse(id: String, request: CourseUpsertRequest): Result<Course> = mutex.withLock {
        if (isSimulatedOffline) {
            return@withLock Result.failure(IllegalStateException("Simulated offline: Network unavailable"))
        }
        val existing = coursesMap[id]
            ?: return@withLock Result.failure(NoSuchElementException("Course '$id' not found"))
        if (existing.toUpsertRequest() == request) {
            return@withLock Result.success(existing)
        }
        val updated = courseFromRequest(id, request, version = existing.version + 1)
        coursesMap[id] = updated
        Result.success(updated)
    }

    override suspend fun deleteCourse(id: String): Result<Unit> = mutex.withLock {
        if (isSimulatedOffline) {
            return@withLock Result.failure(IllegalStateException("Simulated offline: Network unavailable"))
        }
        if (coursesMap.remove(id) == null) {
            return@withLock Result.failure(NoSuchElementException("Course '$id' not found"))
        }
        Result.success(Unit)
    }

    private fun courseFromRequest(id: String, request: CourseUpsertRequest, version: Long): Course = Course(
        id = id,
        title = request.title,
        description = request.description,
        category = request.category,
        coverImageUrl = request.coverImageUrl,
        version = version,
        updatedAt = DateTimeFormatter.ISO_INSTANT.format(Instant.now()),
        sections = request.sections.mapIndexed { index, input ->
            CourseSection(
                id = "$id-sec-${index + 1}",
                title = input.title,
                order = index + 1,
                textContent = input.textContent,
                imageUrl = input.imageUrl,
                imageCaption = input.imageCaption
            )
        }
    )
}
