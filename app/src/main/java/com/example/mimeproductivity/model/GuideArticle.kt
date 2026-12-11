package com.example.mimeproductivity.model

data class GuideArticle(
    val moduleId: String,
    val sections: List<ArticleSection>,
)

data class ArticleSection(val heading: String, val body: String)
