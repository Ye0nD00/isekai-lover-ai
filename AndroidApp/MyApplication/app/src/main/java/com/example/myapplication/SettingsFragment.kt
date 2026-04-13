// app/src/main/java/com/example/myapplication/SettingsFragment.kt
package com.example.myapplication

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.myapplication.theme.ThemeManager
import com.example.myapplication.theme.ThemeOption

class SettingsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_settings, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 내 프로필 설정
        view.findViewById<Button>(R.id.btnMyProfile)?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, MyProfileFragment())
                .addToBackStack(null)
                .commit()
        }

        // 테마 설정
        view.findViewById<Button>(R.id.btnTheme)?.setOnClickListener {
            showThemeDialog()
        }
    }

    private fun showThemeDialog() {
        val options = arrayOf("기본", "핑크", "다크모드")
        val current = ThemeManager.get(requireContext()).ordinal

        AlertDialog.Builder(requireContext())
            .setTitle("테마 선택")
            .setSingleChoiceItems(options, current) { dialog, which ->
                val selected = when (which) {
                    1 -> ThemeOption.PINK
                    2 -> ThemeOption.DARK
                    else -> ThemeOption.DEFAULT
                }
                // 저장
                ThemeManager.set(requireContext(), selected)

                // 즉시 반영
                dialog.dismiss()
                requireActivity().recreate()
            }
            .setNegativeButton("취소", null)
            .show()
    }
}
