package com.example.adminwavesoffood

import android.app.Activity
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.adminwavesoffood.adapter.MenuItemApdapter
import com.example.adminwavesoffood.databinding.ActivityAllItemBinding
import com.example.adminwavesoffood.model.AllMenu
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class AllItemActivity : AppCompatActivity() {
    private lateinit var databaseReference: DatabaseReference
    private lateinit var database: FirebaseDatabase
    private val menuItems: ArrayList<AllMenu> = ArrayList()

    private val binding: ActivityAllItemBinding by lazy {
        ActivityAllItemBinding.inflate(layoutInflater)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        databaseReference = FirebaseDatabase.getInstance().reference
        retrieveMenuItem()

        //Code btnBack
        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun retrieveMenuItem() {
        database = FirebaseDatabase.getInstance()
        val foodRef: DatabaseReference = database.reference.child("menu")

        foodRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                menuItems.clear()
                for (foodSnapshot in snapshot.children) {
                    val item = foodSnapshot.getValue(AllMenu::class.java)
                    if (item != null) {
                        item.key = foodSnapshot.key
                        menuItems.add(item)
                    }
                }
                setAdapter()
            }
            override fun onCancelled(error: DatabaseError) { /* log */ }
        })
    }

    // 1) Tạo launcher ở lớp AllItemActivity
    private val updateLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                retrieveMenuItem()
            }
        }

    private fun setAdapter() {
        val adapter = MenuItemApdapter(
            context = this,
            menuList = menuItems,
            onDeleteClickListener = { position -> deleteMenuItems(position) },
            onItemClick = { item ->
                val intent = Intent(this, UpdateItemActivity::class.java).apply {
                    putExtra("ITEM_KEY", item.key)
                    putExtra("ITEM_NAME", item.foodName)
                    putExtra("ITEM_PRICE", item.foodPrice)
                    putExtra("ITEM_IMAGE", item.foodImage)
                    putExtra("ITEM_DESC", item.foodDescription)
                    putExtra("ITEM_INGREDIENT", item.foodIngredient)
                }
                updateLauncher.launch(intent)
            }
        )
        binding.rcvMenu.layoutManager = LinearLayoutManager(this)
        binding.rcvMenu.adapter = adapter
    }



    private fun deleteMenuItems(position: Int) {
        val menuItemToDelete = menuItems[position]
        val menuItemKey = menuItemToDelete.key
        val foodMenuReference = database.reference.child("menu").child(menuItemKey!!)
        foodMenuReference.removeValue().addOnCompleteListener { task ->
            if (task.isSuccessful){
                menuItems.removeAt(position)
                binding.rcvMenu.adapter?.notifyItemRemoved(position)
            }else{
                Toast.makeText(this, "Item not Deleted", Toast.LENGTH_SHORT).show()
            }
        }
    }
}