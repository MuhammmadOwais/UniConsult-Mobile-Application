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
import com.example.uniconsult.databinding.ActivitySignupBinding
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    private val googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                firebaseAuthWithGoogle(account.idToken!!)
            } catch (e: ApiException) {
                Toast.makeText(this, "Google sign up failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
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
        binding.etConfirmPassword.doAfterTextChanged {
            binding.tilConfirmPassword.error = null
        }

        binding.btnSignup.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirmPassword = binding.etConfirmPassword.text.toString().trim()
            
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
            } else if (password.length < 6) {
                binding.tilPassword.error = "Password must be at least 6 characters"
                isValid = false
            }

            if (confirmPassword.isEmpty()) {
                binding.tilConfirmPassword.error = "Please confirm your password"
                isValid = false
            } else if (password != confirmPassword) {
                binding.tilConfirmPassword.error = "Passwords do not match"
                isValid = false
            }

            if (!isValid) return@setOnClickListener
            
            binding.btnSignup.isEnabled = false
            
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    binding.btnSignup.isEnabled = true
                    if (task.isSuccessful) {
                        initializeUserAndRoute(auth.currentUser?.uid ?: "")
                    } else {
                        Toast.makeText(baseContext, "Signup failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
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

        binding.tvAlreadyHaveAccount.setOnClickListener {
            finish() // Go back to Login
        }

        binding.tvRegisterAsDoctor.setOnClickListener {
            startActivity(Intent(this, DoctorSignupActivity::class.java))
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    initializeUserAndRoute(auth.currentUser?.uid ?: "")
                } else {
                    Toast.makeText(this, "Firebase Auth Failed", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun initializeUserAndRoute(uid: String) {
        lifecycleScope.launch {
            try {
                FirebaseFirestore.getInstance().collection("users").document(uid).set(
                    mapOf(
                        "uid" to uid,
                        "email" to (auth.currentUser?.email ?: ""),
                        "name" to (auth.currentUser?.displayName ?: ""),
                        "phone" to (auth.currentUser?.phoneNumber ?: ""),
                        "role" to "",
                        "profileComplete" to false
                    ),
                    SetOptions.merge()
                ).await()

                startActivity(Intent(this@SignupActivity, RoleSelectionActivity::class.java))
                finish()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@SignupActivity, "Error initializing user session", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
