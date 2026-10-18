package com.club.archery.mobile.core.data

import android.content.Context
import com.club.archery.mobile.BuildConfig
import com.club.archery.mobile.features.auth.data.AuthApiService
import com.club.archery.mobile.features.auth.data.AuthRepository
import com.club.archery.mobile.features.auth.data.MemberApiService
import com.club.archery.mobile.features.auth.data.SessionStorage
import com.club.archery.mobile.features.classes.data.ClassApiService
import com.club.archery.mobile.features.classes.data.ClassRepository
import com.club.archery.mobile.features.palmares.data.FataApiService
import com.club.archery.mobile.features.palmares.data.FataRepository
import com.club.archery.mobile.features.reservations.data.ReservationApiService
import com.club.archery.mobile.features.reservations.data.ReservationRepository
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AppContainer(context: Context) {

    private val sessionStorage = SessionStorage(context)

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthTokenInterceptor(sessionStorage))
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            }
        )
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val authApiService = retrofit.create(AuthApiService::class.java)
    private val memberApiService = retrofit.create(MemberApiService::class.java)
    private val classApiService = retrofit.create(ClassApiService::class.java)
    private val fataApiService = retrofit.create(FataApiService::class.java)
    private val reservationApiService = retrofit.create(ReservationApiService::class.java)

    val authRepository = AuthRepository(
        authApiService = authApiService,
        memberApiService = memberApiService,
        sessionStorage = sessionStorage
    )

    val reservationRepository = ReservationRepository(
        reservationApiService = reservationApiService,
        authRepository = authRepository
    )

    val classRepository = ClassRepository(
        classApiService = classApiService,
        authRepository = authRepository
    )

    val fataRepository = FataRepository(
        fataApiService = fataApiService,
        authRepository = authRepository
    )
}
