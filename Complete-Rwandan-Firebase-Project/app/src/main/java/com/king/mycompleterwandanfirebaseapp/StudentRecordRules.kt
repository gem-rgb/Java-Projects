package com.king.mycompleterwandanfirebaseapp

internal object StudentRecordRules {
    fun validationError(name: String, admissionNumber: String, phone: String): String? {
        if (name.trim().length < 2) {
            return "Enter a name with at least 2 characters."
        }
        if (name.trim().length > 80) {
            return "Names must be 80 characters or fewer."
        }
        if (admissionNumber.trim().length < 2) {
            return "Enter an admission number with at least 2 characters."
        }
        if (admissionNumber.trim().length > 30) {
            return "Admission numbers must be 30 characters or fewer."
        }
        val normalizedPhone = phone.trim()
        val digits = normalizedPhone.count(Char::isDigit)
        if (!normalizedPhone.matches(Regex("^\\+?[0-9 ()-]+$")) || digits !in 10..15) {
            return "Enter a valid phone number with 10 to 15 digits."
        }
        return null
    }

    fun normalizeAdmissionNumber(value: String): String =
        value.trim().lowercase(java.util.Locale.ROOT)

    fun emailValidationError(email: String): String? =
        if (EMAIL_PATTERN.matches(email.trim())) {
            null
        } else {
            "Enter a valid email address."
        }

    private val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
}
