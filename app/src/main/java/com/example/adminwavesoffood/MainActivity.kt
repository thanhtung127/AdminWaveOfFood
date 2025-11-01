package com.example.adminwavesoffood

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import com.example.adminwavesoffood.databinding.ActivityMainBinding
import com.example.adminwavesoffood.model.OrderDetails
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : AppCompatActivity() {
    private val binding: ActivityMainBinding by lazy {
        ActivityMainBinding.inflate(layoutInflater)
    }

    private lateinit var database: FirebaseDatabase
    private lateinit var auth: FirebaseAuth
    private lateinit var completedOrderReference: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        //Code addMenu
        binding.addMenu.setOnClickListener{
            val intent = Intent(this,AddItemActivity::class.java)
            startActivity(intent)
        }

        //Code allItemMenu
        binding.allItemMenu.setOnClickListener{
            val intent = Intent(this,AllItemActivity::class.java)
            startActivity(intent)
        }

        //Code orderDispatch
        binding.orderDispatch.setOnClickListener {
            val intent = Intent(this,OutForDeliveryActivity::class.java)
            startActivity(intent)
        }

        //Code profile
        binding.profile.setOnClickListener{
            val intent = Intent(this,AdminProfileActivity::class.java)
            startActivity(intent)
        }

        //Code creatUser
        binding.creatUser.setOnClickListener{
            val intent = Intent(this,CreatUserActivity::class.java)
            startActivity(intent)
        }

        //Code logOut
        binding.logOut.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }

        //Code txtPendingOrder
        binding.txtPendingOrder.setOnClickListener {
            val intent = Intent(this,PendingOderActivity::class.java)
            startActivity(intent)
        }

        //Code txtPendingOrder
        binding.txtCompletedOrder.setOnClickListener {
            val intent = Intent(this, CompleteActivity::class.java)
            startActivity(intent)
        }


        pendingOrders()

        completedOrders()

        wholeTimeEarning()

    }

    private fun pendingOrders() {
        database = FirebaseDatabase.getInstance()
        val pendingOrderReference = database.reference.child("OrderDetails")
        pendingOrderReference.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val pendingOrderItemCount = snapshot.childrenCount.toInt()
                binding.txtPendingOrderValue.text = pendingOrderItemCount.toString()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun completedOrders() {
        database = FirebaseDatabase.getInstance()
        val completeOrderReference = database.reference.child("CompletedOrder")
        completeOrderReference.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val completeOrderItemCount = snapshot.childrenCount.toInt()
                binding.txtCompletedOrderValue.text = completeOrderItemCount.toString()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun wholeTimeEarning() {
        completedOrderReference = FirebaseDatabase.getInstance().reference.child("CompletedOrder")
        completedOrderReference.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val listPFTotalPay = mutableListOf<Int>()
                for (orderSnapshot in snapshot.children) {
                    val completeOrder = orderSnapshot.getValue(OrderDetails::class.java)
                    // loại bỏ mọi ký tự không phải số: "120.000đ" -> "120000"
                    val raw = completeOrder?.totalPrice?.replace(Regex("[^0-9]"), "")
                    raw?.toIntOrNull()?.let { listPFTotalPay.add(it) }
                }
                binding.txtWholeTimeEarning.text = listPFTotalPay.sum().toString() + "đ"
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
}