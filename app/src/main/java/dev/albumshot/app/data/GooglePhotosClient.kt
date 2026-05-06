package dev.albumshot.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class GooglePhotosClient(
    private val httpClient: OkHttpClient = OkHttpClient(),
) {
    suspend fun createAlbum(accessToken: String, title: String): String = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("album", JSONObject().put("title", title))
            .toString()
            .toRequestBody(JSON)

        val request = Request.Builder()
            .url("https://photoslibrary.googleapis.com/v1/albums")
            .addHeader("Authorization", "Bearer $accessToken")
            .post(payload)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw PhotosApiException("アルバム作成に失敗しました: HTTP ${response.code} $body", response.code)
            }
            JSONObject(body).getString("id")
        }
    }

    suspend fun uploadMediaBytes(accessToken: String, file: File): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://photoslibrary.googleapis.com/v1/uploads")
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/octet-stream")
            .addHeader("X-Goog-Upload-File-Name", file.name)
            .addHeader("X-Goog-Upload-Protocol", "raw")
            .post(file.asRequestBody("application/octet-stream".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw PhotosApiException("写真データの送信に失敗しました: HTTP ${response.code} $body", response.code)
            }
            body
        }
    }

    suspend fun createMediaItem(
        accessToken: String,
        albumId: String,
        uploadToken: String,
        fileName: String,
    ) = withContext(Dispatchers.IO) {
        val mediaItem = JSONObject()
            .put(
                "simpleMediaItem",
                JSONObject()
                    .put("uploadToken", uploadToken)
                    .put("fileName", fileName),
            )

        val payload = JSONObject()
            .put("albumId", albumId)
            .put("newMediaItems", JSONArray().put(mediaItem))
            .toString()
            .toRequestBody(JSON)

        val request = Request.Builder()
            .url("https://photoslibrary.googleapis.com/v1/mediaItems:batchCreate")
            .addHeader("Authorization", "Bearer $accessToken")
            .post(payload)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw PhotosApiException("Google Photos への追加に失敗しました: HTTP ${response.code} $body", response.code)
            }
            val result = JSONObject(body)
                .getJSONArray("newMediaItemResults")
                .getJSONObject(0)
            val status = result.optJSONObject("status")
            if (status != null && status.optInt("code", 0) != 0) {
                throw PhotosApiException("Google Photos への追加に失敗しました: ${status.optString("message")}", status.optInt("code"))
            }
        }
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}

class PhotosApiException(
    message: String,
    val httpCode: Int? = null,
) : Exception(message)
