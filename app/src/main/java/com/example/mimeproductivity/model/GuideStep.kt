package com.example.mimeproductivity.model

data class GuideStep(
    val id: String,
    val title: String,
    val summary: String,
    val tasks: List<GuideTask>,
)

data class GuideTask(val id: String, val title: String)
