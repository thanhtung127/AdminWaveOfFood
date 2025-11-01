package com.example.adminwavesoffood

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.adminwavesoffood.adapter.CompleteOrderAdapter
import com.example.adminwavesoffood.databinding.ActivityCompleteBinding
import com.google.firebase.database.*
import com.google.firebase.database.GenericTypeIndicator

class CompleteActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCompleteBinding

    // Firebase
    private lateinit var database: FirebaseDatabase
    private lateinit var completedRef: DatabaseReference
    private var valueListener: ValueEventListener? = null

    // Adapter data (flatten theo từng món)
    private val itemNames = mutableListOf<String>()
    private val itemQuantities = mutableListOf<Int>()
    private val itemUnitPrices = mutableListOf<String>()
    private val itemImages = mutableListOf<String>()

    private lateinit var adapter: CompleteOrderAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCompleteBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener {
            finish()
        }

        // Init Firebase
        database = FirebaseDatabase.getInstance()
        completedRef = database.reference.child("CompletedOrder")

        // RecyclerView + Adapter
        binding.rcvCompleteOrder.layoutManager = LinearLayoutManager(this)
        adapter = CompleteOrderAdapter(
            context = this,
            itemNames = itemNames,
            itemQuantities = itemQuantities,
            itemUnitPrices = itemUnitPrices,
            itemImages = itemImages
        )
        binding.rcvCompleteOrder.adapter = adapter

        // Load realtime
        listenCompletedOrders()
    }

    private fun listenCompletedOrders() {
        // Bỏ listener cũ nếu có
        valueListener?.let { completedRef.removeEventListener(it) }

        valueListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                // Clear danh sách cũ
                itemNames.clear()
                itemQuantities.clear()
                itemUnitPrices.clear()
                itemImages.clear()

                // Duyệt từng đơn hoàn tất
                for (orderSnap in snapshot.children) {
                    // Đọc các list từ snapshot
                    val names = orderSnap.getList<String>("foodNames") ?: emptyList()
                    val prices = orderSnap.getList<String>("foodPrices") ?: emptyList()
                    val images = orderSnap.getList<String>("foodImages") ?: emptyList()

                    // quantity: ưu tiên "foodItemQuantities", fallback "foodQuantities"
                    val quantities =
                        orderSnap.getList<Int>("foodItemQuantities")
                            ?: orderSnap.getList<Int>("foodQuantities")
                            ?: List(names.size) { 1 } // mặc định 1

                    // Đảm bảo không out of bound
                    val count = minOf(names.size, prices.size, images.size, quantities.size)
                    for (i in 0 until count) {
                        val name = names[i]
                        val price = prices[i]           // đơn giá string, VD "12.000đ"
                        val img = images[i]
                        val qty = quantities[i]

                        itemNames.add(name)
                        itemUnitPrices.add(price)
                        itemImages.add(img)
                        itemQuantities.add(qty)
                    }
                }

                // Cập nhật UI
                adapter.notifyDataSetChanged()
                // (tuỳ chọn) bạn có thể hiển thị empty state nếu danh sách rỗng
                // binding.emptyView.isVisible = itemNames.isEmpty()
            }

            override fun onCancelled(error: DatabaseError) {
                // TODO: bạn có thể log hoặc show toast
            }
        }

        completedRef.addValueEventListener(valueListener as ValueEventListener)
    }

    override fun onDestroy() {
        super.onDestroy()
        valueListener?.let { completedRef.removeEventListener(it) }
        valueListener = null
    }

    // ---- Helpers ----

    // Đọc List<T> an toàn từ DataSnapshot theo key
    private inline fun <reified T> DataSnapshot.getList(key: String): List<T>? {
        val child = this.child(key)
        if (!child.exists()) return null
        val t = object : GenericTypeIndicator<List<T>>() {}
        return child.getValue(t)
    }
}
