package io.github.arseniishub.kanjidojo.core.sync.drive

import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import io.github.arseniishub.kanjidojo.core.HttpResponseException
import io.github.arseniishub.kanjidojo.core.NetworkClients
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesSyncDataInfo
import kotlin.time.Clock

private const val DRIVE_API = "https://www.googleapis.com/drive/v3"
private const val DRIVE_UPLOAD_API = "https://www.googleapis.com/upload/drive/v3"
private const val FOLDER_NAME = "Kanji Dojo"
private const val FOLDER_MIME = "application/vnd.google-apps.folder"
private const val BACKUP_NAME_PREFIX = "kanji_dojo_backup"
private const val MAX_BACKUPS = 5

data class DriveBackupInfo(
    val id: String,
    val name: String,
    val dataId: String,
    val dataVersion: Long,
    val dataTimestamp: Long?
)

data class DriveDownload(
    val info: DriveBackupInfo?,
    val bytes: ByteArray
)

sealed interface DriveUploadResult {
    data class Success(val fileName: String) : DriveUploadResult
    data class Fail(val message: String) : DriveUploadResult
}

fun backupFileName(epochMillis: Long): String {
    val totalSeconds = epochMillis / 1000
    val days = Math.floorDiv(totalSeconds, 86400L)
    val secsOfDay = Math.floorMod(totalSeconds, 86400L)
    val (year, month, day) = civilFromDays(days)
    fun pad(value: Int) = value.toString().padStart(2, '0')
    return "${BACKUP_NAME_PREFIX}_${year}-${pad(month)}-${pad(day)}" +
        "_${pad((secsOfDay / 3600).toInt())}-${pad(((secsOfDay % 3600) / 60).toInt())}" +
        "-${pad((secsOfDay % 60).toInt())}Z.zip"
}

private fun civilFromDays(daysSinceEpoch: Long): Triple<Long, Int, Int> {
    val z = daysSinceEpoch + 719468
    val era = Math.floorDiv(z, 146097L)
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val y = yoe + era * 400
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    return Triple(if (m <= 2) y + 1 else y, m.toInt(), d.toInt())
}

