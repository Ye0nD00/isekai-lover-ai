package com.example.myapplication

data class ChatMessage(
    val id: Long,
    val text: String,
    val timeMillis: Long,
    val fromMe: Boolean
)
