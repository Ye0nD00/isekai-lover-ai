package com.example.myapplication

import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.example.myapplication.network.ApiClient
import com.example.myapplication.network.ApiService
import com.google.android.material.imageview.ShapeableImageView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File

class AddFriendFragment : Fragment() {

    private var previewUri: Uri? = null
    private var storedLocalPath: String? = null
    private lateinit var ivProfile: ShapeableImageView

    // 갤러리 선택 (API 33+)
    private val pickMedia = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            previewUri = it
            storedLocalPath = ImageStore.saveToInternal(requireContext(), it)
            showPreview()
        }
    }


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
    ): View? = inflater.inflate(R.layout.fragment_add_friend, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // View 초기화
        ivProfile = view.findViewById(R.id.ivProfile)
        val etName       = view.findViewById<EditText>(R.id.etName)
        val etRelation   = view.findViewById<EditText>(R.id.etRelation)
        val etCallMe     = view.findViewById<EditText>(R.id.etCallMe)     // ★ 호칭 입력칸
        val etJob        = view.findViewById<EditText>(R.id.etJob)

        val etMbti       = view.findViewById<EditText>(R.id.etMbti)
        val cbMbtiUnknown= view.findViewById<CheckBox>(R.id.cbMbtiUnknown)
        val etDetails    = view.findViewById<EditText>(R.id.etDetails)
        val btnPickImage = view.findViewById<Button>(R.id.btnPickImage)
        val btnSave      = view.findViewById<Button>(R.id.btnSaveFriend)

        val cbKind      = view.findViewById<CheckBox>(R.id.cbKind)
        val cbTsundere  = view.findViewById<CheckBox>(R.id.cbTsundere)
        val cbCold      = view.findViewById<CheckBox>(R.id.cbCold)
        val cbHonorific = view.findViewById<CheckBox>(R.id.cbHonorific)
        val cbHumorous  = view.findViewById<CheckBox>(R.id.cbHumorous)
        val cbCute      = view.findViewById<CheckBox>(R.id.cbCute)
        val etToneOther = view.findViewById<EditText>(R.id.etToneOther)

        // 상태 복원
        savedInstanceState?.let { st ->
            st.getString("previewUri")?.let { s ->
                runCatching { Uri.parse(s) }.onSuccess { previewUri = it }
            }
            storedLocalPath = st.getString("storedLocalPath")
            showPreview()
        }

        // 사진 선택
        btnPickImage.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } else {
                pickImageLegacy.launch("image/*")
            }
        }

        // MBTI 모름 체크 시 비활성화
        cbMbtiUnknown.setOnCheckedChangeListener { _, checked ->
            etMbti.isEnabled = !checked
            if (checked) etMbti.setText("")
        }

        // 저장 버튼
        btnSave.setOnClickListener {
            val name = etName.text?.toString()?.trim().orEmpty()
            if (name.isEmpty()) {
                Toast.makeText(requireContext(), "이름을 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val relation = etRelation.text?.toString()?.trim().orEmpty()
            val callMe   = etCallMe.text?.toString()?.trim().orEmpty()      // ★ 읽기
            val job      = etJob.text?.toString()?.trim().orEmpty()
            val mbti     = if (cbMbtiUnknown.isChecked) null
            else etMbti.text?.toString()?.trim()?.uppercase()?.ifEmpty { null }
            val details  = etDetails.text?.toString()?.trim().orEmpty()


            val tones = mutableListOf<String>()
            if (cbKind.isChecked)      tones += "다정함"
            if (cbTsundere.isChecked)  tones += "츤데레"
            if (cbCold.isChecked)      tones += "차가움"
            if (cbHonorific.isChecked) tones += "존대말"
            if (cbHumorous.isChecked)  tones += "유머러스"
            if (cbCute.isChecked)      tones += "애교"


            val otherTone = etToneOther.text?.toString()?.trim().orEmpty()
            if (otherTone.isNotEmpty()) tones += otherTone

            val toneDetails = otherTone.ifEmpty { null }

            val avatarPath = storedLocalPath

            val body = ApiService.AddFriendBody(
                name = name,
                avatar_uri = avatarPath,
                relation = relation.ifEmpty { null },
                call_me = callMe.ifEmpty { null },            // ★ 전송
                job = job.ifEmpty { null },
                tones = if (tones.isEmpty()) null else tones, // ← ★ 여기!
                tone_details = toneDetails,                   // ← ★ 여기!
                mbti = mbti,
                details = details.ifEmpty { null }
            )

            ApiClient.api.addFriend(body).enqueue(object : Callback<ApiService.AddFriendRes> {
                override fun onResponse(
                    call: Call<ApiService.AddFriendRes>,
                    response: Response<ApiService.AddFriendRes>
                ) {
                    val res = response.body()
                    if (response.isSuccessful && res?.ok == true) {
                        Toast.makeText(requireContext(), "친구가 추가되었습니다.", Toast.LENGTH_SHORT).show()
                        parentFragmentManager.popBackStack()
                    } else {
                        Toast.makeText(requireContext(), res?.error ?: "추가 실패", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<ApiService.AddFriendRes>, t: Throwable) {
                    Toast.makeText(requireContext(), "연결 실패: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }

    private fun showPreview() {
        storedLocalPath?.let { path ->
            val f = File(path)
            if (f.exists()) {
                ivProfile.setImageURI(Uri.fromFile(f))
                return
            }
        }
        previewUri?.let { ivProfile.setImageURI(it) }
            ?: ivProfile.setImageResource(android.R.drawable.sym_def_app_icon)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        previewUri?.let { outState.putString("previewUri", it.toString()) }
        storedLocalPath?.let { outState.putString("storedLocalPath", it) }
    }
}
