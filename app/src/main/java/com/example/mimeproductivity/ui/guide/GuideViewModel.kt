package com.example.mimeproductivity.ui.guide

import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyGuideData
import com.example.mimeproductivity.model.GuideModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GuideViewModel : ViewModel() {
    private val _modules = MutableStateFlow(DummyGuideData.modules)
    val modules: StateFlow<List<GuideModule>> = _modules.asStateFlow()
}
