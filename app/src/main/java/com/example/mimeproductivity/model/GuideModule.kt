package com.example.mimeproductivity.model

enum class GuideCategory { LEGAL, MARKETING, FINANCE, OPERATIONS, SUPPLY_CHAIN, MANAGEMENT }

enum class GuideNote { OFFICIAL, RATING, RECOMMENDED }

data class GuideModule(
    val id: String,
    val title: String,
    val info: String,
    val category: GuideCategory,
    val note: GuideNote,
    val noteText: String,
    val progress: Int,
) {
    companion object {
        const val COMPLETE = 100
    }
}
