package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CarouselProjectRepository
import com.example.data.TemplateCatalog
import com.example.model.AspectRatioOption
import com.example.model.CarouselProject
import com.example.model.CarouselTemplate
import com.example.model.TemplateCategory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProjectsUiState {
    data object Loading : ProjectsUiState
    data class Success(val projects: List<CarouselProject>) : ProjectsUiState
    data class Error(val message: String) : ProjectsUiState
}

class StudioViewModel(
    private val repository: CarouselProjectRepository
) : ViewModel() {

    val projectsState: StateFlow<ProjectsUiState> = repository.observeProjects()
        .map<List<CarouselProject>, ProjectsUiState> { ProjectsUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(ProjectsUiState.Error(rootError.message ?: "Unable to sync your cloud projects."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProjectsUiState.Loading
        )

    private val _selectedCategory = MutableStateFlow<TemplateCategory?>(null)
    val selectedCategory: StateFlow<TemplateCategory?> = _selectedCategory.asStateFlow()

    private val _isCreating = MutableStateFlow(false)
    val isCreating: StateFlow<Boolean> = _isCreating.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val templates: List<CarouselTemplate> = TemplateCatalog.templates

    fun selectCategory(category: TemplateCategory?) {
        _selectedCategory.value = category
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun createFromTemplate(
        template: CarouselTemplate,
        aspectRatio: AspectRatioOption,
        onCreated: (CarouselProject) -> Unit
    ) {
        if (_isCreating.value) return
        viewModelScope.launch {
            _isCreating.value = true
            val draft = TemplateCatalog.instantiateFromTemplate(template, aspectRatio)
            val result = repository.createProject(draft)
            _isCreating.value = false
            result.fold(
                onSuccess = { newId ->
                    onCreated(draft.copy(id = newId))
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not create project."
                }
            )
        }
    }

    fun createBlankProject(
        title: String,
        aspectRatio: AspectRatioOption,
        slideCount: Int,
        onCreated: (CarouselProject) -> Unit
    ) {
        if (_isCreating.value) return
        viewModelScope.launch {
            _isCreating.value = true
            val draft = TemplateCatalog.createBlankProject(title, aspectRatio, slideCount)
            val result = repository.createProject(draft)
            _isCreating.value = false
            result.fold(
                onSuccess = { newId ->
                    onCreated(draft.copy(id = newId))
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not create carousel."
                }
            )
        }
    }

    fun duplicateProject(project: CarouselProject) {
        viewModelScope.launch {
            val result = repository.duplicateProject(project)
            result.fold(
                onSuccess = { _statusMessage.value = "Duplicated \"${project.title}\"" },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not duplicate project."
                }
            )
        }
    }

    fun deleteProject(project: CarouselProject) {
        viewModelScope.launch {
            val result = repository.deleteProject(project.id)
            result.fold(
                onSuccess = { _statusMessage.value = "Deleted \"${project.title}\"" },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not delete project."
                }
            )
        }
    }
}
