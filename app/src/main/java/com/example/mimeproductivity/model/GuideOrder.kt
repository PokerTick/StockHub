package com.example.mimeproductivity.model

// Modules that fit the owner's stage come first; nothing is hidden, so every guide stays reachable.
fun List<GuideModule>.recommendedFor(hasBusiness: Boolean?): List<GuideModule> {
    val first = when (hasBusiness) {
        true -> listOf(GuideCategory.FINANCE, GuideCategory.OPERATIONS, GuideCategory.SUPPLY_CHAIN)
        false -> listOf(GuideCategory.LEGAL, GuideCategory.MARKETING, GuideCategory.FINANCE)
        null -> return this
    }
    return sortedBy {
        val rank = first.indexOf(it.category)
        if (rank < 0) first.size else rank
    }
}
