package com.example.myapplication

object FriendsStore {
    private val _friends = mutableListOf<Friend>()
    val friends: List<Friend> get() = _friends

    fun add(friend: Friend) {
        _friends.add(friend)
    }
}
