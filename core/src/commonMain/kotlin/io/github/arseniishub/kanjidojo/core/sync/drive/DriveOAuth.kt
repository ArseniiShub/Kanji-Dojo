package io.github.arseniishub.kanjidojo.core.sync.drive

import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.append
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import io.github.arseniishub.kanjidojo.core.NetworkClients
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract
import kotlin.random.Random
import kotlin.time.Clock

private const val CLIENT_ID =
    "61610999093-vjlu3elosc15c755s77l7gn71i6irjrg.apps.googleusercontent.com"
private const val SCOPE_ENCODED = "https%3A%2F%2Fwww.googleapis.com%2Fauth%2Fdrive.file"
private const val REDIRECT_URI =
    "com.googleusercontent.apps.61610999093-vjlu3elosc15c755s77l7gn71i6irjrg:/oauth2redirect"
private const val REDIRECT_URI_ENCODED =
    "com.googleusercontent.apps.61610999093-vjlu3elosc15c755s77l7gn71i6irjrg%3A/oauth2redirect"
private const val AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth"
private const val TOKEN_URL = "https://oauth2.googleapis.com/token"
private const val DRIVE_PING_URL =
    "https://www.googleapis.com/drive/v3/files?pageSize=1&q=name%20%3D%20%27Kanji%20Dojo%27"

private class TokenExchangeException(
    val error: String?,
    message: String
) : IllegalStateException(message)

