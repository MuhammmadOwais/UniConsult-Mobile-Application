package com.example.uniconsult.ui.patient

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.uniconsult.R
import com.example.uniconsult.databinding.ItemChatMessageBinding

data class ChatMessage(val text: String, val isUser: Boolean)

class AiChatAdapter(private val messages: MutableList<ChatMessage>) :
    RecyclerView.Adapter<AiChatAdapter.ChatViewHolder>() {

    inner class ChatViewHolder(val binding: ItemChatMessageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: ChatMessage) {
            binding.tvMessage.text = message.text
            
            val layoutParams = binding.cvMessage.layoutParams as LinearLayout.LayoutParams
            if (message.isUser) {
                layoutParams.gravity = android.view.Gravity.END
                binding.cvMessage.setCardBackgroundColor(ContextCompat.getColor(binding.root.context, R.color.primaryColor))
                binding.tvMessage.setTextColor(ContextCompat.getColor(binding.root.context, android.R.color.white))
            } else {
                layoutParams.gravity = android.view.Gravity.START
                binding.cvMessage.setCardBackgroundColor(ContextCompat.getColor(binding.root.context, android.R.color.white))
                binding.tvMessage.setTextColor(ContextCompat.getColor(binding.root.context, android.R.color.black))
            }
            binding.cvMessage.layoutParams = layoutParams
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val binding = ItemChatMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ChatViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        holder.bind(messages[position])
    }

    override fun getItemCount(): Int = messages.size

    fun addMessage(message: ChatMessage) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }
}
