// app/src/main/java/com/example/myapplication/network/OpenAIService.kt
package com.example.myapplication.network

import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

// === OpenAI 요청/응답 전용 데이터 모델 ===
data class AiChatMessage(
    val role: String,          // "system" | "user" | "assistant"
    val content: String
)

data class AiChatRequest(
    val model: String,         // 예: "gpt-4o-mini"
    val messages: List<AiChatMessage>,
    val temperature: Double? = 0.7
)

data class AiChatResponse(
    val id: String? = null,
    val choices: List<Choice> = emptyList()
) {
    data class Choice(val message: AiChatMessage)
}

// === Retrofit 인터페이스 ===
interface OpenAIService {
    @Headers("Content-Type: application/json")
    @POST("v1/chat/completions")
    fun createChatCompletion(@Body body: AiChatRequest): Call<AiChatResponse>
}
