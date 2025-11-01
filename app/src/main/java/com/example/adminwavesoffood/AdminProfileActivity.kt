package com.example.adminwavesoffood

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import com.example.adminwavesoffood.databinding.ActivityAdminProfileBinding
import com.example.adminwavesoffood.model.UserModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

@Suppress("DEPRECATION")
class AdminProfileActivity : AppCompatActivity() {
    private val binding: ActivityAdminProfileBinding by lazy {
        ActivityAdminProfileBinding.inflate(layoutInflater)
    }

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var adminReference: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()
        adminReference = database.getReference("admins")

        //Code edt k sửa được
        binding.edtName.isEnabled = false
        binding.edtAddress.isEnabled = false
        binding.edtEmail.isEnabled = false
        binding.edtPhone.isEnabled = false
        binding.edtPassword.isEnabled = false
        binding.btnSaveInformation.isEnabled = false

        var isEnable = false
        binding.btnEdit.setOnClickListener {
            isEnable =! isEnable
            binding.edtName.isEnabled = isEnable
            binding.edtAddress.isEnabled = isEnable
            binding.edtEmail.isEnabled = isEnable
            binding.edtPhone.isEnabled = isEnable
            binding.edtPassword.isEnabled = isEnable
            binding.btnSaveInformation.isEnabled = isEnable
            if (isEnable){
                binding.edtName.requestFocus()
            }
        }

        //Code btnBack
        binding.btnBack.setOnClickListener {
            finish()
        }

        //Code btnSaveInformation
        binding.btnSaveInformation.setOnClickListener {
            updateUserData()
        }

        retrieveUserData()

    }

    private fun retrieveUserData() {
        val currentUserUid = auth.currentUser?.uid
        if (currentUserUid != null){
            val userReference = adminReference.child(currentUserUid)

            userReference.addListenerForSingleValueEvent(object : ValueEventListener{
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()){
                        var ownerName = snapshot.child("name").getValue()
                        var email = snapshot.child("email").getValue()
                        var password = snapshot.child("password").getValue()
                        var address = snapshot.child("address").getValue()
                        var phone = snapshot.child("phone").getValue()

                        setDataToTextView(ownerName,email,password,address,phone)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    TODO("Not yet implemented")
                }

            })
        }
    }
    private fun setDataToTextView(
        ownerName: Any?,
        email: Any?,
        password: Any?,
        address: Any?,
        phone: Any?
    ) {
        binding.edtName.setText(ownerName.toString())
        binding.edtEmail.setText(email.toString())
        binding.edtPassword.setText(password.toString())
        binding.edtPhone.setText(phone.toString())
        binding.edtAddress.setText(address.toString())
    }

    private fun updateUserData() {
        var updateName = binding.edtName.text.toString()
        var updateEmail = binding.edtEmail.text.toString()
        var updatePassword = binding.edtPassword.text.toString()
        var updateAddress = binding.edtAddress.text.toString()
        var updatePhone = binding.edtPhone.text.toString()
        val currentUserUid = auth.currentUser?.uid
        if (currentUserUid!= null){
            val userReference = adminReference.child(currentUserUid)
            userReference.child("name").setValue(updateName)
            userReference.child("email").setValue(updateEmail)
            userReference.child("password").setValue(updatePassword)
            userReference.child("address").setValue(updateAddress)
            userReference.child("phone").setValue(updatePhone)

            Toast.makeText(this, "Profile Updates Successfully", Toast.LENGTH_SHORT).show()
            // update the email and password for firebase auth
            auth.currentUser?.updateEmail(updateEmail)
            auth.currentUser?.updatePassword(updatePassword)
        }else{
            Toast.makeText(this, "Profile Updates Failed", Toast.LENGTH_SHORT).show()
        }
    }
}