package com.example.myapplication

data class Friend(
    val id: String,
    val name: String,
    val avatarUri: String? = null,
    val relation: String? = null,
    val job: String? = null,
    val call_Me: String?=null,
    val tones: List<String> = emptyList(),
    val mbti: String? = null,
    val details: String? = null
)
