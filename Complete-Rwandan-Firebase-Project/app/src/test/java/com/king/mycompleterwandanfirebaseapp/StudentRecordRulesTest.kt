package com.king.mycompleterwandanfirebaseapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StudentRecordRulesTest {
    @Test
    fun acceptsValidStudentRecord() {
        assertNull(StudentRecordRules.validationError(
            "Aline Uwase",
            " RWA-102 ",
            "+250 788 123 456"
        ))
    }

    @Test
    fun rejectsMissingOrTooShortStudentFields() {
        assertEquals(
            "Enter a name with at least 2 characters.",
            StudentRecordRules.validationError("", "RWA-102", "0788123456")
        )
        assertEquals(
            "Enter an admission number with at least 2 characters.",
            StudentRecordRules.validationError("Aline", " ", "0788123456")
        )
        assertEquals(
            "Enter a valid phone number with 10 to 15 digits.",
            StudentRecordRules.validationError("Aline", "RWA-102", "07881234")
        )
    }

    @Test
    fun comparesAdmissionNumbersWithoutCaseOrWhitespaceDifferences() {
        assertEquals(
            StudentRecordRules.normalizeAdmissionNumber(" rwa-102 "),
            StudentRecordRules.normalizeAdmissionNumber("RWA-102")
        )
    }

    @Test
    fun validatesEmailAddressShape() {
        assertNull(StudentRecordRules.emailValidationError("admin@school.rw"))
        assertEquals(
            "Enter a valid email address.",
            StudentRecordRules.emailValidationError("not-an-email")
        )
    }
}
