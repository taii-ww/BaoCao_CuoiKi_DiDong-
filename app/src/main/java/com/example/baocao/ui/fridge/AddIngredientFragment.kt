package com.example.baocao.ui.fridge

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.baocao.R
import com.example.baocao.data.local.IngredientEntity
import com.example.baocao.databinding.FragmentAddIngredientBinding
import com.example.baocao.util.IngredientUnit
import com.example.baocao.util.ValidationMode
import com.example.baocao.util.Validators
import kotlinx.coroutines.launch
import java.util.Calendar

class AddIngredientFragment : Fragment(R.layout.fragment_add_ingredient) {
    private var _binding: FragmentAddIngredientBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: FridgeViewModel
    private var ingredientId = 0L
    private var original: IngredientEntity? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentAddIngredientBinding.bind(view)
        viewModel = ViewModelProvider(requireActivity())[FridgeViewModel::class.java]
        ingredientId = requireArguments().getLong(ARG_ID)
        binding.spUnit.adapter = android.widget.ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, IngredientUnit.entries.map { it.displayName })
        binding.etExpiry.setOnClickListener { chooseDate() }
        binding.btnSave.setOnClickListener { save() }
        binding.btnDelete.visibility = if (ingredientId == 0L) View.GONE else View.VISIBLE
        binding.btnDelete.setOnClickListener { viewModel.delete(ingredientId) { finish(it) } }
        if (ingredientId != 0L) viewLifecycleOwner.lifecycleScope.launch {
            original = viewModel.getById(ingredientId)
            original?.let {
                binding.etName.setText(it.nameVi)
                binding.etQuantity.setText(FridgeFragment.formatQuantity(it.quantity))
                binding.spUnit.setSelection(IngredientUnit.entries.indexOfFirst { unit -> unit.displayName.equals(it.unit, true) }.coerceAtLeast(0))
                binding.etExpiry.setText(it.expiryDate.orEmpty())
            }
        }
    }

    private fun chooseDate() {
        val cal = Calendar.getInstance()
        DatePickerDialog(requireContext(), { _, year, month, day -> binding.etExpiry.setText("%02d/%02d/%04d".format(day, month + 1, year)) }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun save() {
        val name = binding.etName.text.toString()
        val quantity = binding.etQuantity.text.toString()
        val expiry = binding.etExpiry.text.toString()
        val errors = Validators.validateIngredientForm(name, quantity, expiry, mode = if (ingredientId == 0L) ValidationMode.ADD else ValidationMode.EDIT, originalDate = original?.expiryDate)
        if (!errors.isValid) {
            Toast.makeText(requireContext(), errors.nameError ?: errors.qtyError ?: errors.dateError, Toast.LENGTH_SHORT).show()
            return
        }
        val unit = binding.spUnit.selectedItem.toString()
        viewModel.save(IngredientEntity(ingredientId, name.trim().lowercase().replace(" ", "_"), name.trim(), name.trim(), "Khác", quantity.toDouble(), unit, expiry)) { finish(it) }
    }

    private fun finish(error: String?) {
        if (!isAdded) return
        if (error != null) Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show()
        else parentFragmentManager.popBackStack()
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }

    companion object {
        private const val ARG_ID = "ingredient_id"
        fun newInstance(id: Long) = AddIngredientFragment().apply { arguments = Bundle().apply { putLong(ARG_ID, id) } }
    }
}
