package com.example.myapplication.network

import retrofit2.awaitResponse

object OpenAIRepository {
    suspend fun ask(prompt: String): String {
        // OpenAI 요청 바디 (AiChat* 타입 사용)
        val req = AiChatRequest(
            model = "gpt-4o-mini",
            messages = listOf(
                AiChatMessage(role = "system", content = "You are a helpful assistant."),
                AiChatMessage(role = "user",   content = prompt)
            )
        )

        // Retrofit 호출
        val res = OpenAIClient.api.createChatCompletion(req).awaitResponse()

        if (!res.isSuccessful) {
            val err = res.errorBody()?.string()
            throw RuntimeException("OpenAI error: HTTP ${res.code()} ${err ?: ""}")
        }

        val body = res.body() ?: throw RuntimeException("OpenAI empty body")

        // 첫 번째 choice의 message.content 반환
        return body.choices.firstOrNull()?.message?.content ?: "(no content)"
    }
}
