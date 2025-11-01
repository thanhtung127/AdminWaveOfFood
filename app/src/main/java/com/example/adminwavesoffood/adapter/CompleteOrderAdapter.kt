package com.example.adminwavesoffood.adapter

import android.content.Context
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.adminwavesoffood.databinding.CompleteItemBinding
import java.text.DecimalFormat
import java.util.Locale

class CompleteOrderAdapter(
    private val context: Context,
    private val itemNames: MutableList<String>,
    private val itemQuantities: MutableList<Int>,
    private val itemUnitPrices: MutableList<String>,  // đơn giá/món (string)
    private val itemImages: MutableList<String>,
    private val listener: OnItemClicked? = null
) : RecyclerView.Adapter<CompleteOrderAdapter.VH>() {

    interface OnItemClicked {
        fun onItemClick(position: Int)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = CompleteItemBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun getItemCount(): Int = itemNames.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(position)
    }

    inner class VH(private val binding: CompleteItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(position: Int) = with(binding) {
            // Tên món
            txtName.text = itemNames[position]

            // Số lượng
            val qty = itemQuantities.getOrNull(position) ?: 1
            txtSoLuong.text = "x$qty"

            // Thành tiền = đơn giá * số lượng
            val unitPriceStr = itemUnitPrices.getOrNull(position).orEmpty()
            val unitPrice = parseMoneyToInt(unitPriceStr) // VND integer
            val lineTotal = unitPrice * qty
            txtTongTien.text = formatVnd(lineTotal)

            // Ảnh
            val img = itemImages.getOrNull(position).orEmpty()
            if (img.isNotBlank()) {
                Glide.with(root).load(Uri.parse(img)).into(imgFoodImage)
            } else {
                imgFoodImage.setImageDrawable(null)
            }

            root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    listener?.onItemClick(pos)
                }
            }
        }
    }

    /** Nếu load lại toàn bộ dữ liệu từ Activity. */
    fun refreshAll(
        names: List<String>,
        quantities: List<Int>,
        unitPrices: List<String>,
        images: List<String>
    ) {
        itemNames.clear(); itemNames.addAll(names)
        itemQuantities.clear(); itemQuantities.addAll(quantities)
        itemUnitPrices.clear(); itemUnitPrices.addAll(unitPrices)
        itemImages.clear(); itemImages.addAll(images)
        notifyDataSetChanged()
    }

    /** Gọi khi đã remove item ở tất cả list bên Activity. */
    fun notifyItemRemovedExternal(position: Int) {
        notifyItemRemoved(position)
    }

    // ---- Helpers ----

    private fun parseMoneyToInt(input: String): Int {
        // "12.000đ" -> 12000
        val digits = input.replace(Regex("[^0-9]"), "")
        return digits.toIntOrNull() ?: 0
    }

    private fun formatVnd(value: Int): String {
        // "12.000đ" (dùng '.' cho vi-VN, ',' cho các locale khác)
        val df = DecimalFormat("#,###")
        df.decimalFormatSymbols = df.decimalFormatSymbols.apply {
            groupingSeparator = if (Locale.getDefault().language == "vi") '.' else ','
        }
        return df.format(value) + "đ"
    }
}
