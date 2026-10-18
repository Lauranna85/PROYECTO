package com.club.archery.mobile.core.data

import com.club.archery.mobile.features.auth.data.SessionStorage
import okhttp3.Interceptor
import okhttp3.Response

class AuthTokenInterceptor(
    private val sessionStorage: SessionStorage
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val tokens = sessionStorage.readTokens()
        val accessToken = tokens?.accessToken
        val requestPath = chain.request().url.encodedPath

        val isAuthEndpoint = requestPath.endsWith("/auth/login") ||
            requestPath.endsWith("/auth/refresh") ||
            requestPath.endsWith("/auth/logout")

        val request = if (accessToken.isNullOrBlank() || isAuthEndpoint) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "${tokens.tokenType} $accessToken")
                .build()
        }

        return chain.proceed(request)
    }
}
