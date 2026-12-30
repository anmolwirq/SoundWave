package com.soundwave.mobile.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object Network {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "SoundWave/1.0 (Android)")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    fun getString(url: String, headers: Map<String, String> = emptyMap()): String {
        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("HTTP ${resp.code} for $url")
            }
            return resp.body?.string().orEmpty()
        }
    }

    fun postJson(url: String, jsonBody: String, headers: Map<String, String> = emptyMap()): String {
        val body = jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType())
        val builder = Request.Builder().url(url).post(body)
        headers.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("HTTP ${resp.code} for $url")
            }
            return resp.body?.string().orEmpty()
        }
    }
}

class AppStore(context: Context) {
    private val prefs = context.getSharedPreferences("pulsecord_store", Context.MODE_PRIVATE)

    fun loadRepos(): List<MusicRepo> {
        val raw = prefs.getString(KEY_REPOS, null) ?: return emptyList()
        return runCatching { Network.json.decodeFromString<List<MusicRepo>>(raw) }
            .getOrDefault(emptyList())
    }

    fun saveRepos(repos: List<MusicRepo>) {
        prefs.edit().putString(KEY_REPOS, Network.json.encodeToString(repos)).apply()
    }

    fun loadLiked(): List<Track> {
        val raw = prefs.getString(KEY_LIKED, null) ?: return emptyList()
        return runCatching { Network.json.decodeFromString<List<Track>>(raw) }
            .getOrDefault(emptyList())
    }

    fun saveLiked(tracks: List<Track>) {
        prefs.edit().putString(KEY_LIKED, Network.json.encodeToString(tracks.take(200))).apply()
    }

    fun loadRecentUrls(): List<String> {
        val raw = prefs.getString(KEY_URLS, null) ?: return emptyList()
        return runCatching { Network.json.decodeFromString<List<String>>(raw) }
            .getOrDefault(emptyList())
    }

    fun saveRecentUrls(urls: List<String>) {
        prefs.edit().putString(KEY_URLS, Network.json.encodeToString(urls.take(20))).apply()
    }

    fun loadYtAuth(): YtAuthConfig {
        val raw = prefs.getString(KEY_YT_AUTH, null) ?: return YtAuthConfig()
        return runCatching { Network.json.decodeFromString<YtAuthConfig>(raw) }.getOrDefault(YtAuthConfig())
    }

    fun saveYtAuth(auth: YtAuthConfig) {
        prefs.edit().putString(KEY_YT_AUTH, Network.json.encodeToString(auth)).apply()
    }

    fun loadTaste(): YtTasteProfile {
        val raw = prefs.getString(KEY_YT_TASTE, null) ?: return YtTasteProfile()
        return runCatching { Network.json.decodeFromString<YtTasteProfile>(raw) }.getOrDefault(YtTasteProfile())
    }

    fun saveTaste(taste: YtTasteProfile) {
        prefs.edit().putString(KEY_YT_TASTE, Network.json.encodeToString(taste)).apply()
    }

    fun loadGoogleOAuth(): GoogleOAuthConfig {
        val raw = prefs.getString(KEY_GOOGLE_OAUTH, null) ?: return GoogleOAuthConfig()
        return runCatching { Network.json.decodeFromString<GoogleOAuthConfig>(raw) }.getOrDefault(GoogleOAuthConfig())
    }

    fun saveGoogleOAuth(cfg: GoogleOAuthConfig) {
        prefs.edit().putString(KEY_GOOGLE_OAUTH, Network.json.encodeToString(cfg)).apply()
    }

    fun loadFocusAnimStyle(): String {
        return prefs.getString(KEY_FOCUS_ANIM, "SPRING") ?: "SPRING"
    }

    fun saveFocusAnimStyle(name: String) {
        prefs.edit().putString(KEY_FOCUS_ANIM, name).apply()
    }

    fun loadAppAppearance(): String {
        return prefs.getString(KEY_APPEARANCE, "PURE_BLACK") ?: "PURE_BLACK"
    }

    fun saveAppAppearance(name: String) {
        prefs.edit().putString(KEY_APPEARANCE, name).apply()
    }

    companion object {
        private const val KEY_REPOS = "repos_v1"
        private const val KEY_LIKED = "liked_v1"
        private const val KEY_URLS = "recent_urls_v1"
        private const val KEY_YT_AUTH = "yt_auth_v1"
        private const val KEY_YT_TASTE = "yt_taste_v1"
        private const val KEY_GOOGLE_OAUTH = "google_oauth_v1"
        private const val KEY_FOCUS_ANIM = "focus_anim_v1"
        private const val KEY_APPEARANCE = "appearance_v1"
    }
}
