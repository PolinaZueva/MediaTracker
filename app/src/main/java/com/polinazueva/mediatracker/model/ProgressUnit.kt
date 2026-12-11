package com.polinazueva.mediatracker.model

enum class ProgressUnit(
    val label: String,
    val shortLabel: String
) {
    EPISODES("Серии", "сер."),
    CHAPTERS("Главы", "гл."),
    PAGES("Страницы", "стр.")
}