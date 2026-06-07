package com.example.uniconsult.ui.auth

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest

object CloudinaryUploader {

    // IMPORTANT: Replace CLOUD_NAME and API_KEY with your credentials if they differ.
    private const val CLOUD_NAME = "dtxsqp23m" // Placeholder / Default cloud name
    private const val API_KEY = "346519159982464" // Placeholder / Default API key
    private const val API_SECRET = "-X6YcNMHWleM9edO6-NyJDybMJc" // Your secret key

    suspend fun uploadImage(context: Context, imageUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            // Read Uri bytes
            val bytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: return@withContext null

            val timestamp = System.currentTimeMillis() / 1000
            val signature = calculateSignature(timestamp, API_SECRET)

            val client = OkHttpClient()
            val mediaType = "image/jpeg".toMediaTypeOrNull()
            val imageRequestBody = bytes.toRequestBody(mediaType)

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", "avatar.jpg", imageRequestBody)
                .addFormDataPart("api_key", API_KEY)
                .addFormDataPart("timestamp", timestamp.toString())
                .addFormDataPart("signature", signature)
                .build()

            val request = Request.Builder()
                .url("https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val responseBody = response.body?.string() ?: return@withContext null
                    val jsonObject = JSONObject(responseBody)
                    return@withContext jsonObject.optString("secure_url", null)
                } else {
                    val errorBody = response.body?.string()
                    System.err.println("Cloudinary Upload Failed: $errorBody")
                    return@withContext null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }

    private fun calculateSignature(timestamp: Long, apiSecret: String): String {
        val stringToSign = "timestamp=$timestamp$apiSecret"
        val md = MessageDigest.getInstance("SHA-1")
        val bytes = md.digest(stringToSign.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
