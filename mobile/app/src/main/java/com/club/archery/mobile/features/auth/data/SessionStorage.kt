package com.club.archery.mobile.features.auth.data

import android.content.Context
import android.content.SharedPreferences

class SessionStorage(context: Context) {

    private val preferences: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun readTokens(): AuthTokens? {
        val accessToken = preferences.getString(KEY_ACCESS_TOKEN, null) ?: return null
        val refreshToken = preferences.getString(KEY_REFRESH_TOKEN, null) ?: return null
        val tokenType = preferences.getString(KEY_TOKEN_TYPE, null) ?: return null
        val accountStatus = preferences.getString(KEY_ACCOUNT_STATUS, null) ?: return null
        val expiresIn = preferences.getLong(KEY_EXPIRES_IN, 0L)
        val expiresAtEpochMillis = preferences.getLong(KEY_EXPIRES_AT, 0L)

        return AuthTokens(
            accessToken = accessToken,
            refreshToken = refreshToken,
            tokenType = tokenType,
            expiresIn = expiresIn,
            accountStatus = accountStatus,
            expiresAtEpochMillis = expiresAtEpochMillis
        )
    }

    fun saveTokens(tokens: AuthTokens) {
        preferences.edit()
            .putString(KEY_ACCESS_TOKEN, tokens.accessToken)
            .putString(KEY_REFRESH_TOKEN, tokens.refreshToken)
            .putString(KEY_TOKEN_TYPE, tokens.tokenType)
            .putString(KEY_ACCOUNT_STATUS, tokens.accountStatus)
            .putLong(KEY_EXPIRES_IN, tokens.expiresIn)
            .putLong(KEY_EXPIRES_AT, tokens.expiresAtEpochMillis)
            .apply()
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    private companion object {
        const val PREF_NAME = "auth_session"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_TOKEN_TYPE = "token_type"
        const val KEY_ACCOUNT_STATUS = "account_status"
        const val KEY_EXPIRES_IN = "expires_in"
        const val KEY_EXPIRES_AT = "expires_at"
    }
}
