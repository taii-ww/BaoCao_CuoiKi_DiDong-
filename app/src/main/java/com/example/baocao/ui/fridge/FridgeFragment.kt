package com.example.baocao.ui.fridge

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.baocao.R
import com.example.baocao.data.local.IngredientEntity
import com.example.baocao.databinding.FragmentFridgeBinding
import com.example.baocao.model.Ingredient
import com.example.baocao.util.SimpleDate
import com.example.baocao.util.Validators
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

class FridgeFragment : Fragment(R.layout.fragment_fridge) {
    private var _binding: FragmentFridgeBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: IngredientAdapter
    private var allItems: List<IngredientEntity> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentFridgeBinding.bind(view)
        val viewModel = ViewModelProvider(requireActivity())[FridgeViewModel::class.java]
        adapter = IngredientAdapter { openForm(it.id) }
        binding.rvIngredients.layoutManager = LinearLayoutManager(requireContext())
        binding.rvIngredients.adapter = adapter
        binding.btnAddIngredient.setOnClickListener { openForm(0) }
        binding.etSearchIngredient.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = render(allItems)
            override fun afterTextChanged(s: Editable?) = Unit
        })
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.allIngredients.collect { items ->
                allItems = items
                render(items)
            }
        }
    }

    private fun openForm(id: Long) {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, AddIngredientFragment.newInstance(id))
            .addToBackStack(null).commit()
    }

    private fun render(items: List<IngredientEntity>) {
        val today = SimpleDate.today()
        val query = Validators.normalizeForSearch(binding.etSearchIngredient.text.toString())
        val filtered = items.filter { Validators.normalizeForSearch(it.nameVi).contains(query) }
        binding.tvTotalIngredients.text = getString(R.string.fridge_total, filtered.size)
        binding.tvUseSoon.text = getString(R.string.fridge_use_soon, filtered.count { isExpiringSoon(it.expiryDate, today) })
        adapter.updateData(filtered.sortedBy { Validators.parseFlexibleDate(it.expiryDate.orEmpty()) ?: SimpleDate(9999, 12, 31) }
            .map { it.toUi(today) })
    }

    private fun IngredientEntity.toUi(today: SimpleDate): Ingredient {
        val days = daysUntilExpiry(expiryDate, today)
        val expiry = expiryDate?.takeIf { it.isNotBlank() } ?: "Chưa rõ HSD"
        val status = when {
            days == null -> "Chưa xác định"
            days < 0 -> "Hết hạn"
            else -> "Còn sử dụng"
        }
        val warning = when {
            days == null -> "Chưa có hạn sử dụng"
            days < 0 -> "Cảnh báo: thực phẩm đã hết hạn"
            days <= 3 -> "Cảnh báo: nên dùng sớm"
            else -> null
        }
        return Ingredient(id, nameVi, quantity, unit, expiry, status, warning, days != null && days in 0..3, R.drawable.img_other, formatQuantity(quantity))
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }

    companion object {
        fun daysUntilExpiry(expiryDate: String?, today: SimpleDate = SimpleDate.today()): Long? {
            val date = expiryDate?.let { Validators.parseFlexibleDate(it) } ?: return null
            return ChronoUnit.DAYS.between(LocalDate.of(today.year, today.month, today.day), LocalDate.of(date.year, date.month, date.day))
        }
        fun isExpiringSoon(expiryDate: String?, today: SimpleDate = SimpleDate.today()): Boolean {
            return (daysUntilExpiry(expiryDate, today) ?: return false) <= 3
        }
        fun formatQuantity(value: Double) = if (value % 1.0 == 0.0) value.toLong().toString() else value.toBigDecimal().stripTrailingZeros().toPlainString()
    }
}