class DriveOAuthClient(
    private val appPreferences: PreferencesContract.AppPreferences,
    private val networkClients: NetworkClients,
    private val externalUrlOpener: ExternalUrlOpener,
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError

    init {
        coroutineScope.launch {
            _connected.value = appPreferences.driveRefreshToken.get() != null
        }
    }

    suspend fun disconnect() {
        appPreferences.driveAccessToken.set(null)
        appPreferences.driveRefreshToken.set(null)
        appPreferences.driveTokenExpiryEpochSeconds.set(null)
        appPreferences.driveSyncFolderId.set(null)
        _connectionError.value = null
        _connected.value = false
    }

    fun startAuthFlow() {
        _connectionError.value = null
        val verifier = randomString(64)
        val state = randomString(24)
        coroutineScope.launch {
            appPreferences.driveOAuthVerifier.set(verifier)
            appPreferences.driveOAuthState.set(state)
            val challenge = base64UrlEncode(sha256Digest(verifier.encodeToByteArray()))
            externalUrlOpener.open(
                "$AUTH_URL?client_id=$CLIENT_ID" +
                    "&redirect_uri=$REDIRECT_URI_ENCODED" +
                    "&response_type=code" +
                    "&scope=$SCOPE_ENCODED" +
                    "&state=$state" +
                    "&code_challenge=$challenge" +
                    "&code_challenge_method=S256" +
                    "&access_type=offline" +
                    "&prompt=consent"
            )
        }
    }

    fun handleRedirect(
        code: String?,
        state: String?,
        error: String?,
        onResult: (Result<String>) -> Unit
    ) {
        coroutineScope.launch {
            val result = runCatching { exchangeAndPing(code, state, error) }
            _connectionError.value = if (error == "access_denied") {
                "Connection canceled"
            } else {
                result.exceptionOrNull()?.let { it.message ?: "Drive connect failed" }
            }
            onResult(result)
        }
    }

    suspend fun accessToken(): String? {
        val access = appPreferences.driveAccessToken.get() ?: return null
        val expiry = appPreferences.driveTokenExpiryEpochSeconds.get()
        if (expiry != null && expiry <= Clock.System.now().epochSeconds + 60) {
            val refresh = appPreferences.driveRefreshToken.get() ?: return access
            val result = runCatching {
                exchangeToken(
                    Parameters.build {
                        append("grant_type", "refresh_token")
                        append("refresh_token", refresh)
                        append("client_id", CLIENT_ID)
                    }
                )
            }
            val tokens = result.getOrNull()
            if (tokens == null) {
                val exception = result.exceptionOrNull()
                if ((exception as? TokenExchangeException)?.error == "invalid_grant") {
                    disconnect()
                    return null
                }
                throw exception!!
            }
            storeTokens(tokens)
        }
        return appPreferences.driveAccessToken.get()
    }

    private suspend fun exchangeAndPing(code: String?, state: String?, error: String?): String {
        if (error != null) throw IllegalStateException("Google returned [$error]")
        if (code == null) throw IllegalStateException("Redirect carries no code")
        val savedState = appPreferences.driveOAuthState.get()
        if (savedState == null || savedState != state) throw IllegalStateException("State mismatch")
        val verifier = appPreferences.driveOAuthVerifier.get()
            ?: throw IllegalStateException("No verifier stored")

        storeTokens(
            exchangeToken(
                Parameters.build {
                    append("grant_type", "authorization_code")
                    append("code", code)
                    append("redirect_uri", REDIRECT_URI)
                    append("client_id", CLIENT_ID)
                    append("code_verifier", verifier)
                }
            )
        )
        appPreferences.driveOAuthState.set(null)
        appPreferences.driveOAuthVerifier.set(null)

        return pingDrive()
    }

    private suspend fun pingDrive(): String {
        val token = appPreferences.driveAccessToken.get()
            ?: throw IllegalStateException("No access token stored")
        val response = networkClients.unauthenticatedClient.get(DRIVE_PING_URL) {
            header("Authorization", "Bearer $token")
        }
        if (response.status != HttpStatusCode.OK) {
            throw IllegalStateException("Drive ping failed [${response.status}]")
        }
        return "Drive reachable, HTTP 200"
    }

    private suspend fun exchangeToken(parameters: Parameters): JsonObject {
        val response = networkClients.unauthenticatedClient.post(TOKEN_URL) {
            setBody(FormDataContent(parameters))
        }
        val body = response.bodyAsText()
        if (response.status != HttpStatusCode.OK) {
            val error = runCatching {
                Json.parseToJsonElement(body).jsonObject["error"]?.jsonPrimitive?.content
            }.getOrNull()
            throw TokenExchangeException(error, "Token exchange failed [${response.status}] $body")
        }
        return Json.parseToJsonElement(body).jsonObject
    }

    private suspend fun storeTokens(json: JsonObject) {
        appPreferences.driveAccessToken.set(json["access_token"]?.jsonPrimitive?.content)
        json["refresh_token"]?.jsonPrimitive?.content?.let {
            appPreferences.driveRefreshToken.set(it)
        }
        json["expires_in"]?.jsonPrimitive?.content?.toLongOrNull()?.let { expiresIn ->
            appPreferences.driveTokenExpiryEpochSeconds.set(
                Clock.System.now().epochSeconds + expiresIn
            )
        }
        _connected.value = appPreferences.driveRefreshToken.get() != null
    }

    private fun randomString(length: Int): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
        return buildString(length) {
            repeat(length) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }

    private fun base64UrlEncode(bytes: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        val result = StringBuilder()
        var index = 0
        while (index < bytes.size) {
            val b0 = bytes[index].toInt() and 0xFF
            val b1 = if (index + 1 < bytes.size) bytes[index + 1].toInt() and 0xFF else 0
            val b2 = if (index + 2 < bytes.size) bytes[index + 2].toInt() and 0xFF else 0
            result.append(alphabet[b0 shr 2])
            result.append(alphabet[(b0 and 0x03) shl 4 or (b1 shr 4)])
            if (index + 1 < bytes.size) {
                result.append(alphabet[(b1 and 0x0F) shl 2 or (b2 shr 6)])
            }
            if (index + 2 < bytes.size) {
                result.append(alphabet[b2 and 0x3F])
            }
            index += 3
        }
        return result.toString()
    }

}