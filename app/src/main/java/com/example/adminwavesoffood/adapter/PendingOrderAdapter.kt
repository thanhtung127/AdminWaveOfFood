package com.example.adminwavesoffood.adapter

import android.content.Context
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.adminwavesoffood.databinding.PendingOrdersItemBinding

class PendingOrderAdapter(
    private val context: Context,
    private val customerNames: MutableList<String>,
    private val quantity: MutableList<String>,
    private val foodImage: MutableList<String>,
    // Danh sách trạng thái đã accept cho từng đơn (phải cùng kích thước với 3 list trên)
    private val acceptedFlags: MutableList<Boolean>,
    private val itemClicked: onItemClicked,
) : RecyclerView.Adapter<PendingOrderAdapter.PendingOderViewHolder>() {

    interface onItemClicked {
        fun onItemClickListener(position: Int)
        fun onItemAcceptClickListener(position: Int)
        fun onItemDispatchClickListener(position: Int)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PendingOderViewHolder {
        val binding = PendingOrdersItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PendingOderViewHolder(binding)
    }

    override fun getItemCount(): Int = customerNames.size

    override fun onBindViewHolder(holder: PendingOderViewHolder, position: Int) {
        holder.bind(position)
    }

    inner class PendingOderViewHolder(
        private val binding: PendingOrdersItemBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(position: Int) = with(binding) {
            txtCustomerName.text = customerNames[position]
            txtSoLuongPendingOrder.text = quantity[position]

            val uriString = foodImage[position]
            if (uriString.isNotBlank()) {
                val uri = Uri.parse(uriString)
                Glide.with(root).load(uri).into(imgOderFoodImage)
            } else {
                imgOderFoodImage.setImageDrawable(null)
            }

            val isAccepted = acceptedFlags.getOrNull(position) == true
            btnOrderdAccept.text = if (isAccepted) "Dispatch" else "Accept"

            btnOrderdAccept.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener

                val acceptedNow = acceptedFlags.getOrNull(pos) == true
                if (!acceptedNow) {
                    // Chuyển sang trạng thái Accepted
                    acceptedFlags[pos] = true
                    btnOrderdAccept.text = "Dispatch"
                    showToast("Order is accepted")
                    itemClicked.onItemAcceptClickListener(pos)
                    // Cập nhật lại item để đồng bộ giao diện khác (nếu có)
                    notifyItemChanged(pos)
                } else {
                    // Đã accepted -> Dispatch
                    showToast("Order is dispatched")
                    itemClicked.onItemDispatchClickListener(pos)
                }
            }

            root.setOnClickListener {
                itemClicked.onItemClickListener(position)
            }
        }

        private fun showToast(message: String) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun notifyItemRemovedExternal(position: Int) {
        notifyItemRemoved(position)
    }
}
