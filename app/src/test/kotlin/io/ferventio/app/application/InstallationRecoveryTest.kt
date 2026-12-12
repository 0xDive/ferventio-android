package io.ferventio.app.application

import io.ferventio.app.network.FerventioBackendException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

class InstallationRecoveryTest {
    private val conflict = FerventioBackendException(409, "installation_binding_conflict")

    @Test
    fun successfulStartKeepsTheOriginalInstallation() = runBlocking {
        val result = startWithInstallationRecovery("old", { _, _ -> error("unexpected replacement") }) { it }
        assertEquals("old", result)
    }

    @Test
    fun restoredInstallationGetsOneNewIdBeforeOpeningTheBrowser() = runBlocking {
        val attempts = mutableListOf<String>()
        val saved = mutableListOf<Pair<String, String>>()
        val result = startWithInstallationRecovery("old", { old, new -> saved += old to new }) { id ->
            attempts += id
            if (id == "old") throw conflict
            assertEquals(0, saved.size)
            id
        }
        assertNotEquals("old", result)
        assertEquals(listOf("old", result), attempts)
        assertEquals(listOf("old" to result), saved)
    }

    @Test
    fun retryIsBoundedAndOtherFailuresNeverRotate() = runBlocking {
        for (error in listOf(conflict, FerventioBackendException(409, "other"), FerventioBackendException(500, "error"))) {
            var attempts = 0
            val result = runCatching {
                startWithInstallationRecovery<Unit>("old", { _, _ -> error("unexpected replacement") }) {
                    attempts++
                    throw error
                }
            }
            assertSame(error, result.exceptionOrNull())
            assertEquals(if (error === conflict) 2 else 1, attempts)
        }
    }
}
