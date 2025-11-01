package com.example.adminwavesoffood

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.adminwavesoffood.databinding.ActivityUpdateItemBinding
import com.google.firebase.database.DatabaseReference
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

class UpdateItemActivity : AppCompatActivity() {

    // Cloudinary config (giống AddItemActivity)
    private val CLD_CLOUD_NAME = "dxkvxabdx"
    private val CLD_UNSIGNED_PRESET = "waves_of_food"

    private lateinit var database: FirebaseDatabase
    private lateinit var refMenu: DatabaseReference

    private val binding: ActivityUpdateItemBinding by lazy {
        ActivityUpdateItemBinding.inflate(layoutInflater)
    }

    private var itemKey: String = ""
    private var currentImageUrl: String? = null
    private var pickedImageUri: Uri? = null

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pickedImageUri = uri
            binding.imgSelectImage.setImageURI(uri) // preview ảnh mới
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        database = FirebaseDatabase.getInstance()
        refMenu = database.reference.child("menu")

        // Nhận dữ liệu từ Intent
        itemKey = intent.getStringExtra("ITEM_KEY") ?: ""
        val initName = intent.getStringExtra("ITEM_NAME") ?: ""
        val initPrice = intent.getStringExtra("ITEM_PRICE") ?: ""
        val initImage = intent.getStringExtra("ITEM_IMAGE") ?: ""
        val initDesc = intent.getStringExtra("ITEM_DESC") ?: ""
        val initIngredient = intent.getStringExtra("ITEM_INGREDIENT") ?: ""

        currentImageUrl = initImage

        if (itemKey.isBlank()) {
            Toast.makeText(this, "Thiếu ITEM_KEY", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Hiển thị dữ liệu lên UI
        binding.edtFoodName.setText(initName)
        binding.edtFoodPrice.setText(initPrice)
        binding.edtFoodShortDescription.setText(initDesc)
        binding.edtFoodIngredient.setText(initIngredient)

        if (initImage.isNotBlank()) {
            Glide.with(this).load(initImage).into(binding.imgSelectImage)
        }

        // Chọn ảnh mới (Cloudinary)
        binding.imgSelectImage.setOnClickListener {
            pickImage.launch("image/*")
        }

        // Update
        binding.btnUpdateItem.setOnClickListener {
            updateItem()
        }

        // Back nếu có
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun updateItem() {
        val newName = binding.edtFoodName.text?.toString()?.trim().orEmpty()
        val newPrice = binding.edtFoodPrice.text?.toString()?.trim().orEmpty()
        val newDesc = binding.edtFoodShortDescription.text?.toString()?.trim().orEmpty()
        val newIngredient = binding.edtFoodIngredient.text?.toString()?.trim().orEmpty()

        if (newName.isBlank() || newPrice.isBlank()) {
            Toast.makeText(this, "Tên và giá không được để trống", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnUpdateItem.isEnabled = false

        val selectedUri = pickedImageUri
        if (selectedUri != null) {
            // Có chọn ảnh mới -> upload Cloudinary trước
            lifecycleScope.launch {
                try {
                    val imageUrl = uploadImageToCloudinary(selectedUri)
                        ?: throw IllegalStateException("Upload ảnh thất bại")
                    pushUpdateToDatabase(newName, newPrice, newDesc, newIngredient, imageUrl)
                } catch (e: Exception) {
                    Toast.makeText(this@UpdateItemActivity, "Lỗi: ${e.message}", Toast.LENGTH_LONG).show()
                    binding.btnUpdateItem.isEnabled = true
                }
            }
        } else {
            // Không đổi ảnh -> dùng link cũ
            pushUpdateToDatabase(newName, newPrice, newDesc, newIngredient, currentImageUrl)
        }
    }

    // --- Upload ảnh Cloudinary (copy từ AddItemActivity, giữ nguyên logic) ---
    private suspend fun uploadImageToCloudinary(imageUri: Uri): String? = withContext(Dispatchers.IO) {
        val input = contentResolver.openInputStream(imageUri) ?: return@withContext null
        val original = BitmapFactory.decodeStream(input)
        input.close()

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
            if (!resp.isSuccessful) return@withContext null
            val respStr = resp.body?.string().orEmpty()
            val json = JSONObject(respStr)
            json.optString("secure_url", null)
        }
    }
    // --- End upload Cloudinary ---

    private fun pushUpdateToDatabase(
        name: String,
        price: String,
        desc: String,
        ingredient: String,
        imageUrl: String?
    ) {
        val updates = hashMapOf<String, Any?>(
            "foodName" to name,
            "foodPrice" to price,
            "foodDescription" to desc,
            "foodIngredient" to ingredient,
            "foodImage" to imageUrl
        )

        refMenu.child(itemKey).updateChildren(updates)
            .addOnCompleteListener { task ->
                binding.btnUpdateItem.isEnabled = true
                if (task.isSuccessful) {
                    setResult(Activity.RESULT_OK)
                    Toast.makeText(this, "Cập nhật thành công", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, "Cập nhật thất bại", Toast.LENGTH_SHORT).show()
                }
            }
    }
}
