// app/src/main/java/com/example/myapplication/data/ChatMessageDao.kt
package com.example.myapplication.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatMessageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(msg: ChatMessageEntity)

    @Query("SELECT * FROM chat_messages WHERE friendId = :friendId ORDER BY timeMillis ASC")
    fun observeMessages(friendId: Int): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timeMillis DESC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query("DELETE FROM chat_messages WHERE friendId = :friendId")
    suspend fun deleteByFriend(friendId: Int)

    // ✅ 로컬에 존재하는 friendId 목록
    @Query("SELECT DISTINCT friendId FROM chat_messages")
    suspend fun getDistinctFriendIds(): List<Int>
}
