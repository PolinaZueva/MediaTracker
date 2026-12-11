package com.polinazueva.mediatracker.model

val sampleCategories = listOf(
    Category(1, "Манга"),
    Category(2, "Аниме"),
    Category(3, "Фильмы"),
    Category(4, "Сериалы")
)

val sampleMediaItems = listOf(
    MediaItem(
        id = 1,
        title = "Дорохедоро",
        categoryId = 1,
        status = MediaStatus.IN_PROGRESS,
        progressUnit = ProgressUnit.CHAPTERS,
        currentProgress = 50,
        totalProgress = 167
    ),
    MediaItem(
        id = 2,
        title = "Монолог фармацевта",
        categoryId = 2,
        status = MediaStatus.IN_PROGRESS,
        progressUnit = ProgressUnit.EPISODES,
        currentProgress = 16,
        totalProgress = 24
    ),
    MediaItem(
        id = 3,
        title = "Интерстеллар",
        categoryId = 3,
        status = MediaStatus.COMPLETED
    ),
    MediaItem(
        id = 4,
        title = "Сверхъственное",
        categoryId = 4,
        status = MediaStatus.IN_PROGRESS,
        progressUnit = ProgressUnit.EPISODES,
        currentProgress = 16,
        totalProgress = 14*22
    )

)