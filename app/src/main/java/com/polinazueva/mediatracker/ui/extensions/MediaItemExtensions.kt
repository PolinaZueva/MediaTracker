package com.polinazueva.mediatracker.ui.extensions

import com.polinazueva.mediatracker.model.MediaItem

fun MediaItem.formatProgress(): String? {
    val unit = progressUnit ?: return null
    val current = currentProgress ?: return null

    return if (totalProgress != null) {
        "$current / $totalProgress ${unit.shortLabel}"
    } else {
        "$current ${unit.shortLabel}"
    }
}