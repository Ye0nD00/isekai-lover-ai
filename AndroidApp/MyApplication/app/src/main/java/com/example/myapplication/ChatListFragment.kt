package com.example.myapplication

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

class ChatListFragment : Fragment() {
    private lateinit var rv: RecyclerView
    private val adapter = ChatSummaryAdapter { s -> openRoom(s) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_chat_list, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        rv = view.findViewById(R.id.rvChatList)
        rv.adapter = adapter
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.addItemDecoration(
            DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL)
        )

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                ChatRepository.getSummariesFlow().collect { list ->
                    adapter.submit(list)
                }
            }
        }
    }

    private fun openRoom(s: ChatSummary) {
        val frag = ChatRoomFragment.newInstance(s.friendId, s.friendName, s.avatarUri)
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, frag)
            .addToBackStack(null)
            .commit()
    }
}

/** 어댑터 */
private class ChatSummaryAdapter(
    val onClick: (ChatSummary) -> Unit
) : RecyclerView.Adapter<ChatSummaryVH>() {

    private val items = mutableListOf<ChatSummary>()

    fun submit(list: List<ChatSummary>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatSummaryVH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_summary, parent, false)
        return ChatSummaryVH(v, onClick)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: ChatSummaryVH, position: Int) =
        holder.bind(items[position])
}

private class ChatSummaryVH(
    v: View,
    val onClick: (ChatSummary) -> Unit
) : RecyclerView.ViewHolder(v) {

    private val iv: ImageView = v.findViewById(R.id.ivAvatar)
    private val tvName: TextView = v.findViewById(R.id.tvName)
    private val tvLast: TextView = v.findViewById(R.id.tvLastMsg)
    private val tvTime: TextView = v.findViewById(R.id.tvTime)
    private val fmt = SimpleDateFormat("M/d a h:mm", Locale.getDefault())

    fun bind(s: ChatSummary) {
        tvName.text = s.friendName
        tvLast.text = s.lastMessage
        tvTime.text = fmt.format(Date(s.lastTimeMillis))
        loadAvatar(iv, s.avatarUri)
        itemView.setOnClickListener { onClick(s) }
    }

    private fun loadAvatar(view: ImageView, avatar: String?) {
        if (avatar.isNullOrBlank()) {
            view.setImageResource(android.R.drawable.sym_def_app_icon)
            return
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
