// app/src/main/java/com/example/myapplication/ChatRepository.kt
package com.example.myapplication

import android.content.Context
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.ChatMessageDao
import com.example.myapplication.data.ChatMessageEntity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class ChatSummary(
    val friendId: Int,
    val friendName: String,
    val avatarUri: String?,
    val lastMessage: String,
    val lastTimeMillis: Long
)

object ChatRepository {

    @Volatile private var dao: ChatMessageDao? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val friendMeta = mutableMapOf<Int, Pair<String, String?>>()

    fun init(context: Context) {
        if (dao == null) dao = AppDatabase.get(context.applicationContext).chatDao()
    }

    private fun requireDao(): ChatMessageDao =
        requireNotNull(dao) { "ChatRepository not initialized. Call ChatRepository.init(context) first." }

    fun ensureFriendMeta(friendId: Int, name: String, avatarUri: String?) {
        friendMeta[friendId] = name to avatarUri
    }

    fun getMessagesFlow(friendId: Int): StateFlow<List<ChatMessage>> =
        requireDao().observeMessages(friendId)
            .map { list ->
                list.map {
                    ChatMessage(
                        id = it.id,
                        text = it.text,
                        timeMillis = it.timeMillis,
                        fromMe = it.fromMe
                    )
                }
            }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun getSummariesFlow(): StateFlow<List<ChatSummary>> =
        requireDao().observeAll()
            .map { all ->
                val lastByFriend = all
                    .groupBy { it.friendId }
                    .mapValues { (_, list) -> list.maxByOrNull { it.timeMillis }!! }
                    .values
                    .sortedByDescending { it.timeMillis }

                lastByFriend.map { last ->
                    val meta = friendMeta[last.friendId]
                    ChatSummary(
                        friendId = last.friendId,
                        friendName = meta?.first ?: last.friendName,
                        avatarUri = meta?.second ?: last.avatarUri,
                        lastMessage = last.text,
                        lastTimeMillis = last.timeMillis
                    )
                }
            }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun send(friendId: Int, name: String, avatarUri: String?, text: String, fromMe: Boolean) {
        ensureFriendMeta(friendId, name, avatarUri)
        val entity = ChatMessageEntity(
            id = System.nanoTime(),
            friendId = friendId,
            friendName = name,
            avatarUri = avatarUri,
            text = text,
            timeMillis = System.currentTimeMillis(),
            fromMe = fromMe
        )
        scope.launch { requireDao().insert(entity) }
    }

    fun deleteConversation(friendId: Int) {
        scope.launch { requireDao().deleteByFriend(friendId) }
        friendMeta.remove(friendId)
    }

    suspend fun pruneUnknownFriends(serverIds: Set<Int>) {
        val d = requireDao()
        val localIds = d.getDistinctFriendIds().toSet()
        if (serverIds.isEmpty()) {
            // 서버에 친구가 0명인 경우 로컬 전체 삭제
            localIds.forEach { id -> d.deleteByFriend(id) }
            friendMeta.keys.toList().forEach { friendMeta.remove(it) }
            return
        }
        val unknown = localIds - serverIds
        if (unknown.isNotEmpty()) {
            unknown.forEach { id -> d.deleteByFriend(id) }
            unknown.forEach { friendMeta.remove(it) }
        }
    }
}
