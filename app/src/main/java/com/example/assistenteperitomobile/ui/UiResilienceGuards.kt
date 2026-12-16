package com.example.assistenteperitomobile.ui

import androidx.compose.runtime.Immutable
import java.net.URI
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe idempotency and double-tap guard for UI mutations and network/disk tasks.
 */
class SubmitIdempotencyGuard(
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val inFlightKeys = ConcurrentHashMap.newKeySet<String>()
    private val recentTimestamps = ConcurrentHashMap<String, Long>()

    fun tryAcquire(key: String): Boolean = inFlightKeys.add(key)

    fun release(key: String) {
        inFlightKeys.remove(key)
    }

    fun tryAcquireWithCooldown(key: String, cooldownMs: Long = 600L): Boolean {
        val now = clockMs()
        var accepted = false
        recentTimestamps.compute(key) { _, prev ->
            if (prev == null || (now - prev) >= cooldownMs) {
                accepted = true
                now
            } else {
                prev
            }
        }
        return accepted
    }
}

@Immutable
data class FascicoloFormErrors(
    val codiceError: String? = null,
    val titoloError: String? = null,
    val clienteError: String? = null
) {
    val hasErrors: Boolean get() = codiceError != null || titoloError != null || clienteError != null
}

@Immutable
data class RescheduleFormErrors(
    val titleError: String? = null,
    val dateError: String? = null,
    val timeError: String? = null,
    val normalizedStartIso: String? = null
) {
    val hasErrors: Boolean get() = titleError != null || dateError != null || timeError != null
}

@Immutable
data class CategoryFormErrors(
    val nameError: String? = null
) {
    val hasErrors: Boolean get() = nameError != null
}

object UiFormValidators {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val isoDateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

    fun validateOtaManifestUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return "Inserisci l’URL del manifest OTA"
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) {
            return "L’URL non può contenere spazi o caratteri di controllo"
        }
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return "URL non valido"
        val scheme = uri.scheme?.lowercase() ?: ""
        val host = uri.host?.lowercase() ?: ""
        if (host.isBlank()) return "Host mancante nell’URL"
        val isLocalCleartext = scheme == "http" && (host == "localhost" || host == "127.0.0.1")
        if (scheme != "https" && !isLocalCleartext) {
            return "Richiesto protocollo HTTPS sicuro"
        }
        return null
    }

    fun validateFascicoloForm(
        codice: String,
        titolo: String,
        cliente: String
    ): FascicoloFormErrors {
        val codiceErr = if (codice.trim().isEmpty()) "Codice pratica obbligatorio" else null
        val titoloErr = if (titolo.trim().isEmpty()) "Titolo / Oggetto obbligatorio" else null
        val clienteErr = if (cliente.trim().isEmpty()) "Cliente o Tribunale obbligatorio" else null
        return FascicoloFormErrors(
            codiceError = codiceErr,
            titoloError = titoloErr,
            clienteError = clienteErr
        )
    }

    fun validateRescheduleForm(
        title: String,
        dateInput: String,
        timeInput: String
    ): RescheduleFormErrors {
        val cleanTitle = title.trim()
        val cleanDate = dateInput.trim()
        val cleanTime = timeInput.trim()

        val titleErr = if (cleanTitle.isEmpty()) "Titolo impegno obbligatorio" else null
        val parsedDate = runCatching { LocalDate.parse(cleanDate, dateFormatter) }.getOrNull()
        val dateErr = if (parsedDate == null) "Formato data richiesto: YYYY-MM-DD" else null
        val parsedTime = runCatching { LocalTime.parse(cleanTime, timeFormatter) }.getOrNull()
        val timeErr = if (parsedTime == null) "Formato ora richiesto: HH:mm" else null

        val normalized = if (parsedDate != null && parsedTime != null) {
            parsedDate.atTime(parsedTime).format(isoDateTimeFormatter)
        } else {
            null
        }
        return RescheduleFormErrors(
            titleError = titleErr,
            dateError = dateErr,
            timeError = timeErr,
            normalizedStartIso = normalized
        )
    }

    fun validateCategoryForm(name: String): CategoryFormErrors {
        val nameErr = if (name.trim().isEmpty()) "Nome categoria obbligatorio" else null
        return CategoryFormErrors(nameError = nameErr)
    }
}
