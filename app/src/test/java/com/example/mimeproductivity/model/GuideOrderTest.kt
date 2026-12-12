package com.example.mimeproductivity.model

import org.junit.Assert.assertEquals
import org.junit.Test

class GuideOrderTest {
    private val modules = listOf(GuideCategory.MANAGEMENT, GuideCategory.MARKETING, GuideCategory.FINANCE, GuideCategory.LEGAL)
        .map { GuideModule(it.name, it.name, "", it, GuideNote.OFFICIAL, "", 0) }

    private fun order(running: Boolean?) = modules.recommendedFor(running).map { it.category }

    @Test
    fun newBusiness_startsWithLegal() {
        assertEquals(
            listOf(GuideCategory.LEGAL, GuideCategory.MARKETING, GuideCategory.FINANCE, GuideCategory.MANAGEMENT),
            order(false),
        )
    }

    @Test
    fun runningBusiness_startsWithFinance_andNoAnswerKeepsTheOrder() {
        assertEquals(GuideCategory.FINANCE, order(true).first())
        assertEquals(modules.map { it.category }, order(null))
    }
}
