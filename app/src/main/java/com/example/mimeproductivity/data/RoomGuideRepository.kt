package com.example.mimeproductivity.data

import com.example.mimeproductivity.data.db.DoneModuleEntity
import com.example.mimeproductivity.data.db.DoneTaskEntity
import com.example.mimeproductivity.data.db.GuideDao
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideProgress
import com.example.mimeproductivity.model.GuideStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

private class GuideCache {
    val doneModules = MutableStateFlow(emptySet<String>())
    val doneTasks = MutableStateFlow(emptySet<String>())
}

// TODO: sync with PATCH /guides/progress once the API is ready.
class RoomGuideRepository private constructor(
    private val dao: GuideDao,
    private val cache: GuideCache,
    private val table: CachedTable,
) : GuideRepository, Loadable by table {
    constructor(dao: GuideDao) : this(dao, GuideCache())

    private constructor(dao: GuideDao, cache: GuideCache) : this(dao, cache, CachedTable {
        cache.doneModules.value = dao.doneModules().map { it.id }.toSet()
        cache.doneTasks.value = dao.doneTasks().map { it.id }.toSet()
    })

    override val doneTasks: StateFlow<Set<String>> = cache.doneTasks.asStateFlow()

    override val steps: StateFlow<List<GuideStep>> = MutableStateFlow(DummyGuideSteps.steps).asStateFlow()

    override val modules: Flow<List<GuideModule>> = cache.doneModules.map { done ->
        DummyGuideData.modules.map {
            if (it.id in done) it.copy(progress = GuideModule.COMPLETE) else it
        }
    }

    override val progress: Flow<GuideProgress> = doneTasks.map { GuideProgress.of(steps.value, it) }

    override fun article(moduleId: String) = DummyArticleData.find(moduleId)

    override suspend fun markModuleDone(id: String) {
        table.write { dao.markModuleDone(DoneModuleEntity(id)) }
    }

    override suspend fun setTaskDone(id: String, done: Boolean) {
        table.write { if (done) dao.addTask(DoneTaskEntity(id)) else dao.removeTask(id) }
    }
}
