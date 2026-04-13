package com.example.myapplication

import android.os.Bundle
import android.util.Log
import android.view.*
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.ApiService
import com.example.myapplication.network.AiChatMessage
import com.example.myapplication.network.AiChatRequest
import com.example.myapplication.network.AiChatResponse
import com.example.myapplication.network.OpenAIClient
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ChatRoomFragment : Fragment() {

    companion object {
        private const val ARG_FRIEND_ID = "friend_id"
        private const val ARG_FRIEND_NAME = "friend_name"
        private const val ARG_AVATAR_URI = "avatar_uri"

        fun newInstance(friendId: Int, friendName: String, avatarUri: String?): ChatRoomFragment {
            return ChatRoomFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_FRIEND_ID, friendId)
                    putString(ARG_FRIEND_NAME, friendName)
                    putString(ARG_AVATAR_URI, avatarUri)
                }
            }
        }
    }

    private lateinit var rv: RecyclerView
    private lateinit var adapter: ChatAdapter
    private lateinit var et: EditText
    private lateinit var btnSend: Button

    private val friendId by lazy { requireArguments().getInt(ARG_FRIEND_ID) }
    private val friendName by lazy { requireArguments().getString(ARG_FRIEND_NAME) ?: "채팅" }
    private val avatarUri by lazy { requireArguments().getString(ARG_AVATAR_URI) }

    private var systemPrompt: String? = null
    private var systemReady: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_chats, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<TextView>(R.id.tvChatHeader)?.text = "$friendName 님과의 채팅"

        rv = view.findViewById(R.id.rvChat)
        et = view.findViewById(R.id.etMessage)
        btnSend = view.findViewById(R.id.btnSend)

        adapter = ChatAdapter()
        rv.adapter = adapter
        rv.layoutManager = LinearLayoutManager(requireContext()).apply { stackFromEnd = true }

        ChatRepository.ensureFriendMeta(friendId, friendName, avatarUri)

        val flow = ChatRepository.getMessagesFlow(friendId)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                flow.collect { list ->
                    adapter.submitList(list) {
                        rv.scrollToPosition((list.size - 1).coerceAtLeast(0))
                    }
                }
            }
        }

        btnSend.setOnClickListener { trySend() }
        et.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) { trySend(); true } else false
        }

        // 진입 시 캐릭터 정보 로드
        loadCharacterFromDB(friendId)
    }

    private fun loadCharacterFromDB(friendId: Int) {
        systemReady = false
        ApiClient.api.listFriends().enqueue(object : Callback<ApiService.ListFriendsRes> {
            override fun onResponse(
                call: Call<ApiService.ListFriendsRes>,
                response: Response<ApiService.ListFriendsRes>
            ) {
                val res = response.body()
                if (response.isSuccessful && res?.ok == true && res.friends != null) {
                    val friend = res.friends.find { it.id == friendId }
                    if (friend != null) {
                        systemPrompt = makeSystemPrompt(friend)
                        systemReady = true
                        Log.d("SystemPrompt", systemPrompt ?: "NULL")
                    } else {
                        Toast.makeText(requireContext(), "캐릭터 정보를 찾지 못했습니다.", Toast.LENGTH_SHORT).show()
                        ChatRepository.deleteConversation(friendId)
                        parentFragmentManager.popBackStack()
                    }
                } else {
                    Toast.makeText(requireContext(), "목록 로딩 실패", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiService.ListFriendsRes>, t: Throwable) {
                Toast.makeText(requireContext(), "연결 실패: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
    private fun makeSystemPrompt(friend: ApiService.FriendDto): String {
        val name = friend.name
        val relation = friend.relation?.ifBlank { null } ?: "친구"
        val job = friend.job?.ifBlank { null } ?: "무직"
        val callMe = friend.call_me?.ifBlank { null }

        val tonesList = friend.tones?.filter { it.isNotBlank() } ?: emptyList()
        val tones = if (tonesList.isEmpty()) "기본 말투" else tonesList.joinToString(", ")
        val toneDetails = friend.tone_details?.ifBlank { null }
        val mbti = friend.mbti?.ifBlank { null }
        val details = friend.details?.ifBlank { null }

        val honorific = tonesList.any { it.contains("존대", ignoreCase = true) }
        val speechRule = if (honorific) {
            "항상 자연스러운 **존댓말**(높임말)로 말해."
        } else {
            "항상 자연스러운 **반말**로 말해."
        }

        return """
           너는 '${name}'라는 이름을 가졌으며, 사용자인 '${callMe}'와'${relation}' 관계에 있는 '${job}' 직업을 가진
            캐릭터를 완벽히 연기해야 돼.
            말투는 $tones 이고, 추가적인 말투 설명은 '$toneDetails'이다.
            MBTI는 $mbti 이며, '$details'라는 구체적인 캐릭터 설정을 따른다.
            이 캐릭터로 자연스럽게 대화를 주도하라. 또한 '$speechRule' 그리고 절대 'you'를 사용해서는 안돼. 무조건 사용자를
            '${callMe}'라는 호칭으로 불러야 한다.
        """.trimIndent()
    }

    /*메시지 전송 */
    private fun trySend() {
        val text = et.text.toString().trim()
        if (text.isEmpty()) return

        if (!systemReady || systemPrompt.isNullOrBlank()) {
            Toast.makeText(requireContext(), "캐릭터 정보를 불러오는 중입니다. 잠시 후 다시 시도하세요.", Toast.LENGTH_SHORT).show()
            return
        }

        ChatRepository.send(friendId, friendName, avatarUri, text, fromMe = true)
        et.setText("")

        val messages = listOf(
            AiChatMessage("system", systemPrompt!!),
            AiChatMessage("user", text)
        )

        val request = AiChatRequest(
            model = "gpt-4o-mini",
            messages = messages
        )

        OpenAIClient.api.createChatCompletion(request).enqueue(object : Callback<AiChatResponse> {
            override fun onResponse(call: Call<AiChatResponse>, response: Response<AiChatResponse>) {
                if (response.isSuccessful) {
                    val reply = response.body()?.choices?.firstOrNull()?.message?.content
                    if (reply != null) {
                        ChatRepository.send(friendId, friendName, avatarUri, reply, fromMe = false)
                    } else {
                        ChatRepository.send(friendId, friendName, avatarUri, "(응답이 비어 있음)", fromMe = false)
                    }
                } else {
                    val err = response.errorBody()?.string()
                    Log.e("OpenAI", "HTTP ${response.code()} ${err ?: ""}")
                    ChatRepository.send(friendId, friendName, avatarUri, "오류: OpenAI ${response.code()}", fromMe = false)
                }
            }

            override fun onFailure(call: Call<AiChatResponse>, t: Throwable) {
                Log.e("OpenAI", "onFailure: ${t.message}")
                ChatRepository.send(friendId, friendName, avatarUri, "연결 오류: ${t.message}", fromMe = false)
            }
        })
    }
}
