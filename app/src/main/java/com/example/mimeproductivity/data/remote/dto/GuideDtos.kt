package com.example.mimeproductivity.data.remote.dto

data class ProgressRequest(val itemType: String, val itemKey: String, val status: String)

data class GuideStepsData(val steps: List<GuideStepDto>?)

data class GuideStepDto(
    val id: String?,
    val title: String?,
    val summary: String?,
    val tasks: List<GuideTaskDto>?,
)

data class GuideTaskDto(val id: String?, val title: String?, val isCompleted: Boolean?)

data class ModulesData(val modules: List<ModuleDto>?)

data class ModuleDto(
    val id: String?,
    val title: String?,
    val info: String?,
    val category: String?,
    val note: String?,
    val noteText: String?,
    val progress: Int?,
    val sections: List<SectionDto>?,
)

data class SectionDto(val heading: String?, val body: String?)
