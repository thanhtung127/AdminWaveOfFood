package com.example.adminwavesoffood

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.example.adminwavesoffood.databinding.ActivityAddItemBinding
import com.example.adminwavesoffood.model.AllMenu
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class AddItemActivity : AppCompatActivity() {

    // Cloudinary config
    private val CLD_CLOUD_NAME = "dxkvxabdx"
    private val CLD_UNSIGNED_PRESET = "waves_of_food"

    // Food item Details
    private lateinit var foodName: String
    private lateinit var foodPrice: String
    private lateinit var foodDescription: String
    private lateinit var foodIngredient: String
    private var foodImageUri: Uri? = null

    // Firebase
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    private val binding: ActivityAddItemBinding by lazy {
        ActivityAddItemBinding.inflate(layoutInflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        // initialize Firebase
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        // Add item
        binding.btnAddItem.setOnClickListener {
            foodName = binding.edtFoodName.text.toString().trim()
            foodPrice = binding.edtFoodPrice.text.toString().trim()
            foodDescription = binding.edtFoodShortDescription.text.toString().trim()
            foodIngredient = binding.edtFoodIngredient.text.toString().trim()

            if (foodName.isBlank() || foodPrice.isBlank() || foodDescription.isBlank() || foodIngredient.isBlank()) {
                Toast.makeText(this, "Fill all details", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (foodImageUri == null) {
                Toast.makeText(this, "Please select an image", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnAddItem.isEnabled = false
            uploadData() // sẽ tự xử lý upload Cloudinary + lưu DB + hiển thị kết quả
        }

        // Back
        binding.btnBack.setOnClickListener { finish() }

        // Pick image
        binding.imgSelectImage.setOnClickListener { pickImage.launch("image/*") }
    }

    /**
     * Upload ảnh lên Cloudinary, lấy secure_url, sau đó lưu AllMenu vào Realtime Database.
     */
    private fun uploadData() {
        val menuRef = database.getReference("menu")
        val newItemKey = menuRef.push().key

        val imageUri = foodImageUri
        if (imageUri == null) {
            Toast.makeText(this, "Please select an image", Toast.LENGTH_SHORT).show()
            binding.btnAddItem.isEnabled = true
            return
        }

        lifecycleScope.launch {
            try {
                // 1) Upload ảnh lên Cloudinary
                val imageUrl = uploadImageToCloudinary(imageUri)
                    ?: throw IllegalStateException("Upload failed: secure_url is null")

                // 2) Tạo item với link ảnh Cloudinary
                val newItem = AllMenu(
                    newItemKey,
                    foodName = foodName,
                    foodPrice = foodPrice,
                    foodDescription = foodDescription,
                    foodIngredient = foodIngredient,
                    foodImage = imageUrl
                )

                // 3) Lưu vào Realtime Database
                if (newItemKey == null) {
                    throw IllegalStateException("Cannot create database key")
                }

                menuRef.child(newItemKey).setValue(newItem)
                    .addOnSuccessListener {
                        Toast.makeText(this@AddItemActivity, "Item Add Successfully", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this@AddItemActivity, "Data upload failed", Toast.LENGTH_SHORT).show()
                        binding.btnAddItem.isEnabled = true
                    }

            } catch (e: Exception) {
                Toast.makeText(this@AddItemActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                binding.btnAddItem.isEnabled = true
            }
        }
    }

    /**
     * Thực hiện trong IO thread:
     * - Đọc ảnh từ Uri
     * - (tùy chọn) resize + nén JPEG để giảm dung lượng
     * - Gửi multipart tới Cloudinary (unsigned preset)
     * - Trả về secure_url
     */
    private suspend fun uploadImageToCloudinary(imageUri: Uri): String? = withContext(Dispatchers.IO) {
        // Đọc ảnh
        val input = contentResolver.openInputStream(imageUri) ?: return@withContext null
        val original = BitmapFactory.decodeStream(input)
        input.close()

        // Resize cạnh dài tối đa 1080 (có thể bỏ nếu muốn giữ nguyên)
        val w = original.width
        val h = original.height
        val maxEdge = 1080f
        val scale = if (w > h) maxEdge / w else maxEdge / h
        val resized: Bitmap = if (scale < 1f)
            Bitmap.createScaledBitmap(original, (w * scale).toInt(), (h * scale).toInt(), true)
        else
            original

        val bos = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 80, bos)
        val bytes = bos.toByteArray()

        val url = "https://api.cloudinary.com/v1_1/$CLD_CLOUD_NAME/image/upload"

        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", CLD_UNSIGNED_PRESET)
            .addFormDataPart(
                "file",
                "menu.jpg",
                bytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
            )
            .build()

        val request = Request.Builder().url(url).post(body).build()
        val client = OkHttpClient()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                // Trả null để báo lỗi
                return@withContext null
            }
            val respStr = resp.body?.string().orEmpty()
            val json = JSONObject(respStr)
            json.optString("secure_url", null)
        }
    }

    // Picker ảnh
    val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            binding.imgSelectImage.setImageURI(uri)
            foodImageUri = uri
        }
    }
}
