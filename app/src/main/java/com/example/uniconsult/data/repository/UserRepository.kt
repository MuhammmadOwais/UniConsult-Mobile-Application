package com.example.uniconsult.data.repository

import com.example.uniconsult.data.model.UserModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class UserRepository {
    private val db = FirebaseFirestore.getInstance()
    private val usersCollection = db.collection("users")

    suspend fun saveUser(user: UserModel): Boolean {
        return try {
            usersCollection.document(user.uid).set(user).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun getUser(uid: String): UserModel? {
        return try {
            val snapshot = usersCollection.document(uid).get().await()
            snapshot.toObject(UserModel::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
