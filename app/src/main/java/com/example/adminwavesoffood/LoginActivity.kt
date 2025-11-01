@file:Suppress("DEPRECATION")

package com.example.adminwavesoffood

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.adminwavesoffood.databinding.ActivityLoginBinding
import com.example.adminwavesoffood.model.UserModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.database

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: DatabaseReference
    private lateinit var googleSignInClient: GoogleSignInClient

    // Bật = tự tạo hồ sơ admin tối thiểu khi đăng nhập Google lần đầu (có thể tắt để siết quyền)
    private val ALLOW_AUTO_CREATE_ADMIN_FOR_GOOGLE = true

    private val binding: ActivityLoginBinding by lazy {
        ActivityLoginBinding.inflate(layoutInflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        // Firebase
        auth = Firebase.auth
        database = Firebase
            .database("https://waves-of-food-d1318-default-rtdb.asia-southeast1.firebasedatabase.app/")
            .reference

        // Google Sign-In
        val googleSignInOptions = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, googleSignInOptions)

        // Đi tới SignUp
        binding.btnToLogin.setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
        }

        // Nút Login (email/password)
        binding.btnLogin.setOnClickListener {
            val email = binding.edtEmail.text?.toString()?.trim().orElseEmpty()
            val password = binding.edtPassword.text?.toString()?.trim().orElseEmpty()

            if (!validateEmailPassword(email, password)) return@setOnClickListener
            setLoading(true)
            signInWithEmail(email, password)
        }

        // Google Sign-In
        binding.btnGoogle.setOnClickListener {
            setLoading(true)
            val signIntent = googleSignInClient.signInIntent
            launcher.launch(signIntent)
        }
    }

    // Đăng nhập email/password
    private fun signInWithEmail(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    setLoading(false)
                    Toast.makeText(
                        this,
                        task.exception?.localizedMessage ?: "Authentication failed",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@addOnCompleteListener
                }
                // Sau khi đăng nhập thành công -> kiểm tra quyền admin
                checkAdminAndProceed(
                    onAllowed = {
                        Toast.makeText(this, "Login Successfully", Toast.LENGTH_SHORT).show()
                        goToMain()
                    },
                    onDenied = {
                        // Không có quyền admin
                        auth.signOut()
                        Toast.makeText(this, "Tài khoản không có quyền admin", Toast.LENGTH_LONG).show()
                    }
                )
            }
    }

    // Google Sign-In result
    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            setLoading(false)
            Toast.makeText(this, "Google Sign-in failed", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }

        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        if (!task.isSuccessful) {
            setLoading(false)
            Toast.makeText(this, "Google Sign-in failed", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }

        val account: GoogleSignInAccount? = task.result
        val credential = GoogleAuthProvider.getCredential(account?.idToken, null)

        auth.signInWithCredential(credential).addOnCompleteListener { authTask ->
            if (!authTask.isSuccessful) {
                setLoading(false)
                Toast.makeText(
                    this,
                    authTask.exception?.localizedMessage ?: "Google Sign-in failed",
                    Toast.LENGTH_SHORT
                ).show()
                return@addOnCompleteListener
            }

            // Kiểm tra quyền admin. Nếu chưa có hồ sơ:
            checkAdminAndProceed(
                onAllowed = {
                    Toast.makeText(this, "Successfully sign-in with Google", Toast.LENGTH_SHORT).show()
                    goToMain()
                },
                onDenied = {
                    if (ALLOW_AUTO_CREATE_ADMIN_FOR_GOOGLE) {
                        // Tự tạo hồ sơ admin tối thiểu (lần đầu đăng nhập Google)
                        saveAdminProfileIfNew {
                            Toast.makeText(this, "Created admin profile", Toast.LENGTH_SHORT).show()
                            goToMain()
                        }
                    } else {
                        auth.signOut()
                        Toast.makeText(this, "Tài khoản Google chưa được cấp quyền admin", Toast.LENGTH_LONG).show()
                    }
                }
            )
        }
    }

    /**
     * Kiểm tra node admins/{uid}:
     * - Có -> cho vào
     * - Không -> gọi onDenied
     */
    private fun checkAdminAndProceed(onAllowed: () -> Unit, onDenied: () -> Unit) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            setLoading(false)
            onDenied()
            return
        }
        database.child("admins").child(uid).get()
            .addOnSuccessListener { snap ->
                setLoading(false)
                if (snap.exists()) onAllowed() else onDenied()
            }
            .addOnFailureListener {
                setLoading(false)
                Toast.makeText(this, "Không kiểm tra được quyền admin. Thử lại.", Toast.LENGTH_SHORT).show()
            }
    }

    // Lưu hồ sơ admin nếu chưa có (dùng cho Google khi ALLOW_AUTO_CREATE_ADMIN_FOR_GOOGLE = true)
    private fun saveAdminProfileIfNew(onDone: () -> Unit) {
        val uid = auth.currentUser?.uid ?: return onDone()
        val cu = auth.currentUser
        val user = UserModel(
            name = cu?.displayName,
            nameOfRestaurant = null,
            email = cu?.email,
            password = null,   // KHÔNG lưu password ở Login
            address = null,
            phone = null
        )
        database.child("admins").child(uid).get()
            .addOnSuccessListener { snap ->
                if (!snap.exists()) {
                    database.child("admins").child(uid).setValue(user)
                        .addOnCompleteListener { onDone() }
                } else {
                    onDone()
                }
            }
            .addOnFailureListener { onDone() }
    }

    // Auto vào Main nếu đã đăng nhập -> vẫn cần check quyền admin
    override fun onStart() {
        super.onStart()
        val currentUser = auth.currentUser ?: return
        setLoading(true)
        checkAdminAndProceed(
            onAllowed = { goToMain() },
            onDenied = {
                setLoading(false)
                // Ở đây không signOut để người dùng còn bấm lại Google/Email khác
            }
        )
    }

    // Điều hướng vào Main và xóa back stack
    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    // ---- Helpers ----
    private fun String?.orElseEmpty(): String = this ?: ""

    private fun validateEmailPassword(email: String, password: String): Boolean {
        if (email.isBlank() || password.isBlank()) {
            Toast.makeText(this, "Please fill all details", Toast.LENGTH_SHORT).show()
            return false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Email không hợp lệ", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun setLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.btnGoogle.isEnabled = !loading
        binding.btnToLogin.isEnabled = !loading
    }
}
