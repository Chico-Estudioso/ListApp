package com.chicoestudioso.listapp.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GuideViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GuideRepository(application)

    private val _guides = MutableStateFlow(repository.loadGuides())
    val guides: StateFlow<List<Guide>> = _guides.asStateFlow()

    fun replaceAll(guides: List<Guide>) {
        persist(guides)
    }

    private fun persist(guides: List<Guide>) {
        _guides.value = guides
        repository.saveGuides(guides)
    }
}
