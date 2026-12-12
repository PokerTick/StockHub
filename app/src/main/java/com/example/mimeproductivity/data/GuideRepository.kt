package com.example.mimeproductivity.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import com.example.mimeproductivity.model.GuideArticle
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideProgress
import com.example.mimeproductivity.model.GuideStep

interface GuideRepository : Loadable {
    val modules: Flow<List<GuideModule>>
    val steps: StateFlow<List<GuideStep>>
    val doneTasks: StateFlow<Set<String>>
    val progress: Flow<GuideProgress>

    fun article(moduleId: String): GuideArticle?

    suspend fun markModuleDone(id: String)
    suspend fun setTaskDone(id: String, done: Boolean)
}
