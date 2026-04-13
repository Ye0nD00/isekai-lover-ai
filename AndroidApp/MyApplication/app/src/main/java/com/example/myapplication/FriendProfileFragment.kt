package com.example.myapplication

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.ApiService
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File

class FriendProfileFragment : Fragment() {

    companion object {
        private const val ARG_FRIEND_ID = "friend_id"
        private const val ARG_FRIEND_NAME = "friend_name"
        private const val ARG_AVATAR_URI = "avatar_uri"

        fun newInstance(friendId: Int, friendName: String, avatarUri: String?): FriendProfileFragment {
            return FriendProfileFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_FRIEND_ID, friendId)
                    putString(ARG_FRIEND_NAME, friendName)
                    putString(ARG_AVATAR_URI, avatarUri)
                }
            }
        }
    }

    private val friendId by lazy { requireArguments().getInt(ARG_FRIEND_ID) }
    private val friendName by lazy { requireArguments().getString(ARG_FRIEND_NAME) ?: "" }
    private val avatarUri by lazy { requireArguments().getString(ARG_AVATAR_URI) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_friend_profile, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val ivAvatar = view.findViewById<ImageView>(R.id.ivAvatar)
        val tvName   = view.findViewById<TextView>(R.id.tvName)
        val btnChat  = view.findViewById<Button>(R.id.btnChat)
        val btnDeleteConversation = view.findViewById<Button>(R.id.btnDelete)          // 기존: 대화내역 삭제
        val btnDeleteFriend       = view.findViewById<Button>(R.id.btnDeleteFriend)    // 새로 추가: 친구 삭제

        tvName.text = friendName
        loadAvatarInto(ivAvatar, avatarUri)

        // 채팅하기 → 채팅방 열기
        btnChat.setOnClickListener {
            val frag = ChatRoomFragment.newInstance(friendId, friendName, avatarUri)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, frag)
                .addToBackStack(null)
                .commit()
        }

        btnDeleteConversation.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("대화 삭제")
                .setMessage("'$friendName'과(와)의 대화내역을 모두 삭제할까요?")
                .setPositiveButton("삭제") { _, _ ->
                    ChatRepository.deleteConversation(friendId)
                    Toast.makeText(requireContext(), "대화내역을 삭제했습니다.", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("취소", null)
                .show()
        }

        btnDeleteFriend?.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("친구 삭제")
                .setMessage("'$friendName'을(를) 완전히 삭제할까요?")
                .setPositiveButton("삭제") { _, _ ->
                    val body = ApiService.DeleteFriendReq(friendId)
                    ApiClient.api.deleteFriend(body).enqueue(object : Callback<ApiService.DeleteFriendRes> {
                        override fun onResponse(
                            call: Call<ApiService.DeleteFriendRes>,
                            response: Response<ApiService.DeleteFriendRes>
                        ) {
                            val res = response.body()
                            if (response.isSuccessful && res?.ok == true) {
                                // (선택) 로컬 대화내역도 함께 삭제
                                ChatRepository.deleteConversation(friendId)
                                Toast.makeText(requireContext(), "친구가 삭제되었습니다.", Toast.LENGTH_SHORT).show()
                                // 프로필 닫고 이전 화면으로
                                parentFragmentManager.popBackStack()
                            } else {
                                Toast.makeText(requireContext(), res?.error ?: "삭제 실패", Toast.LENGTH_SHORT).show()
                            }
                        }

                        override fun onFailure(call: Call<ApiService.DeleteFriendRes>, t: Throwable) {
                            Toast.makeText(requireContext(), "연결 실패: ${t.message}", Toast.LENGTH_SHORT).show()
                        }
                    })
                }
                .setNegativeButton("취소", null)
                .show()
        }
    }

    private fun loadAvatarInto(view: ImageView, avatar: String?) {
        if (avatar.isNullOrBlank()) {
            view.setImageResource(android.R.drawable.sym_def_app_icon); return
        }
        val parsed = runCatching { Uri.parse(avatar) }.getOrNull()
        val scheme = parsed?.scheme
        when {
            scheme.isNullOrEmpty() -> {
                val f = File(avatar)
                if (f.exists()) {
                    val bm = BitmapFactory.decodeFile(f.absolutePath)
                    if (bm != null) view.setImageBitmap(bm)
                    else view.setImageResource(android.R.drawable.sym_def_app_icon)
                } else view.setImageResource(android.R.drawable.sym_def_app_icon)
            }
            scheme.equals("file", true) || scheme.equals("content", true) -> {
                runCatching { view.setImageURI(parsed) }
                    .onFailure { view.setImageResource(android.R.drawable.sym_def_app_icon) }
            }
            else -> runCatching { view.setImageURI(parsed) }
                .onFailure { view.setImageResource(android.R.drawable.sym_def_app_icon) }
        }
    }
}
