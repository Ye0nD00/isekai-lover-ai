package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "chat_messages",
    indices = [Index("friendId"), Index("timeMillis")]
)
data class ChatMessageEntity(
    @PrimaryKey
    val id: Long,            // 이미 ChatRepository에서 System.nanoTime() 사용
    val friendId: Int,
    val friendName: String,
    val avatarUri: String?,
    val text: String,
    val timeMillis: Long,
    val fromMe: Boolean
)