class DriveSyncApi(
    private val appPreferences: PreferencesContract.AppPreferences,
    private val driveOAuthClient: DriveOAuthClient,
    private val networkClients: NetworkClients
) {

    suspend fun remoteInfo(): DriveBackupInfo? {
        val backup = listBackups().firstOrNull() ?: return null
        return backup.toInfoOrNull()
    }

    suspend fun download(): DriveDownload? {
        val backup = listBackups().firstOrNull() ?: return null
        val fileId = backup["id"]?.jsonPrimitive?.content ?: return null
        val token = token()
        val response = networkClients.unauthenticatedClient.get("$DRIVE_API/files/$fileId") {
            header("Authorization", "Bearer $token")
            parameter("alt", "media")
        }
        if (response.status == HttpStatusCode.NotFound) return null
        if (!response.status.isSuccess()) throw response.toException()
        return DriveDownload(
            info = backup.toInfoOrNull(),
            bytes = response.bodyAsBytes()
        )
    }

    suspend fun upload(
        bytes: ByteArray,
        info: PreferencesSyncDataInfo
    ): DriveUploadResult {
        val result = uploadOnce(bytes, info)
        val shouldRecreate = result is OnceResult.Deleted ||
            (result is OnceResult.Fail && result.statusCode == HttpStatusCode.NotFound.value)
        if (shouldRecreate) {
            appPreferences.driveSyncFolderId.set(null)
            return when (val retry = uploadOnce(bytes, info)) {
                is OnceResult.Success -> DriveUploadResult.Success(retry.fileName)
                is OnceResult.Fail -> DriveUploadResult.Fail(retry.message)
                is OnceResult.Deleted -> DriveUploadResult.Fail("Drive folder disappeared")
            }
        }
        return when (result) {
            is OnceResult.Success -> DriveUploadResult.Success(result.fileName)
            is OnceResult.Fail -> DriveUploadResult.Fail(result.message)
            is OnceResult.Deleted -> DriveUploadResult.Fail("Drive folder disappeared")
        }
    }

    private suspend fun uploadOnce(
        bytes: ByteArray,
        info: PreferencesSyncDataInfo
    ): OnceResult {
        val token = token()
        val folderId = ensureFolder()
        val fileName = backupFileName(Clock.System.now().toEpochMilliseconds())
        val properties = buildJsonObject {
            put("dataId", info.dataId)
            put("dataVersion", info.dataVersion.toString())
            info.dataTimestamp?.let { put("dataTimestamp", it.toString()) }
        }

        val sessionUrl = when (val started = startSession(token, bytes, fileName, properties, folderId)) {
            is SessionResult.Session -> started.url
            is SessionResult.Deleted -> return OnceResult.Deleted
            is SessionResult.Fail -> return OnceResult.Fail(started.statusCode, started.message)
        }

        val putResponse = networkClients.unauthenticatedClient.put(sessionUrl) {
            header("Authorization", "Bearer $token")
            header("Content-Type", "application/zip")
            setBody(bytes)
        }
        val putBody = putResponse.bodyAsTextSafe()
        if (putResponse.status == HttpStatusCode.NotFound) return OnceResult.Deleted
        if (!putResponse.status.isSuccess()) {
            return OnceResult.Fail(putResponse.status.value, putBody)
        }

        prune()
        return OnceResult.Success(fileName)
    }

    private suspend fun prune() {
        val files = listBackupFiles("files(id,name)")
        if (files.size <= MAX_BACKUPS) return
        files.drop(MAX_BACKUPS).forEach { file ->
            val id = file["id"]?.jsonPrimitive?.content ?: return@forEach
            deleteQuietly(id)
        }
    }

    private suspend fun listBackups(): List<JsonObject> =
        listBackupFiles("files(id,name,appProperties)")

    private suspend fun listBackupFiles(fields: String): List<JsonObject> {
        val folderId = ensureFolder()
        val token = token()
        val query = "name contains '$BACKUP_NAME_PREFIX' and '$folderId' in parents and trashed = false"
        val response = networkClients.unauthenticatedClient.get("$DRIVE_API/files") {
            header("Authorization", "Bearer $token")
            parameter("q", query)
            parameter("orderBy", "name desc")
            parameter("pageSize", 50)
            parameter("fields", fields)
        }
        if (!response.status.isSuccess()) throw response.toException()
        val files = Json.parseToJsonElement(response.bodyAsText()).jsonObject["files"] as? JsonArray
            ?: return emptyList()
        return files.map { it.jsonObject }
    }

    private sealed interface SessionResult {
        data class Session(val url: String) : SessionResult
        data class Fail(val statusCode: Int, val message: String) : SessionResult
        data object Deleted : SessionResult
    }

    private suspend fun startSession(
        token: String,
        bytes: ByteArray,
        fileName: String,
        properties: JsonObject,
        folderId: String
    ): SessionResult {
        val metadata = buildJsonObject {
            put("name", fileName)
            put("parents", buildJsonArray { add(kotlinx.serialization.json.JsonPrimitive(folderId)) })
            put("appProperties", properties)
        }
        val response = networkClients.unauthenticatedClient.post("$DRIVE_UPLOAD_API/files?uploadType=resumable") {
            header("Authorization", "Bearer $token")
            header("Content-Type", "application/json")
            header("X-Upload-Content-Type", "application/zip")
            header("X-Upload-Content-Length", bytes.size.toString())
            setBody(metadata.toString())
        }
        if (response.status == HttpStatusCode.NotFound) return SessionResult.Deleted
        if (!response.status.isSuccess()) {
            return SessionResult.Fail(response.status.value, response.bodyAsTextSafe())
        }
        val location = response.headers["Location"]
            ?: return SessionResult.Fail(response.status.value, "upload session has no Location header")
        return SessionResult.Session(location)
    }

    private suspend fun ensureFolder(): String {
        appPreferences.driveSyncFolderId.get()?.let { return it }
        val token = token()
        val query = "name = '$FOLDER_NAME' and mimeType = '$FOLDER_MIME' and trashed = false"
        val searchResponse = networkClients.unauthenticatedClient.get("$DRIVE_API/files") {
            header("Authorization", "Bearer $token")
            parameter("q", query)
            parameter("fields", "files(id)")
            parameter("pageSize", 1)
        }
        if (!searchResponse.status.isSuccess()) throw searchResponse.toException()
        val searched = Json.parseToJsonElement(searchResponse.bodyAsText()).jsonObject["files"] as? JsonArray
        val searchedId = searched?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
        if (searchedId != null) {
            appPreferences.driveSyncFolderId.set(searchedId)
            return searchedId
        }
        val response = networkClients.unauthenticatedClient.post("$DRIVE_API/files") {
            header("Authorization", "Bearer $token")
            header("Content-Type", "application/json")
            setBody(
                buildJsonObject {
                    put("name", FOLDER_NAME)
                    put("mimeType", FOLDER_MIME)
                }.toString()
            )
        }
        if (!response.status.isSuccess()) throw response.toException()
        val id = Json.parseToJsonElement(response.bodyAsText()).jsonObject["id"]?.jsonPrimitive?.content
            ?: throw HttpResponseException(response.status, "folder create has no id")
        appPreferences.driveSyncFolderId.set(id)
        return id
    }

    private suspend fun deleteQuietly(fileId: String) {
        val token = runCatching { token() }.getOrNull() ?: return
        try {
            networkClients.unauthenticatedClient.delete("$DRIVE_API/files/$fileId") {
                header("Authorization", "Bearer $token")
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun token(): String =
        driveOAuthClient.accessToken()
            ?: throw HttpResponseException(HttpStatusCode.Unauthorized, "No Drive token")

    private suspend fun HttpResponse.toException() =
        HttpResponseException(status, bodyAsTextSafe())

    private suspend fun HttpResponse.bodyAsTextSafe(): String =
        runCatching { bodyAsText() }.getOrDefault("")

    private fun JsonObject.toInfoOrNull(): DriveBackupInfo? {
        val id = this["id"]?.jsonPrimitive?.content ?: return null
        val name = this["name"]?.jsonPrimitive?.content ?: return null
        val properties = this["appProperties"]?.jsonObject ?: return null
        val dataId = properties["dataId"]?.jsonPrimitive?.content ?: return null
        val dataVersion = properties["dataVersion"]?.jsonPrimitive?.content?.toLongOrNull() ?: return null
        val dataTimestamp = properties["dataTimestamp"]?.jsonPrimitive?.content?.toLongOrNull()
        return DriveBackupInfo(
            id = id,
            name = name,
            dataId = dataId,
            dataVersion = dataVersion,
            dataTimestamp = dataTimestamp
        )
    }

}

private sealed interface OnceResult {
    data class Success(val fileName: String) : OnceResult
    data class Fail(val statusCode: Int, val message: String) : OnceResult
    data object Deleted : OnceResult
}