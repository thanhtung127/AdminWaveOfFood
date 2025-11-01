@file:Suppress("DEPRECATION")

package com.example.adminwavesoffood

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.adminwavesoffood.databinding.ActivityCreatUserBinding
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class CreatUserActivity : AppCompatActivity() {

    private val binding: ActivityCreatUserBinding by lazy {
        ActivityCreatUserBinding.inflate(layoutInflater)
    }

    private lateinit var db: DatabaseReference
    private lateinit var defaultAuth: FirebaseAuth
    private lateinit var secondaryAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        db = FirebaseDatabase
            .getInstance("https://waves-of-food-d1318-default-rtdb.asia-southeast1.firebasedatabase.app/")
            .reference
        defaultAuth = FirebaseAuth.getInstance()

        // secondary auth để không làm mất phiên admin
        val secondaryApp = try {
            FirebaseApp.getInstance("Secondary")
        } catch (_: IllegalStateException) {
            FirebaseApp.initializeApp(this, FirebaseApp.getInstance().options, "Secondary")!!
        }
        secondaryAuth = FirebaseAuth.getInstance(secondaryApp)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnCreateAccount.setOnClickListener {
            val name = binding.edtName.text.toString().trim()
            val email = binding.edtEmail.text.toString().trim()
            val pass = binding.edtPassword.text.toString().trim()

            if (name.isBlank() || email.isBlank() || pass.isBlank()) {
                toast("Please fill all details"); return@setOnClickListener
            }
            if (pass.length < 6) {
                toast("Password must be at least 6 characters"); return@setOnClickListener
            }

            createUserForCustomer(name, email, pass)
        }
    }

    private fun createUserForCustomer(name: String, email: String, password: String) {
        binding.btnCreateAccount.isEnabled = false

        secondaryAuth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    binding.btnCreateAccount.isEnabled = true
                    toast(task.exception?.localizedMessage ?: "Create user failed")
                    return@addOnCompleteListener
                }

                val uid = secondaryAuth.currentUser?.uid
                if (uid == null) {
                    binding.btnCreateAccount.isEnabled = true
                    toast("Create user failed: uid is null")
                    return@addOnCompleteListener
                }

                val profile = mapOf(
                    "name" to name,
                    "email" to email,
                )

                db.child("users").child(uid).setValue(profile)
                    .addOnCompleteListener { saveTask ->
                        // không giữ đăng nhập của user mới tạo
                        secondaryAuth.signOut()
                        binding.btnCreateAccount.isEnabled = true

                        if (saveTask.isSuccessful) {
                            toast("User created successfully")
                            finish()
                        } else {
                            toast(saveTask.exception?.localizedMessage ?: "Saved profile failed")
                        }
                    }
            }
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
