package com.example.myapplication

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class ChatViewModel : ViewModel() {
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    fun send(text: String) {
        val msg = ChatMessage(
            id = System.nanoTime(),
            text = text,
            timeMillis = System.currentTimeMillis(),
            fromMe = true
        )
        _messages.value = _messages.value + msg
    }

    fun receive(text: String) {
        val msg = ChatMessage(
            id = System.nanoTime(),
            text = text,
            timeMillis = System.currentTimeMillis(),
            fromMe = false
        )
        _messages.value = _messages.value + msg
    }
}
