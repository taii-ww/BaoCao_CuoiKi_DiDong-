package com.example.baocao.ui.fridge

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.baocao.databinding.ItemIngredientBinding
import com.example.baocao.model.Ingredient

class IngredientAdapter(private var items: List<Ingredient> = emptyList(), private val onClick: (Ingredient) -> Unit) : RecyclerView.Adapter<IngredientAdapter.ViewHolder>() {
    fun updateData(newItems: List<Ingredient>) { items = newItems; notifyDataSetChanged() }

    class ViewHolder(private val binding: ItemIngredientBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Ingredient, onClick: (Ingredient) -> Unit) {
            binding.ivIngredientIcon.setImageResource(item.imageRes)
            binding.tvIngredientName.text = item.name
            binding.tvIngredientMeta.text = "${item.formattedQuantity} ${item.unit} · HSD: ${item.expiry}"
            binding.tvStatus.text = item.status
            binding.tvStatus.setTextColor(android.graphics.Color.parseColor(if (item.status == "Hết hạn") "#C62828" else "#2E7D32"))
            binding.tvUseSoon.text = item.warning.orEmpty()
            binding.tvUseSoon.visibility = if (item.warning != null) View.VISIBLE else View.GONE
            itemView.setOnClickListener { onClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        ItemIngredientBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )
    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(items[position], onClick)
    override fun getItemCount() = items.size
}
