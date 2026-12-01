package com.example.data.remote

import com.example.data.local.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import org.json.JSONObject
import retrofit2.Retrofit
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object EpjNetworkClient {
    const val BASE_URL = "https://india.policyaihub.com/wp-json/epj/v1/"
    private const val ALLOWED_HOST = "india.policyaihub.com"
    val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private class ScopedCookieJar : CookieJar {
        private val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            if (!url.isHttps || url.host != ALLOWED_HOST) return
            val existing = cookieStore.getOrPut(url.host) { mutableListOf() }
            synchronized(existing) {
                for (cookie in cookies) {
                    existing.removeAll { it.name == cookie.name }
                    if (cookie.expiresAt > System.currentTimeMillis()) {
                        existing.add(cookie)
                    }
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            if (!url.isHttps || url.host != ALLOWED_HOST) return emptyList()
            val list = cookieStore[url.host] ?: return emptyList()
            val now = System.currentTimeMillis()
            synchronized(list) {
                list.removeAll { it.expiresAt <= now }
                return list.toList()
            }
        }
    }

    private class AuthAndMarketInterceptor(
        private val tokenStore: TokenStore
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val original = chain.request()
            val builder = original.newBuilder()
                .header("Accept", "application/json")

            // Strictly scope Authorization & Cart tokens to the trusted HTTPS API host
            if (original.url.isHttps && original.url.host == ALLOWED_HOST) {
                val market = tokenStore.getMarketSync()
                if (market.isNotBlank()) {
                    builder.header("X-EPJ-Market", market)
                }

                val path = original.url.encodedPath
                val isPublicAuth = path.endsWith("/auth/login") ||
                    path.endsWith("/auth/register") ||
                    path.endsWith("/auth/refresh")

                val accessToken = tokenStore.getAccessTokenSync()
                if (!isPublicAuth && !accessToken.isNullOrBlank()) {
                    builder.header("Authorization", "Bearer $accessToken")
                }

                val cartToken = tokenStore.getCartTokenSync()
                if (!cartToken.isNullOrBlank()) {
                    builder.header("Cart-Token", cartToken)
                    builder.header("X-EPJ-Cart-Token", cartToken)
                }
            }

            val response = chain.proceed(builder.build())

            // Persist guest cart token if returned by backend
            if (original.url.isHttps && original.url.host == ALLOWED_HOST) {
                val returnedCartToken = response.header("Cart-Token")
                    ?: response.header("X-EPJ-Cart-Token")
                    ?: response.header("X-Cart-Token")
                if (!returnedCartToken.isNullOrBlank()) {
                    runBlocking { tokenStore.saveCartToken(returnedCartToken) }
                }
            }

            return response
        }
    }

    private class TokenRefreshAuthenticator(
        private val tokenStore: TokenStore
    ) : Authenticator {
        private val refreshClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        override fun authenticate(route: Route?, response: Response): Request? {
            // Avoid infinite retry loops
            if (responseCount(response) >= 2) return null
            val requestUrl = response.request.url
            if (!requestUrl.isHttps || requestUrl.host != ALLOWED_HOST) return null
            if (requestUrl.encodedPath.contains("/auth/")) return null

            val refreshToken = tokenStore.getRefreshTokenSync()
            if (refreshToken.isNullOrBlank()) return null

            synchronized(this) {
                val latestToken = tokenStore.getAccessTokenSync()
                val reqHeader = response.request.header("Authorization")
                if (!latestToken.isNullOrBlank() && reqHeader != "Bearer $latestToken") {
                    return response.request.newBuilder()
                        .header("Authorization", "Bearer $latestToken")
                        .build()
                }

                val payload = JSONObject().apply {
                    put("refresh_token", refreshToken)
                }.toString()

                val refreshReq = Request.Builder()
                    .url("${BASE_URL}auth/refresh")
                    .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                    .header("Accept", "application/json")
                    .build()

                val refreshResp = runCatching { refreshClient.newCall(refreshReq).execute() }
                    .getOrNull() ?: return null

                refreshResp.use { resp ->
                    if (!resp.isSuccessful) {
                        if (resp.code == 401 || resp.code == 403) {
                            runBlocking { tokenStore.clearAuthTokens() }
                        }
                        return null
                    }
                    val bodyStr = resp.body?.string().orEmpty()
                    val parsed = EpjJsonParser.parseAuthTokens(bodyStr) ?: return null
                    runBlocking {
                        tokenStore.saveTokens(parsed.accessToken, parsed.refreshToken.ifBlank { refreshToken })
                    }
                    return response.request.newBuilder()
                        .header("Authorization", "Bearer ${parsed.accessToken}")
                        .build()
                }
            }
        }

        private fun responseCount(response: Response): Int {
            var count = 1
            var prior = response.priorResponse
            while (prior != null) {
                count++
                prior = prior.priorResponse
            }
            return count
        }
    }

    fun createService(tokenStore: TokenStore): EpjApiService {
        val client = OkHttpClient.Builder()
            .cookieJar(ScopedCookieJar())
            .addInterceptor(AuthAndMarketInterceptor(tokenStore))
            .authenticator(TokenRefreshAuthenticator(tokenStore))
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .build()
            .create(EpjApiService::class.java)
    }
}
