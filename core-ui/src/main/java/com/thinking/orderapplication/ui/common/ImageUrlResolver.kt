package com.thinking.orderapplication.ui.common

import java.net.URI

fun resolveImageUrl(
    value: String?,
    baseUrl: String,
): String? {
    val path = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
    if (path.startsWith("http://") || path.startsWith("https://")) return path
    return runCatching { URI(baseUrl).resolve(path).toString() }.getOrNull()
}
