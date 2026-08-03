package com.starin.qin.deux.nativeapp.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONArray
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiClient(
    private val baseUrl: HttpUrl,
    private val cookieJar: PersistentCookieJar,
) {
    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar as CookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun get(path: String): JSONObject = request("GET", path)

    suspend fun getArray(path: String): JSONArray = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(resolve(path)).get().build()
        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw ApiException(response.code, message?.takeIf { it.isNotBlank() } ?: "请求失败")
                }
                JSONArray(body)
            }
        } catch (error: ApiException) {
            throw error
        } catch (error: IOException) {
            throw ApiException(null, "暂时无法连接服务器，请检查网络后重试", error)
        }
    }

    suspend fun post(path: String, body: JSONObject, csrfToken: String): JSONObject {
        return request("POST", path, body, csrfToken)
    }

    suspend fun put(path: String, body: JSONObject, csrfToken: String): JSONObject =
        request("PUT", path, body, csrfToken)

    suspend fun delete(path: String, csrfToken: String): JSONObject =
        request("DELETE", path, JSONObject(), csrfToken)

    suspend fun multipart(
        path: String,
        fields: Map<String, String>,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
        csrfToken: String,
    ): JSONObject {
        val multipart = MultipartBody.Builder().setType(MultipartBody.FORM).apply {
            fields.forEach { (name, value) -> addFormDataPart(name, value) }
            addFormDataPart(
                "photo",
                fileName,
                fileBytes.toRequestBody(mimeType.toMediaType()),
            )
        }.build()
        val request = Request.Builder()
            .url(resolve(path))
            .header("X-CSRF-Token", csrfToken)
            .post(multipart)
            .build()
        return execute(request)
    }

    suspend fun getBytes(path: String): ByteArray = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(resolve(path)).get().build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw ApiException(response.code, "照片加载失败")
                response.body?.bytes() ?: throw ApiException(response.code, "照片内容为空")
            }
        } catch (error: ApiException) {
            throw error
        } catch (error: IOException) {
            throw ApiException(null, "暂时无法连接服务器，请检查网络后重试", error)
        }
    }

    fun clearSession() = cookieJar.clear()

    private suspend fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        csrfToken: String = "",
    ): JSONObject {
        val requestBody: RequestBody? = body?.toString()?.toRequestBody(JSON_MEDIA_TYPE)
        val builder = Request.Builder().url(resolve(path))
        if (csrfToken.isNotBlank()) builder.header("X-CSRF-Token", csrfToken)
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post(requestBody ?: EMPTY_BODY)
            "PUT" -> builder.put(requestBody ?: EMPTY_BODY)
            "DELETE" -> builder.delete(requestBody)
            else -> error("Unsupported HTTP method: $method")
        }
        return execute(builder.build())
    }

    private fun resolve(path: String): HttpUrl =
        baseUrl.resolve(path) ?: error("Invalid API path: $path")

    private suspend fun execute(request: Request): JSONObject = withContext(Dispatchers.IO) {
        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(body) }.getOrElse { JSONObject() }
                if (!response.isSuccessful) {
                    throw ApiException(
                        response.code,
                        json.optString("error", "连接失败，请稍后重试"),
                    )
                }
                json
            }
        } catch (error: ApiException) {
            throw error
        } catch (error: IOException) {
            throw ApiException(null, "暂时无法连接服务器，请检查网络后重试", error)
        }
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val EMPTY_BODY = ByteArray(0).toRequestBody(JSON_MEDIA_TYPE)
    }
}

class ApiException(
    val statusCode: Int?,
    override val message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
