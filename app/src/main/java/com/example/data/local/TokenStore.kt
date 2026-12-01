package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.epjPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "epj_secure_session"
)

class TokenStore(private val context: Context) {

    @Volatile
    private var cachedAccessToken: String? = null

    @Volatile
    private var cachedRefreshToken: String? = null

    @Volatile
    private var cachedCartToken: String? = null

    @Volatile
    private var cachedMarket: String = "IN"

    val accessTokenFlow: Flow<String?> = context.epjPrefsDataStore.data.map { prefs ->
        prefs[KEY_ACCESS_TOKEN].also { cachedAccessToken = it }
    }

    val selectedMarketFlow: Flow<String> = context.epjPrefsDataStore.data.map { prefs ->
        (prefs[KEY_MARKET] ?: "IN").also { cachedMarket = it }
    }

    suspend fun preload() {
        val prefs = context.epjPrefsDataStore.data.first()
        cachedAccessToken = prefs[KEY_ACCESS_TOKEN]
        cachedRefreshToken = prefs[KEY_REFRESH_TOKEN]
        cachedCartToken = prefs[KEY_CART_TOKEN]
        cachedMarket = prefs[KEY_MARKET] ?: "IN"
    }

    fun getAccessTokenSync(): String? = cachedAccessToken
    fun getRefreshTokenSync(): String? = cachedRefreshToken
    fun getCartTokenSync(): String? = cachedCartToken
    fun getMarketSync(): String = cachedMarket

    suspend fun saveTokens(accessToken: String, refreshToken: String?) {
        cachedAccessToken = accessToken
        if (!refreshToken.isNullOrBlank()) {
            cachedRefreshToken = refreshToken
        }
        context.epjPrefsDataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = accessToken
            if (!refreshToken.isNullOrBlank()) {
                prefs[KEY_REFRESH_TOKEN] = refreshToken
            }
        }
    }

    suspend fun saveCartToken(cartToken: String) {
        if (cartToken.isBlank()) return
        cachedCartToken = cartToken
        context.epjPrefsDataStore.edit { prefs ->
            prefs[KEY_CART_TOKEN] = cartToken
        }
    }

    suspend fun saveMarket(marketCode: String) {
        val clean = marketCode.trim().uppercase().take(8)
        if (clean.isBlank()) return
        cachedMarket = clean
        context.epjPrefsDataStore.edit { prefs ->
            prefs[KEY_MARKET] = clean
        }
    }

    suspend fun clearAuthTokens() {
        cachedAccessToken = null
        cachedRefreshToken = null
        context.epjPrefsDataStore.edit { prefs ->
            prefs.remove(KEY_ACCESS_TOKEN)
            prefs.remove(KEY_REFRESH_TOKEN)
        }
    }

    companion object {
        private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val KEY_CART_TOKEN = stringPreferencesKey("guest_cart_token")
        private val KEY_MARKET = stringPreferencesKey("selected_market")
    }
}
