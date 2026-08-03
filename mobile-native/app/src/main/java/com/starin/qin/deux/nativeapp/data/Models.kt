package com.starin.qin.deux.nativeapp.data

import org.json.JSONArray
import org.json.JSONObject

data class Member(
    val id: Int,
    val name: String,
    val wechatOpenId: String,
    val notify: Boolean,
    val active: Boolean,
)

data class MenuDish(
    val id: Int,
    val name: String,
    val category: String,
    val description: String,
    val available: Boolean,
    val favoriteMemberIds: Set<Int> = emptySet(),
)

data class OrderDish(
    val menuItemId: Int?,
    val customName: String,
    val name: String,
    val quantity: Int,
)

data class MealOrder(
    val id: Int,
    val memberId: Int,
    val member: String,
    val mealType: String,
    val orderDate: String,
    val note: String,
    val status: String,
    val items: List<OrderDish>,
)

data class AggregateDish(val name: String, val quantity: Int)

data class MealGroup(
    val mealType: String,
    val orders: List<MealOrder>,
    val items: List<AggregateDish>,
)

data class MealPlan(
    val id: Int,
    val date: String,
    val mealType: String,
    val createdById: Int,
    val status: String,
    val confirmedMemberIds: Set<Int>,
)

data class AppBootstrap(
    val date: String,
    val members: List<Member>,
    val menu: List<MenuDish>,
    val meals: List<MealGroup>,
    val plans: List<MealPlan>,
)

data class Recommendation(
    val id: Int,
    val name: String,
    val category: String,
    val description: String,
    val favoriteCount: Int,
    val recentlyEaten: Boolean,
)

data class MealMemory(
    val id: Int,
    val date: String,
    val mealType: String,
    val caption: String,
    val photoUrl: String,
    val createdById: Int,
    val createdBy: String,
)

data class RecapItem(val name: String, val quantity: Int)

data class MonthlyRecap(
    val month: String,
    val mealDays: Int,
    val orderCount: Int,
    val memoryCount: Int,
    val sharedFavoriteCount: Int,
    val topItems: List<RecapItem>,
    val coverPhotoUrl: String?,
)

data class CustomTail(val id: Int, val content: String, val enabled: Boolean)

data class SettingsStatus(
    val wechatConfigured: Boolean,
    val httpsCookie: Boolean,
    val uploadLimitMb: Int,
)

data class MobileConfig(
    val apiVersion: Int,
    val serverDate: String,
    val mealTypes: List<String>,
    val maxUploadBytes: Long,
    val uploadMimeTypes: Set<String>,
)

data class DraftDish(
    val menuItemId: Int? = null,
    val name: String,
    val quantity: Int = 1,
    val category: String = "其他",
)

data class OrderDraft(
    val memberId: Int,
    val mealType: String,
    val orderDate: String,
    val note: String,
    val items: List<DraftDish>,
)

internal fun JSONObject.toMember() = Member(
    id = getInt("id"),
    name = getString("name"),
    wechatOpenId = optString("wechat_open_id"),
    notify = optBoolean("notify", true),
    active = optBoolean("active", true),
)

internal fun JSONObject.toMenuDish() = MenuDish(
    id = getInt("id"),
    name = getString("name"),
    category = getString("category"),
    description = optString("description"),
    available = optBoolean("available", true),
    favoriteMemberIds = optJSONArray("favorite_member_ids")?.intSet().orEmpty(),
)

internal fun JSONObject.toOrder() = MealOrder(
    id = getInt("id"),
    memberId = optInt("member_id"),
    member = getString("member"),
    mealType = getString("meal_type"),
    orderDate = getString("order_date"),
    note = optString("note"),
    status = optString("status", "pending"),
    items = getJSONArray("items").objects { item ->
        OrderDish(
            menuItemId = item.nullableInt("menu_item_id"),
            customName = item.optString("custom_name"),
            name = item.getString("name"),
            quantity = item.optInt("quantity", 1),
        )
    },
)

internal fun JSONObject.toPlan() = MealPlan(
    id = getInt("id"),
    date = getString("date"),
    mealType = getString("meal_type"),
    createdById = getInt("created_by_id"),
    status = getString("status"),
    confirmedMemberIds = getJSONArray("confirmed_member_ids").intSet(),
)

internal fun JSONObject.toBootstrap() = AppBootstrap(
    date = getString("date"),
    members = getJSONArray("members").objects { it.toMember() },
    menu = getJSONArray("menu").objects { it.toMenuDish() },
    meals = getJSONArray("meals").objects { meal ->
        MealGroup(
            mealType = meal.getString("meal_type"),
            orders = meal.getJSONArray("orders").objects { it.toOrder() },
            items = meal.getJSONArray("items").objects {
                AggregateDish(it.getString("name"), it.getInt("quantity"))
            },
        )
    },
    plans = getJSONArray("plans").objects { it.toPlan() },
)

internal fun JSONObject.toMemory() = MealMemory(
    id = getInt("id"),
    date = getString("date"),
    mealType = getString("meal_type"),
    caption = optString("caption"),
    photoUrl = getString("photo_url"),
    createdById = getInt("created_by_id"),
    createdBy = getString("created_by"),
)

internal inline fun <T> JSONArray.objects(transform: (JSONObject) -> T): List<T> =
    List(length()) { index -> transform(getJSONObject(index)) }

internal fun JSONArray.intSet(): Set<Int> =
    buildSet { for (index in 0 until length()) add(getInt(index)) }

internal fun JSONObject.nullableInt(name: String): Int? =
    if (isNull(name)) null else getInt(name)
