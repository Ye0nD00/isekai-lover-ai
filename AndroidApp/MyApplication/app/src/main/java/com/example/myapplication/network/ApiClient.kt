package com.example.myapplication.network

import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {

    private const val BASE_URL = "http://127.0.0.1:8080/chatbot/"

    private val localhostInterceptor = Interceptor { chain ->
        val req = chain.request()
        val isLocal = req.url.host == "127.0.0.1" || req.url.host == "localhost"
        val newReq = if (isLocal) {
            req.newBuilder()
                .header("Connection", "close")
                .removeHeader("Accept-Encoding")
                .build()
        } else req
        chain.proceed(newReq)
    }

    // 로깅 (디버그에서 BODY 유지)
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))      // 로컬 테스트는 1.1 고정이 안정적
        .retryOnConnectionFailure(false)           // 조기 EOF 재시도 루프 방지
        .addInterceptor(localhostInterceptor)      // ← 핵심 보완
        .addInterceptor(logging)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)                     // ← 반드시 / 포함
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
