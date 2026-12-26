package com.example.baocao.ui.fridge

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.baocao.data.local.AppDatabase
import com.example.baocao.data.local.IngredientEntity
import com.example.baocao.data.local.IngredientRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FridgeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = IngredientRepository(AppDatabase.getDatabase(application).ingredientDao())
    val allIngredients: Flow<List<IngredientEntity>> = repository.allIngredients

    fun save(ingredient: IngredientEntity, onResult: (String?) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        try {
            if (ingredient.id == 0L) repository.addIngredient(ingredient)
            else repository.updateIngredient(ingredient)
            withContext(Dispatchers.Main) { onResult(null) }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { onResult(e.message ?: "Không thể lưu thực phẩm") }
        }
    }

    fun delete(id: Long, onResult: (String?) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        try {
            repository.deleteIngredientById(id)
            withContext(Dispatchers.Main) { onResult(null) }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { onResult(e.message ?: "Không thể xóa thực phẩm") }
        }
    }

    suspend fun getById(id: Long) = repository.getIngredientById(id)
}
