package com.example.myapplication

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class ChatAdapter : ListAdapter<ChatMessage, RecyclerView.ViewHolder>(DIFF) {

    companion object {
        private const val LEFT = 0
        private const val RIGHT = 1

        val DIFF = object : DiffUtil.ItemCallback<ChatMessage>() {
            override fun areItemsTheSame(old: ChatMessage, new: ChatMessage) = old.id == new.id
            override fun areContentsTheSame(old: ChatMessage, new: ChatMessage) = old == new
        }
    }

    override fun getItemViewType(position: Int): Int =
        if (getItem(position).fromMe) RIGHT else LEFT

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return if (viewType == RIGHT) {
            RightVH(inf.inflate(R.layout.item_message_right, parent, false))
        } else {
            LeftVH(inf.inflate(R.layout.item_message_left, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val m = getItem(position)
        val time = SimpleDateFormat("a h:mm", Locale.getDefault()).format(Date(m.timeMillis))
        when (holder) {
            is RightVH -> {
                holder.tvMsg.text = m.text
                holder.tvTime.text = time
            }
            is LeftVH -> {
                holder.tvMsg.text = m.text
                holder.tvTime.text = time
            }
        }
    }

    class LeftVH(v: View) : RecyclerView.ViewHolder(v) {
        val tvMsg: TextView = v.findViewById(R.id.tvMsg)
        val tvTime: TextView = v.findViewById(R.id.tvTime)
    }
    class RightVH(v: View) : RecyclerView.ViewHolder(v) {
        val tvMsg: TextView = v.findViewById(R.id.tvMsg)
        val tvTime: TextView = v.findViewById(R.id.tvTime)
    }
}
