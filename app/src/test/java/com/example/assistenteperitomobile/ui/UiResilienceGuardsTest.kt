package com.example.assistenteperitomobile.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiResilienceGuardsTest {

    @Test
    fun testIdempotencyGuardPreventsDoubleSubmitUntilReleased() {
        val guard = SubmitIdempotencyGuard()

        assertTrue("First acquire must succeed", guard.tryAcquire("create_fascicolo"))
        assertFalse("Second concurrent acquire with same key must be rejected", guard.tryAcquire("create_fascicolo"))
        assertTrue("Distinct operation key must succeed", guard.tryAcquire("check_updates"))

        guard.release("create_fascicolo")
        assertTrue("Acquire after release must succeed", guard.tryAcquire("create_fascicolo"))
    }

    @Test
    fun testIdempotencyGuardCooldownRejectsRapidDuplicateMessageTap() {
        var fakeNow = 1_000L
        val guard = SubmitIdempotencyGuard(clockMs = { fakeNow })

        assertTrue(guard.tryAcquireWithCooldown("send:/oggi", cooldownMs = 600L))
        fakeNow = 1_250L
        assertFalse("Rapid duplicate tap within cooldown must be ignored", guard.tryAcquireWithCooldown("send:/oggi", cooldownMs = 600L))
        fakeNow = 1_700L
        assertTrue("Tap after cooldown window must succeed", guard.tryAcquireWithCooldown("send:/oggi", cooldownMs = 600L))
    }

    @Test
    fun testValidateOtaManifestUrlEnforcesHttpsExceptLocalhost() {
        assertNull(UiFormValidators.validateOtaManifestUrl("https://raw.githubusercontent.com/ManuRoma02/repo/main/ota.json"))
        assertNull(UiFormValidators.validateOtaManifestUrl("http://localhost:8080/ota.json"))
        assertNull(UiFormValidators.validateOtaManifestUrl("http://127.0.0.1:8080/ota.json"))

        assertNotNull("Blank URL must fail", UiFormValidators.validateOtaManifestUrl("   "))
        assertNotNull("Cleartext non-local HTTP must fail", UiFormValidators.validateOtaManifestUrl("http://example.com/ota.json"))
        assertNotNull("Malformed URL must fail", UiFormValidators.validateOtaManifestUrl("not-a-url"))
    }

    @Test
    fun testValidateFascicoloFormChecksRequiredFields() {
        val invalid = UiFormValidators.validateFascicoloForm(codice = "", titolo = "  ", cliente = "")
        assertNotNull(invalid.codiceError)
        assertNotNull(invalid.titoloError)
        assertNotNull(invalid.clienteError)
        assertTrue(invalid.hasErrors)

        val valid = UiFormValidators.validateFascicoloForm(codice = "PRAT-102", titolo = "Perizia Tetto", cliente = "Rossi")
        assertNull(valid.codiceError)
        assertNull(valid.titoloError)
        assertNull(valid.clienteError)
        assertFalse(valid.hasErrors)
    }

    @Test
    fun testValidateRescheduleFormRejectsInvalidDateAndTime() {
        val invalid = UiFormValidators.validateRescheduleForm(
            title = "",
            dateInput = "2026-99-99",
            timeInput = "25:61"
        )
        assertNotNull(invalid.titleError)
        assertNotNull(invalid.dateError)
        assertNotNull(invalid.timeError)
        assertTrue(invalid.hasErrors)

        val valid = UiFormValidators.validateRescheduleForm(
            title = "Sopralluogo Tribunale",
            dateInput = "2026-12-20",
            timeInput = "09:30"
        )
        assertFalse(valid.hasErrors)
        assertEquals("2026-12-20T09:30:00", valid.normalizedStartIso)
    }

    @Test
    fun testValidateCategoryFormRejectsEmptyName() {
        val invalid = UiFormValidators.validateCategoryForm(name = "   ")
        assertNotNull(invalid.nameError)
        assertTrue(invalid.hasErrors)

        val valid = UiFormValidators.validateCategoryForm(name = "Sanatoria Edilizia")
        assertNull(valid.nameError)
        assertFalse(valid.hasErrors)
    }
}
