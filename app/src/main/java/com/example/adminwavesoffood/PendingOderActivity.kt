package com.example.adminwavesoffood

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.adminwavesoffood.adapter.PendingOrderAdapter
import com.example.adminwavesoffood.databinding.ActivityPendingOderBinding
import com.example.adminwavesoffood.model.OrderDetails
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class PendingOderActivity : AppCompatActivity(), PendingOrderAdapter.onItemClicked {
    private lateinit var binding: ActivityPendingOderBinding
    private var listOfName: MutableList<String> = mutableListOf()
    private var listOfTotalPrice: MutableList<String> = mutableListOf()
    private var listOfImageFirstFoodOrder: MutableList<String> = mutableListOf()
    private var listOfOrderItem: ArrayList<OrderDetails> = arrayListOf()
    private lateinit var database : FirebaseDatabase
    private lateinit var databaseOrderDetails: DatabaseReference
    private lateinit var adapter: PendingOrderAdapter
    private var acceptedFlags: MutableList<Boolean> = mutableListOf()



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPendingOderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        //initialize database
        database = FirebaseDatabase.getInstance()
        databaseOrderDetails= database.reference.child("OrderDetails")

        getOrderDetails()

        //Code btnBack
        binding.btnBack.setOnClickListener {
            finish()
        }

    }

    private fun getOrderDetails() {
        //retrieve order details from firebase database
        databaseOrderDetails.addListenerForSingleValueEvent(object : ValueEventListener{
            override fun onDataChange(snapshot: DataSnapshot) {
                for (orderSnapshot  in snapshot.children){
                    val orderDetails = orderSnapshot.getValue(OrderDetails::class.java)
                    orderDetails?.let {
                        listOfOrderItem.add(it)
                    }
                }
                addDataToListForRecyclerView()
            }

            override fun onCancelled(error: DatabaseError) {
                TODO("Not yet implemented")
            }
        })
    }

    private fun addDataToListForRecyclerView() {
        // (khuyến nghị) clear nếu hàm có thể gọi lại
        listOfName.clear()
        listOfTotalPrice.clear()
        listOfImageFirstFoodOrder.clear()
        acceptedFlags.clear()

        for (orderItem in listOfOrderItem) {
            // add theo từng đơn
            listOfName.add(orderItem.userName ?: "")
            listOfTotalPrice.add(orderItem.totalPrice ?: "")

            // chỉ lấy ảnh đầu tiên (không rỗng) trong danh sách ảnh của đơn
            val firstImage = orderItem.foodImages
                ?.firstOrNull { it.isNotBlank() }
                ?: ""   // giữ độ dài list đồng bộ

            listOfImageFirstFoodOrder.add(firstImage)
            acceptedFlags.add(orderItem.orderAccepted == true)
        }
        setAdapter()
    }

    private fun setAdapter() {
        binding.rcvPendingOrder.layoutManager = LinearLayoutManager(this)
        adapter = PendingOrderAdapter(
            this,
            listOfName,
            listOfTotalPrice,
            listOfImageFirstFoodOrder,
            acceptedFlags,   // <— THÊM tham số này trước
            this             // onItemClicked
        )
        binding.rcvPendingOrder.adapter = adapter
    }


    override fun onItemClickListener(position: Int) {
        val intent = Intent(this, OrderDetailsActivity::class.java)
        val userOrderDetails = listOfOrderItem[position]
        intent.putExtra("UserOrderDetails", userOrderDetails)
        startActivity(intent)
    }

    override fun onItemAcceptClickListener(position: Int) {
        val childItemPushKey = listOfOrderItem[position].itemPushKey ?: return

        // Cập nhật DB: đánh dấu accepted
        database.reference.child("OrderDetails").child(childItemPushKey)
            .child("orderAccepted").setValue(true)

        updateOrderAcceptStatus(position)

        // Cập nhật local model + UI (ẩn nút Accept, chỉ còn Dispatch)
        listOfOrderItem[position].orderAccepted = true
        adapter.notifyItemChanged(position)
    }


    override fun onItemDispatchClickListener(position: Int) {
        val item = listOfOrderItem[position]
        val pushKey = item.itemPushKey ?: return

        // Gán cờ trạng thái trước khi ghi
        item.orderAccepted = true          // đã accept
        item.paymentReceived = false       // chưa nhận
        item.dispatched = true             // đã dispatch

        val completed = item  // dùng chính đối tượng item

        val completedRef = database.reference.child("CompletedOrder").child(pushKey)
        completedRef.setValue(completed)
            .addOnSuccessListener {
                // Đồng bộ BuyHistory để user biết đã dispatch
                val userId = item.userUid.orEmpty()
                if (userId.isNotBlank()) {
                    database.reference.child("users").child(userId)
                        .child("BuyHistory").child(pushKey).child("dispatched").setValue(true)
                    database.reference.child("users").child(userId)
                        .child("BuyHistory").child(pushKey).child("paymentReceived").setValue(false)
                }

                // Xoá khỏi OrderDetails (đơn pending)
                deleteThisItemFromOrderDetails(pushKey)
            }
    }

    private fun deleteThisItemFromOrderDetails(dispatchItemPushKey: String) {
        val orderDetailsItemsReference = database.reference.child("OrderDetails").child(dispatchItemPushKey)
        orderDetailsItemsReference.removeValue()
            .addOnSuccessListener {
                Toast.makeText(this, "Order is Dispatched", Toast.LENGTH_SHORT).show()

                // Tìm vị trí item vừa xoá để cập nhật UI
                val pos = listOfOrderItem.indexOfFirst { it.itemPushKey == dispatchItemPushKey }
                if (pos != -1) {
                    listOfOrderItem.removeAt(pos)
                    listOfName.removeAt(pos)
                    listOfTotalPrice.removeAt(pos)
                    listOfImageFirstFoodOrder.removeAt(pos)
                    acceptedFlags.removeAt(pos)
                    adapter.notifyItemRemoved(pos)
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Order is not Dispatched", Toast.LENGTH_SHORT).show()
            }
    }


    private fun updateOrderAcceptStatus(position: Int) {
        val userId = listOfOrderItem[position].userUid ?: return
        val pushKey = listOfOrderItem[position].itemPushKey ?: return

        val buyHistoryReference = database.reference.child("users").child(userId)
            .child("BuyHistory").child(pushKey)

        buyHistoryReference.child("orderAccepted").setValue(true)
        databaseOrderDetails.child(pushKey).child("orderAccepted").setValue(true)
    }

}