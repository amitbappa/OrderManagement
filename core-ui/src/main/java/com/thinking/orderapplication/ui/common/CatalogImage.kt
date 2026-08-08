package com.thinking.orderapplication.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent

@Composable
fun CatalogImage(
    imageUrl: String?,
    baseUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val resolved = resolveImageUrl(imageUrl, baseUrl)
    if (resolved == null) {
        ImageFallback(modifier)
        return
    }
    SubcomposeAsyncImage(
        model = resolved,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        loading = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        },
        success = { SubcomposeAsyncImageContent() },
        error = { ImageFallback(Modifier.fillMaxSize()) },
    )
}

@Composable
private fun ImageFallback(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Text("No image", style = MaterialTheme.typography.labelMedium)
    }
}
