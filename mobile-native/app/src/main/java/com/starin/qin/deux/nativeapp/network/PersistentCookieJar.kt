package com.starin.qin.deux.nativeapp.network

import android.content.SharedPreferences
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import androidx.core.content.edit

class PersistentCookieJar(
    private val preferences: SharedPreferences,
    private val baseUrl: HttpUrl,
) : CookieJar {
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val now = System.currentTimeMillis()
        val current = readCookies().associateBy { cookieKey(it) }.toMutableMap()
        cookies.forEach { cookie ->
            if (cookie.expiresAt <= now) current.remove(cookieKey(cookie))
            else current[cookieKey(cookie)] = cookie
        }
        preferences.edit {
            putStringSet(COOKIE_SET, current.values.mapTo(mutableSetOf()) { it.toString() })
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val cookies = readCookies()
        val valid = cookies.filter { it.expiresAt > now }
        if (valid.size != cookies.size) {
            preferences.edit {
                putStringSet(COOKIE_SET, valid.mapTo(mutableSetOf()) { it.toString() })
            }
        }
        return valid.filter { it.matches(url) }
    }

    fun clear() {
        preferences.edit { remove(COOKIE_SET) }
    }

    private fun readCookies(): List<Cookie> = preferences
        .getStringSet(COOKIE_SET, emptySet())
        .orEmpty()
        .mapNotNull { Cookie.parse(baseUrl, it) }

    private fun cookieKey(cookie: Cookie): String = "${cookie.name}|${cookie.domain}|${cookie.path}"

    private companion object {
        const val COOKIE_SET = "cookies"
    }
}
