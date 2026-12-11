package com.polinazueva.mediatracker.model

enum class MediaStatus(val label: String) {
    PLANNED("В планах"),
    IN_PROGRESS("В процессе"),
    COMPLETED("Завершено"),
    ON_HOLD("Отложено"),
    DROPPED("Брошено")
}