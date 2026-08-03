package com.starin.qin.deux.nativeapp.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.content.SharedPreferences
import androidx.core.content.edit
import com.starin.qin.deux.nativeapp.network.ApiClient
import com.starin.qin.deux.nativeapp.network.ApiException
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class SessionState(val authenticated: Boolean, val csrfToken: String)

class SessionRepository(
    private val apiClient: ApiClient,
    private val contentResolver: ContentResolver,
    private val preferences: SharedPreferences,
) {
    private var csrfToken: String = ""

    fun savedMemberId(): Int? = preferences.getInt("current_member_id", 0).takeIf { it > 0 }

    fun saveMemberId(memberId: Int) {
        preferences.edit { putInt("current_member_id", memberId) }
    }

    suspend fun restoreSession(): SessionState {
        val json = apiClient.get("api/auth/session")
        csrfToken = json.optString("csrf_token")
        return SessionState(json.optBoolean("authenticated"), csrfToken)
    }

    suspend fun login(password: String): SessionState {
        ensureCsrf()
        val json = apiClient.post(
            "api/auth/login",
            JSONObject().put("password", password),
            csrfToken,
        )
        csrfToken = json.getString("csrf_token")
        return SessionState(true, csrfToken)
    }

    suspend fun logout() {
        try {
            if (csrfToken.isNotBlank()) apiClient.post("api/auth/logout", JSONObject(), csrfToken)
        } finally {
            apiClient.clearSession()
            csrfToken = ""
        }
    }

    suspend fun loadMobileConfig(): MobileConfig {
        val json = apiClient.get("api/mobile/config")
        val upload = json.getJSONObject("upload")
        return MobileConfig(
            apiVersion = json.getInt("api_version"),
            serverDate = json.getString("server_date"),
            mealTypes = json.getJSONArray("meal_types").strings(),
            maxUploadBytes = upload.getLong("max_bytes"),
            uploadMimeTypes = upload.getJSONArray("mime_types").strings().toSet(),
        )
    }

    suspend fun loadBootstrap(date: String): AppBootstrap =
        apiClient.get("api/app/bootstrap?date=${encode(date)}").toBootstrap()

    suspend fun loadRecommendations(memberId: Int): List<Recommendation> =
        apiClient.getArray("api/recommendations?count=3&member_id=$memberId").objects {
            Recommendation(
                id = it.getInt("id"),
                name = it.getString("name"),
                category = it.getString("category"),
                description = it.optString("description"),
                favoriteCount = it.optInt("favorite_count"),
                recentlyEaten = it.optBoolean("recently_eaten"),
            )
        }

    suspend fun saveOrder(draft: OrderDraft, editingOrderId: Int? = null): MealOrder {
        ensureCsrf()
        val items = JSONArray().apply {
            draft.items.forEach { item ->
                put(JSONObject().apply {
                    if (item.menuItemId != null) put("menu_item_id", item.menuItemId)
                    else {
                        put("custom_name", item.name)
                        put("category", item.category)
                    }
                    put("quantity", item.quantity)
                })
            }
        }
        val body = JSONObject()
            .put("member_id", draft.memberId)
            .put("meal_type", draft.mealType)
            .put("order_date", draft.orderDate)
            .put("note", draft.note)
            .put("items", items)
        val json = if (editingOrderId == null) {
            apiClient.post("api/orders", body, csrfToken)
        } else {
            apiClient.put("api/orders/$editingOrderId", body, csrfToken)
        }
        return json.getJSONObject("order").toOrder().let { order ->
            if (order.memberId != 0) order else order.copy(memberId = draft.memberId)
        }
    }

    suspend fun deleteOrder(orderId: Int) {
        ensureCsrf()
        apiClient.post("api/orders/$orderId/delete", JSONObject(), csrfToken)
    }

    suspend fun cloneOrder(orderId: Int, targetDate: String, mealType: String? = null) {
        ensureCsrf()
        val body = JSONObject().put("target_date", targetDate)
        if (mealType != null) body.put("meal_type", mealType)
        apiClient.post("api/orders/$orderId/clone", body, csrfToken)
    }

    suspend fun setFavorite(memberId: Int, menuItemId: Int, favorite: Boolean) {
        ensureCsrf()
        apiClient.post(
            "api/favorites",
            JSONObject().put("member_id", memberId).put("menu_item_id", menuItemId).put("favorite", favorite),
            csrfToken,
        )
    }

    suspend fun toggleConfirmation(
        plan: MealPlan?,
        date: String,
        mealType: String,
        memberId: Int,
    ): MealPlan {
        ensureCsrf()
        val json = if (plan == null) {
            apiClient.post(
                "api/plans",
                JSONObject().put("date", date).put("meal_type", mealType).put("created_by_id", memberId),
                csrfToken,
            )
        } else {
            apiClient.post(
                "api/plans/${plan.id}/confirm",
                JSONObject()
                    .put("member_id", memberId)
                    .put("confirmed", memberId !in plan.confirmedMemberIds),
                csrfToken,
            )
        }
        return json.getJSONObject("plan").toPlan()
    }

    suspend fun sendNotification(date: String, mealType: String): String {
        ensureCsrf()
        return apiClient.post(
            "api/notify",
            JSONObject().put("date", date).put("meal_type", mealType),
            csrfToken,
        ).optString("message", "通知已发送")
    }

    suspend fun loadHistory(month: String, memberId: Int?): List<MealOrder> {
        val memberQuery = memberId?.let { "&member_id=$it" }.orEmpty()
        return apiClient.getArray("api/orders/history?month=${encode(month)}$memberQuery")
            .objects { it.toOrder() }
    }

    suspend fun loadMemories(month: String): List<MealMemory> =
        apiClient.getArray("api/memories?month=${encode(month)}").objects { it.toMemory() }

    suspend fun uploadMemory(
        uri: Uri,
        date: String,
        mealType: String,
        caption: String,
        memberId: Int,
        config: MobileConfig,
    ): MealMemory {
        ensureCsrf()
        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw ApiException(null, "无法读取所选照片")
        if (bytes.size > config.maxUploadBytes) {
            throw ApiException(null, "照片不能超过 ${config.maxUploadBytes / 1024 / 1024} MB")
        }
        val mimeType = contentResolver.getType(uri) ?: inferMimeType(uri)
        if (mimeType !in config.uploadMimeTypes) {
            throw ApiException(null, "照片仅支持 JPG、PNG 或 WebP 格式")
        }
        val json = apiClient.multipart(
            path = "api/memories",
            fields = mapOf(
                "date" to date,
                "meal_type" to mealType,
                "caption" to caption,
                "created_by_id" to memberId.toString(),
            ),
            fileName = displayName(uri),
            mimeType = mimeType,
            fileBytes = bytes,
            csrfToken = csrfToken,
        )
        return json.getJSONObject("memory").toMemory()
    }

    suspend fun deleteMemory(memoryId: Int) {
        ensureCsrf()
        apiClient.delete("api/memories/$memoryId", csrfToken)
    }

    suspend fun loadMemoryPhoto(path: String): ByteArray = apiClient.getBytes(path.trimStart('/'))

    suspend fun loadRecap(month: String): MonthlyRecap {
        val json = apiClient.get("api/recap?month=${encode(month)}")
        return MonthlyRecap(
            month = json.getString("month"),
            mealDays = json.getInt("meal_days"),
            orderCount = json.getInt("order_count"),
            memoryCount = json.getInt("memory_count"),
            sharedFavoriteCount = json.getInt("shared_favorite_count"),
            topItems = json.getJSONArray("top_items").objects {
                RecapItem(it.getString("name"), it.getInt("quantity"))
            },
            coverPhotoUrl = json.optString("cover_photo_url").takeIf { it.isNotBlank() && it != "null" },
        )
    }

    suspend fun loadSettingsStatus(): SettingsStatus {
        val json = apiClient.get("api/settings/status")
        return SettingsStatus(
            wechatConfigured = json.optBoolean("wechat_configured"),
            httpsCookie = json.optBoolean("https_cookie"),
            uploadLimitMb = json.optInt("upload_limit_mb", 8),
        )
    }

    suspend fun loadTails(): List<CustomTail> =
        apiClient.getArray("api/tails").objects {
            CustomTail(it.getInt("id"), it.getString("content"), it.optBoolean("enabled", true))
        }

    suspend fun addMember(name: String): Member {
        ensureCsrf()
        return apiClient.post(
            "api/members",
            JSONObject().put("name", name).put("notify", true),
            csrfToken,
        ).getJSONObject("member").toMember()
    }

    suspend fun updateMember(member: Member): Member {
        ensureCsrf()
        return apiClient.put(
            "api/members/${member.id}",
            JSONObject()
                .put("name", member.name)
                .put("wechat_open_id", member.wechatOpenId)
                .put("notify", member.notify)
                .put("active", member.active),
            csrfToken,
        ).getJSONObject("member").toMember()
    }

    suspend fun addMenuDish(name: String, category: String): MenuDish {
        ensureCsrf()
        return apiClient.post(
            "api/menu",
            JSONObject().put("name", name).put("category", category),
            csrfToken,
        ).getJSONObject("item").toMenuDish()
    }

    suspend fun updateMenuDish(dish: MenuDish): MenuDish {
        ensureCsrf()
        return apiClient.put(
            "api/menu/${dish.id}",
            JSONObject()
                .put("name", dish.name)
                .put("category", dish.category)
                .put("description", dish.description)
                .put("available", dish.available),
            csrfToken,
        ).getJSONObject("item").toMenuDish()
    }

    suspend fun addTail(content: String): CustomTail {
        ensureCsrf()
        val json = apiClient.post("api/tails", JSONObject().put("content", content), csrfToken)
        return json.getJSONObject("tail").let {
            CustomTail(it.getInt("id"), it.getString("content"), it.optBoolean("enabled", true))
        }
    }

    suspend fun updateTail(tail: CustomTail): CustomTail {
        ensureCsrf()
        val json = apiClient.put(
            "api/tails/${tail.id}",
            JSONObject().put("content", tail.content).put("enabled", tail.enabled),
            csrfToken,
        )
        return json.getJSONObject("tail").let {
            CustomTail(it.getInt("id"), it.getString("content"), it.optBoolean("enabled", true))
        }
    }

    suspend fun deleteTail(id: Int) {
        ensureCsrf()
        apiClient.delete("api/tails/$id", csrfToken)
    }

    private suspend fun ensureCsrf() {
        if (csrfToken.isBlank()) restoreSession()
    }

    private fun displayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0)
        }
        return "meal-photo.jpg"
    }

    private fun inferMimeType(uri: Uri): String = when (uri.toString().substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> "image/jpeg"
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.toString())
}

private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }

class SessionExpiredException : Exception("登录状态已失效")
