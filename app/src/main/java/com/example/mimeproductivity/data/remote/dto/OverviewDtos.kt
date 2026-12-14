package com.example.mimeproductivity.data.remote.dto

import com.google.gson.JsonElement

data class ProgressRequest(val itemType: String, val itemKey: String, val status: String)

// The PRD names these fields but not what is inside the objects and lists.
data class DashboardData(
    val greeting: JsonElement?,
    val nextGuideStep: JsonElement?,
    val lowStockCount: Int?,
    val expiringCount: Int?,
    val topProducts: JsonElement?,
    val financeSummary: JsonElement?,
)

data class AlertSummary(val lowStockItems: JsonElement?, val expiringSoonItems: JsonElement?)
