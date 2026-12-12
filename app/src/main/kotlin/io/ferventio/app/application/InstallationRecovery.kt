package io.ferventio.app.application

import io.ferventio.app.network.FerventioBackendException
import java.util.UUID

// A restored installation ID can outlive its Keystore key. Never reuse a previous
// session or callback. Start a new browser login and persist the ID only on success.
internal suspend fun <T> startWithInstallationRecovery(
    installationId: String,
    saveReplacement: (String, String) -> Unit,
    start: suspend (String) -> T,
): T {
    try {
        return start(installationId)
    } catch (error: FerventioBackendException) {
        if (error.statusCode != 409 || error.backendMessage != "installation_binding_conflict") throw error
    }
    val replacement = UUID.randomUUID().toString()
    val result = start(replacement)
    saveReplacement(installationId, replacement)
    return result
}
