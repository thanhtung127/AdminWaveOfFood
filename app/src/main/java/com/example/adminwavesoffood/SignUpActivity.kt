@file:Suppress("DEPRECATION")

package com.example.adminwavesoffood

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.adminwavesoffood.databinding.ActivitySignUpBinding
import com.example.adminwavesoffood.model.UserModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.auth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.database

class SignUpActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: DatabaseReference

    private val binding: ActivitySignUpBinding by lazy {
        ActivitySignUpBinding.inflate(layoutInflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        // Firebase
        auth = Firebase.auth
        database = Firebase
            .database("https://waves-of-food-d1318-default-rtdb.asia-southeast1.firebasedatabase.app/")
            .reference

        // Location dropdown
        val locationList = arrayOf(
            "Ba Đình","Cầu Giấy","Đống Đa","Hai Bà Trưng","Hoàn Kiếm",
            "Hoàng Mai","Long Biên","Hà Đông","Thanh Xuân","Tây Hồ",
            "Nam Từ Liêm","Bắc Từ Liêm"
        )
        binding.listOfLocation.apply {
            setAdapter(
                ArrayAdapter(
                    this@SignUpActivity,
                    android.R.layout.simple_dropdown_item_1line,
                    locationList
                )
            )
            // Mở dropdown ngay khi người dùng chạm vào
            setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) showDropDown()
            }
        }

        // Đi tới Login
        binding.btnToLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }

        // Tạo tài khoản admin
        binding.btnCreateAccount.setOnClickListener { onCreateAccountClicked() }
    }

    private fun onCreateAccountClicked() {
        val name = binding.edtName.text?.toString()?.trim().orEmpty()
        val restaurantName = binding.edtRestaurantName.text?.toString()?.trim().orEmpty()
        val email = binding.edtEmail.text?.toString()?.trim().orEmpty()
        val password = binding.edtPassword.text?.toString()?.trim().orEmpty()
        val address = binding.listOfLocation.text?.toString()?.trim().takeIf { !it.isNullOrBlank() }
        val phone: String? = null

        // Validate đơn giản + rõ ràng
        if (name.isBlank() || restaurantName.isBlank() || email.isBlank() || password.isBlank()) {
            Toast.makeText(this, "Please fill all details", Toast.LENGTH_SHORT).show()
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Email không hợp lệ", Toast.LENGTH_SHORT).show()
            return
        }
        if (password.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                setLoading(false)

                if (!task.isSuccessful) {
                    val ex = task.exception
                    val message = when (ex) {
                        is FirebaseAuthUserCollisionException -> "Email đã được đăng ký"
                        else -> ex?.localizedMessage ?: "Account Creation Failed"
                    }
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    Log.d("AdminSignUp", "createAccount: Failure", ex)
                    return@addOnCompleteListener
                }


                // Lưu hồ sơ admin vào Realtime Database: admins/{uid}
                saveAdminProfile(
                    name = name,
                    restaurantName = restaurantName,
                    email = email,
                    password = password,
                    address = address,
                    phone = phone
                )

                Toast.makeText(
                    this,
                    "Account created. You can log in now.",
                    Toast.LENGTH_LONG
                ).show()

                // Điều hướng về Login và xoá back stack
                startActivity(Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
            }
    }

    private fun saveAdminProfile(
        name: String?,
        restaurantName: String?,
        email: String?,
        password: String?,
        address: String?,
        phone: String?
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val user = UserModel(
            name = name,
            nameOfRestaurant = restaurantName,
            email = email,
            password = password,
            address = address,
            phone = phone
        )
        database.child("admins").child(uid).setValue(user)
    }

    private fun setLoading(loading: Boolean) {
        binding.btnCreateAccount.isEnabled = !loading
    }
}
