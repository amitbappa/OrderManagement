package com.thinking.orderapplication.ui.auth

private val EMAIL_PATTERN =
    Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

internal fun validateEmail(email: String): String? = when {
    email.isBlank() -> "Email is required"
    !EMAIL_PATTERN.matches(email.trim()) -> "Enter a valid email address"
    else -> null
}
