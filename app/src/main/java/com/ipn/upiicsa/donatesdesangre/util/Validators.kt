package com.ipn.upiicsa.donatesdesangre.util

data class PasswordValidationResult(
    val hasMinLength: Boolean,
    val hasLowercase: Boolean,
    val hasUppercase: Boolean,
    val hasNumber: Boolean,
    val hasSpecialChar: Boolean
) {
    val isValid: Boolean
        get() = hasMinLength && hasLowercase && hasUppercase && hasNumber && hasSpecialChar
}

object Validators {
    private val EMAIL_REGEX = Regex("^[a-z0-9.]+@[a-z0-9.]+\\.[a-z]{2,}$")
    private val NAME_REGEX = Regex("^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+$")
    private val PHONE_REGEX = Regex("^\\d{10}$")
    private val SAFE_SPECIAL_REGEX = Regex("[!@#\$%^&*()_+=\\-\\[\\]{}:,.?<>|~]")

    fun sanitizeAndValidateEmail(rawEmail: String): Pair<String, Boolean> {
        val clean = rawEmail.trim().lowercase()
        val atCount = clean.count { it == '@' }
        val isValid = atCount == 1 && !clean.contains(" ") && EMAIL_REGEX.matches(clean)
        return Pair(clean, isValid)
    }

    fun validatePassword(password: String): PasswordValidationResult {
        val forbiddenChars = listOf("'", "\"", ";", "\\", "--")
        val hasForbidden = forbiddenChars.any { password.contains(it) }
        return PasswordValidationResult(
            hasMinLength = password.length >= 8,
            hasLowercase = password.any { it.isLowerCase() },
            hasUppercase = password.any { it.isUpperCase() },
            hasNumber = password.any { it.isDigit() },
            hasSpecialChar = !hasForbidden && SAFE_SPECIAL_REGEX.containsMatchIn(password)
        )
    }

    fun isValidName(name: String): Boolean {
        val trimmed = name.trim()
        return trimmed.isNotEmpty() && NAME_REGEX.matches(trimmed)
    }

    fun isValidPhone(phone: String): Boolean = PHONE_REGEX.matches(phone.trim())
}