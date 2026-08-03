package com.starin.qin.deux.nativeapp.data

import android.content.Context
import com.starin.qin.deux.nativeapp.BuildConfig
import com.starin.qin.deux.nativeapp.network.ApiClient
import com.starin.qin.deux.nativeapp.network.PersistentCookieJar
import okhttp3.HttpUrl.Companion.toHttpUrl

class AppContainer(context: Context) {
    private val baseUrl = BuildConfig.API_BASE_URL.toHttpUrl()
    private val cookieJar = PersistentCookieJar(
        context.getSharedPreferences("deux_session", Context.MODE_PRIVATE),
        baseUrl,
    )
    private val apiClient = ApiClient(baseUrl, cookieJar)

    val sessionRepository = SessionRepository(
        apiClient,
        context.contentResolver,
        context.getSharedPreferences("deux_preferences", Context.MODE_PRIVATE),
    )
}
