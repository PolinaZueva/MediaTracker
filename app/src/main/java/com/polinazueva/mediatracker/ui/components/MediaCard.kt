package com.polinazueva.mediatracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.polinazueva.mediatracker.ui.theme.Cover
import java.io.File

@Composable
fun MediaCard(
    title: String,
    category: String,
    status: String,
    progress: String?,
    modifier: Modifier = Modifier,
    coverPath: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(start = 8.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SavedMediaCover(
            coverPath = coverPath,
            cornerRadius = 8.dp,
            labelSize = 10.sp,
            modifier = Modifier.size(60.dp, 90.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = category,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = status,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
            if (progress != null) {
                Text(
                    text = progress,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SavedMediaCover(
    coverPath: String?,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    labelSize: TextUnit = 12.sp
) {
    var failed by remember(coverPath) { mutableStateOf(false) }

    Box(
        modifier = modifier.clip(RoundedCornerShape(cornerRadius)).background(Cover),
        contentAlignment = Alignment.Center
    ) {
        if (coverPath == null || failed) {
            Text("Обложка", fontSize = labelSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            AsyncImage(
                model = File(coverPath),
                contentDescription = "Обложка произведения",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                onError = { failed = true }
            )
        }
    }
}