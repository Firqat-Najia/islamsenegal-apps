package com.islamsenegal.data.models

import kotlinx.serialization.Serializable

// Written fatawa from /api/fatawas/: only the fields the screens use; the decoder ignores the rest.

@Serializable
data class WrittenFatwaThemeRef(
    val name: String,
    val slug: String,
)

@Serializable
data class WrittenFatwaThemeCard(
    val name: String,
    val slug: String,
    val iconUrl: String? = null,
    val questionsCount: Int,
)

@Serializable
data class WrittenFatwaSummary(
    val id: Int,
    val title: String,
    val theme: WrittenFatwaThemeRef,
)

@Serializable
data class WrittenFatawaHome(
    val themes: List<WrittenFatwaThemeCard>,
    val recentQuestions: List<WrittenFatwaSummary>,
)

@Serializable
data class WrittenFatwaThemeDetail(
    val theme: WrittenFatwaThemeCard,
    val childThemes: List<WrittenFatwaThemeCard>,
)

@Serializable
data class WrittenFatwa(
    val id: Int,
    val title: String,
    val question: String,
    val answer: String,
    val reference: String? = null,
    val theme: WrittenFatwaThemeRef,
    val related: List<WrittenFatwaSummary> = emptyList(),
)
