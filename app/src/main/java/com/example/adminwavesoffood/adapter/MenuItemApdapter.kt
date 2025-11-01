package com.example.adminwavesoffood.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.adminwavesoffood.databinding.ItemItemBinding
import com.example.adminwavesoffood.model.AllMenu
import java.text.NumberFormat
import java.util.Locale

class MenuItemApdapter(
    private val context: Context,
    private val menuList: ArrayList<AllMenu>,
    private val onDeleteClickListener: (position: Int) -> Unit,
    private val onItemClick: (item: AllMenu) -> Unit  // <-- thêm callback click item
) : RecyclerView.Adapter<MenuItemApdapter.AddItemViewHolder>() {

    // Formatter dùng lại nhiều lần
    private val vndFormatter: NumberFormat = NumberFormat.getCurrencyInstance(Locale("vi", "VN")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AddItemViewHolder {
        val binding = ItemItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AddItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AddItemViewHolder, position: Int) {
        holder.bind(menuList[position])
    }

    override fun getItemCount(): Int = menuList.size

    inner class AddItemViewHolder(private val binding: ItemItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AllMenu) = with(binding) {
            // Bind dữ liệu
            txtFoodName.text = item.foodName
            txtFoodPrice.text = formatVND(item.foodPrice)
            Glide.with(context).load(item.foodImage).into(imgFoodImage)

            // Click vào toàn bộ item -> callback kèm dữ liệu
            root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onItemClick(item)
                }
            }

            // Nút xoá -> callback vị trí
            btnDelete.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onDeleteClickListener(pos)
                }
            }
        }
    }

    private fun formatVND(raw: String?): String {
        val clean = raw?.replace(Regex("[^\\d]"), "") ?: "0"
        val value = clean.toLongOrNull() ?: 0L
        return vndFormatter.format(value)
    }

    fun removeAt(position: Int) {
        if (position in 0 until menuList.size) {
            menuList.removeAt(position)
            notifyItemRemoved(position)
            notifyItemRangeChanged(position, menuList.size - position)
        }
    }
}
