package com.example.myapplication

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class FriendsViewModel : ViewModel() {
    private val _friends = MutableStateFlow<List<Friend>>(emptyList())
    val friends = _friends.asStateFlow()

    fun addFriend(name: String, avatarUri: String?) {
        val f = Friend(id = UUID.randomUUID().toString(), name = name, avatarUri = avatarUri)
        _friends.update { it + f }
    }
}
