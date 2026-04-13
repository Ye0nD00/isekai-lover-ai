package com.example.myapplication

import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.ApiService
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File

class MyProfileFragment : Fragment() {

    private lateinit var ivProfile: ImageView      // ← ImageView로 변경
    private lateinit var btnPickImage: Button
    private lateinit var etName: EditText
    private lateinit var btnSave: Button

    private var previewUri: Uri? = null           // 갤러리 원본 URI
    private var storedLocalPath: String? = null   // 내부저장소 복사본 절대경로

    // API 33+
    private val pickMedia = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            previewUri = it
            storedLocalPath = ImageStore.saveToInternal(requireContext(), it)
            showPreview()
        }
    }

    // API 32↓
    private val pickImageLegacy = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            previewUri = it
            storedLocalPath = ImageStore.saveToInternal(requireContext(), it)
            showPreview()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_my_profile, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 레이아웃의 ID와 정확히 맞춤 (ivPreview)
        ivProfile = view.findViewById(R.id.ivPreview)
        btnPickImage = view.findViewById(R.id.btnSave)        // 레이아웃에 'btnSave'가 있고, 여기서는 "사진 가져오기"로 사용 가능
        etName = view.findViewById(R.id.etName)
        btnSave = view.findViewById(R.id.btnLoginLogout)      // 실제 저장 버튼

        // 버튼 라벨 정리 (원하면 텍스트 수정)
        // btnPickImage.text = "사진 가져오기"
        btnSave.text = "저장"

        // 사진 선택
        btnPickImage.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } else {
                pickImageLegacy.launch("image/*")
            }
        }

        // 저장
        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(requireContext(), "이름을 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val body = ApiService.MyProfileBody(
                name = name,
                avatar_uri = storedLocalPath // null 허용
            )

            ApiClient.api.saveMyProfile(body).enqueue(object : Callback<ApiService.MyProfileRes> {
                override fun onResponse(
                    call: Call<ApiService.MyProfileRes>,
                    response: Response<ApiService.MyProfileRes>
                ) {
                    val res = response.body()
                    if (response.isSuccessful && res?.ok == true) {
                        // 로컬 보조 저장
                        val prefs = requireContext().getSharedPreferences("my_profile", 0)
                        prefs.edit()
                            .putString("name", name)
                            .putString("profile_uri", storedLocalPath ?: previewUri?.toString())
                            .apply()
                        Toast.makeText(requireContext(), "프로필이 저장되었습니다.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), res?.error ?: "저장 실패", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<ApiService.MyProfileRes>, t: Throwable) {
                    Toast.makeText(requireContext(), "연결 실패: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }

        // 진입 시 서버에서 불러오기
        loadProfileFromServer()
    }

    private fun loadProfileFromServer() {
        ApiClient.api.getMyProfile().enqueue(object : Callback<ApiService.GetProfileRes> {
            override fun onResponse(
                call: Call<ApiService.GetProfileRes>,
                response: Response<ApiService.GetProfileRes>
            ) {
                val res = response.body()
                if (response.isSuccessful && res?.ok == true) {
                    val p = res.profile
                    if (p != null) {
                        etName.setText(p.name ?: "")
                        storedLocalPath = p.avatar_uri
                        showPreview()
                    } else {
                        loadFromLocalFallback()
                    }
                } else {
                    loadFromLocalFallback()
                }
            }

            override fun onFailure(call: Call<ApiService.GetProfileRes>, t: Throwable) {
                loadFromLocalFallback()
            }
        })
    }

    private fun loadFromLocalFallback() {
        val prefs = requireContext().getSharedPreferences("my_profile", 0)
        val savedName = prefs.getString("name", "") ?: ""
        val savedUri = prefs.getString("profile_uri", null)

        etName.setText(savedName)
        if (!savedUri.isNullOrBlank()) {
            val asFile = File(savedUri)
            storedLocalPath = if (asFile.exists()) savedUri else null
            previewUri = if (storedLocalPath == null) Uri.parse(savedUri) else null
            showPreview()
        } else {
            showPreview()
        }
    }

    private fun showPreview() {
        // 내부 저장소 복사본이 우선
        storedLocalPath?.let { path ->
            val f = File(path)
            if (f.exists()) {
                ivProfile.setImageURI(Uri.fromFile(f))
                return
            }
        }
        // 없으면 원본 URI 사용
        previewUri?.let {
            ivProfile.setImageURI(it)
            return
        }
        // 기본 아이콘
        ivProfile.setImageResource(android.R.drawable.sym_def_app_icon)
    }
}
