package com.example.uniconsult.ui.auth

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.MainActivity
import com.example.uniconsult.R
import com.example.uniconsult.data.repository.UserRepository
import com.example.uniconsult.databinding.ActivityLoginBinding
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val userRepository = UserRepository()
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    private val googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                firebaseAuthWithGoogle(account.idToken!!)
            } catch (e: ApiException) {
                Toast.makeText(this, "Google sign in failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // Configure Google Sign In
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        // Clear error text dynamically when user starts typing
        binding.etEmail.doAfterTextChanged {
            binding.tilEmail.error = null
        }
        binding.etPassword.doAfterTextChanged {
            binding.tilPassword.error = null
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            
            var isValid = true

            if (email.isEmpty()) {
                binding.tilEmail.error = "Email is required"
                isValid = false
            } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.tilEmail.error = "Please enter a valid email address"
                isValid = false
            }

            if (password.isEmpty()) {
                binding.tilPassword.error = "Password is required"
                isValid = false
            }
            
            if (!isValid) return@setOnClickListener
            
            binding.btnLogin.isEnabled = false
            
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    binding.btnLogin.isEnabled = true
                    if (task.isSuccessful) {
                        routeUser(auth.currentUser?.uid ?: "")
                    } else {
                        Toast.makeText(baseContext, "Authentication failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                    }
                }
        }

        binding.btnGoogle.setOnClickListener {
            val signInIntent = googleSignInClient.signInIntent
            googleSignInLauncher.launch(signInIntent)
        }

        binding.btnPhone.setOnClickListener {
            startActivity(Intent(this, PhoneAuthActivity::class.java))
        }

        binding.tvNoAccount.setOnClickListener {
            val intent = Intent(this, SignupActivity::class.java)
            startActivity(intent)
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    routeUser(auth.currentUser?.uid ?: "")
                } else {
                    Toast.makeText(this, "Firebase Auth Failed", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun routeUser(uid: String) {
        lifecycleScope.launch {
            try {
                val user = userRepository.getUser(uid)
                if (user != null) {
                    if (user.role.isEmpty()) {
                        startActivity(Intent(this@LoginActivity, RoleSelectionActivity::class.java))
                    } else if (user.role == "doctor") {
                        if (user.profileComplete) {
                            startActivity(Intent(this@LoginActivity, com.example.uniconsult.ui.doctor.DoctorDashboardActivity::class.java))
                        } else {
                            val docSnapshot = FirebaseFirestore.getInstance()
                                .collection("doctors").document(uid).get().await()
                            if (docSnapshot.exists()) {
                                startActivity(Intent(this@LoginActivity, DoctorProfileSetupActivity::class.java))
                            } else {
                                startActivity(Intent(this@LoginActivity, DoctorSignupActivity::class.java))
                            }
                        }
                    } else { // patient
                        if (user.profileComplete) {
                            startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                        } else {
                            startActivity(Intent(this@LoginActivity, ProfileSetupActivity::class.java))
                        }
                    }
                } else {
                    // Create base doc and open role selection
                    FirebaseFirestore.getInstance().collection("users").document(uid).set(
                        mapOf(
                            "uid" to uid,
                            "email" to (auth.currentUser?.email ?: ""),
                            "name" to (auth.currentUser?.displayName ?: ""),
                            "phone" to (auth.currentUser?.phoneNumber ?: ""),
                            "role" to "",
                            "profileComplete" to false
                        )
                    ).await()
                    startActivity(Intent(this@LoginActivity, RoleSelectionActivity::class.java))
                }
                finish()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@LoginActivity, "Routing failed", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
