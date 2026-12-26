package com.example.baocao.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class IngredientRepository(private val dao: IngredientDao) {
    val allIngredients: Flow<List<IngredientEntity>> = dao.getAllIngredients()

    suspend fun addIngredient(ingredient: IngredientEntity): Long = withContext(Dispatchers.IO) {
        require(ingredient.quantity.isFinite() && ingredient.quantity > 0) { "Số lượng phải lớn hơn 0" }
        dao.addOrIncreaseIngredient(ingredient)
    }

    suspend fun updateIngredient(ingredient: IngredientEntity): Int = withContext(Dispatchers.IO) {
        require(ingredient.quantity.isFinite() && ingredient.quantity > 0) { "Số lượng phải lớn hơn 0" }
        dao.updateIngredient(ingredient.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteIngredientById(id: Long): Int = withContext(Dispatchers.IO) {
        dao.deleteIngredientById(id)
    }

    suspend fun getIngredientById(id: Long): IngredientEntity? = withContext(Dispatchers.IO) {
        dao.getIngredientById(id)
    }
}
