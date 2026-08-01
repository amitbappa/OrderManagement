package com.thinking.orderapplication.ui.common

import com.thinking.orderapplication.BuildConfig
import java.net.URI

fun resolveImageUrl(
    value: String?,
    baseUrl: String = BuildConfig.API_BASE_URL,
): String? {
    val path = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
    if (path.startsWith("http://") || path.startsWith("https://")) return path
    return runCatching { URI(baseUrl).resolve(path).toString() }.getOrNull()
}
