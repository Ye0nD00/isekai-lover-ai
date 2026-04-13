// app/src/main/java/com/example/myapplication/FriendsFragment.kt
package com.example.myapplication

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.*
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.databinding.FragmentFriendsBinding
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.ApiService
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File

class FriendsFragment : Fragment() {

    private var _binding: FragmentFriendsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFriendsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnOpenProfile = view.findViewById<View>(R.id.btnOpenProfile)
        btnOpenProfile?.setOnClickListener {
            val bottomNav = requireActivity().findViewById<BottomNavigationView>(R.id.bottom_navigation)
            bottomNav.selectedItemId = R.id.nav_three
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, MyProfileFragment())
                .addToBackStack(null)
                .commit()
        }

        binding.btnAddFriend.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, AddFriendFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    override fun onResume() {
        super.onResume()
        loadMyProfile()
        loadFriends()
    }

    private fun loadMyProfile() {
        val ivMyAvatar = view?.findViewById<ImageView>(R.id.ivMyAvatar)
        val tvMyName = view?.findViewById<TextView>(R.id.tvMyName)

        ApiClient.api.getMyProfile().enqueue(object : Callback<ApiService.GetProfileRes> {
            override fun onResponse(
                call: Call<ApiService.GetProfileRes>,
                response: Response<ApiService.GetProfileRes>
            ) {
                val res = response.body()
                if (response.isSuccessful && res?.ok == true && res.profile != null) {
                    val p = res.profile!!
                    tvMyName?.text = p.name?.takeIf { it.isNotBlank() } ?: "내 프로필"
                    loadAvatarInto(ivMyAvatar, p.avatar_uri)
                } else {
                    val prefs = requireContext().getSharedPreferences("my_profile", 0)
                    val name = prefs.getString("name", "내 프로필") ?: "내 프로필"
                    val uri = prefs.getString("profile_uri", null)
                    tvMyName?.text = name
                    loadAvatarInto(ivMyAvatar, uri)
                }
            }
            override fun onFailure(call: Call<ApiService.GetProfileRes>, t: Throwable) {
                val prefs = requireContext().getSharedPreferences("my_profile", 0)
                val name = prefs.getString("name", "내 프로필") ?: "내 프로필"
                val uri = prefs.getString("profile_uri", null)
                tvMyName?.text = name
                loadAvatarInto(ivMyAvatar, uri)
            }
        })
    }

    private fun loadFriends() {
        val container = binding.friendListContainer
        container.removeAllViews()

        ApiClient.api.listFriends().enqueue(object : Callback<ApiService.ListFriendsRes> {
            override fun onResponse(
                call: Call<ApiService.ListFriendsRes>,
                response: Response<ApiService.ListFriendsRes>
            ) {
                val res = response.body()
                if (!response.isSuccessful) {
                    Toast.makeText(requireContext(), "목록 실패(code=${response.code()})", Toast.LENGTH_SHORT).show()
                    showInfoText(container, "목록을 불러오지 못했습니다.")
                    return
                }
                if (res?.ok != true || res.friends == null) {
                    Toast.makeText(requireContext(), "목록 실패: ${res?.error ?: "응답 오류"}", Toast.LENGTH_SHORT).show()
                    showInfoText(container, "목록을 불러오지 못했습니다.")
                    return
                }


                val serverIds = res.friends.map { it.id }.toSet()
                //유령 채팅 방지
                viewLifecycleOwner.lifecycleScope.launch {
                    ChatRepository.pruneUnknownFriends(serverIds)
                }

                if (res.friends.isEmpty()) {
                    showInfoText(container, "등록된 친구가 없습니다.")
                    return
                }

                res.friends.forEachIndexed { i, f ->
                    container.addView(makeFriendRow(f))
                    if (i != res.friends.lastIndex) {
                        container.addView(View(requireContext()).apply {
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
                            ).apply { setMargins(0, dp(8), 0, dp(8)) }
                            setBackgroundColor(0xFFE0E0E0.toInt())
                        })
                    }
                }
            }

            override fun onFailure(call: Call<ApiService.ListFriendsRes>, t: Throwable) {
                Toast.makeText(requireContext(), "연결 실패: ${t.message}", Toast.LENGTH_SHORT).show()
                showInfoText(container, "연결에 실패했습니다.")
            }
        })
    }

    private fun makeFriendRow(f: ApiService.FriendDto): View {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        val iv = ImageView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(12) }
            scaleType = ImageView.ScaleType.CENTER_CROP
            loadAvatarInto(this, f.avatar_uri)
        }

        val tv = TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            text = f.name
            textSize = 18f
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        val btnChat = Button(requireContext()).apply {
            text = "채팅하기"
            setOnClickListener {
                val frag = ChatRoomFragment.newInstance(f.id, f.name, f.avatar_uri)
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, frag)
                    .addToBackStack(null)
                    .commit()
            }
        }

        row.setOnClickListener {
            val frag = FriendProfileFragment.newInstance(f.id, f.name, f.avatar_uri)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, frag)
                .addToBackStack(null)
                .commit()
        }

        row.addView(iv)
        row.addView(tv)
        row.addView(btnChat)
        return row
    }

    private fun loadAvatarInto(view: ImageView?, avatar: String?) {
        if (view == null) return
        if (avatar.isNullOrBlank()) {
            view.setImageResource(android.R.drawable.sym_def_app_icon)
            return
        }
        val parsed = runCatching { Uri.parse(avatar) }.getOrNull()
        val scheme = parsed?.scheme
        when {
            scheme.isNullOrEmpty() -> {
                val file = File(avatar)
                if (file.exists()) {
                    val bm = BitmapFactory.decodeFile(file.absolutePath)
                    if (bm != null) view.setImageBitmap(bm)
                    else view.setImageResource(android.R.drawable.sym_def_app_icon)
                } else {
                    view.setImageResource(android.R.drawable.sym_def_app_icon)
                }
            }
            scheme.equals("file", true) || scheme.equals("content", true) -> {
                runCatching { view.setImageURI(parsed) }
                    .onFailure { view.setImageResource(android.R.drawable.sym_def_app_icon) }
            }
            else -> {
                runCatching { view.setImageURI(parsed) }
                    .onFailure { view.setImageResource(android.R.drawable.sym_def_app_icon) }
            }
        }
    }

    private fun showInfoText(parent: LinearLayout, text: String) {
        val tv = TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(dp(8), dp(8), dp(8), dp(8))
            textSize = 16f
            this.text = text
        }
        parent.addView(tv)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
