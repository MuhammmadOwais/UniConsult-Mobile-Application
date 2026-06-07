package com.example.uniconsult.ui.patient

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.databinding.ActivityAiChatBinding
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.Chat
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.launch

class AiChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiChatBinding
    private lateinit var chatAdapter: AiChatAdapter
    private lateinit var chat: Chat

    // In a production app, use BuildConfig or a secure backend for the API Key.
    private val apiKey = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener {
            finish()
        }

        chatAdapter = AiChatAdapter(mutableListOf(
            ChatMessage("Hello! I am the UniConsult AI Symptom Checker. How can I help you today?", false)
        ))
        binding.rvChat.adapter = chatAdapter

        val generativeModel = GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = apiKey,
            systemInstruction = content { text("You are a medical symptom checker assistant named UniConsult AI. You provide helpful, brief advice based on symptoms but always recommend seeing a real doctor. Keep answers under 3 sentences.") }
        )
        chat = generativeModel.startChat()

        binding.btnSend.setOnClickListener {
            val text = binding.etMessage.text.toString()
            if (text.isNotBlank()) {
                binding.etMessage.text?.clear()
                
                // Add user message to UI
                chatAdapter.addMessage(ChatMessage(text, true))
                binding.rvChat.scrollToPosition(chatAdapter.itemCount - 1)
                
                // Send to Gemini
                lifecycleScope.launch {
                    try {
                        val response = chat.sendMessage(text)
                        val aiText = response.text ?: "I'm sorry, I couldn't process that."
                        chatAdapter.addMessage(ChatMessage(aiText, false))
                        binding.rvChat.scrollToPosition(chatAdapter.itemCount - 1)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(this@AiChatActivity, "Error communicating with AI.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}
