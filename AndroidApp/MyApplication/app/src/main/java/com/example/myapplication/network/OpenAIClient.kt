// app/src/main/java/com/example/myapplication/network/OpenAIClient.kt
package com.example.myapplication.network

import android.util.Log
import com.example.myapplication.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException

object OpenAIClient {

    private val authInterceptor = Interceptor { chain ->
        val raw = BuildConfig.OPENAI_API_KEY ?: ""
        val apiKey = raw.trim()

        if (BuildConfig.DEBUG) {
            Log.d("OpenAIKey", "len=${apiKey.length}, head=${apiKey.take(3)}..., tail=...${apiKey.takeLast(4)}")
        }

        if (apiKey.isEmpty()) {
            throw IOException("OpenAI API key is empty. (BuildConfig.OPENAI_API_KEY)")
        }
        if (!apiKey.startsWith("sk")) {
            throw IOException("OpenAI API key format invalid.")
        }

        val req = chain.request().newBuilder()
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .build()

        chain.proceed(req)
    }

    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .addInterceptor(authInterceptor)
        .addInterceptor(logging)
        .build()

    val api: OpenAIService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.openai.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenAIService::class.java)
    }
}
