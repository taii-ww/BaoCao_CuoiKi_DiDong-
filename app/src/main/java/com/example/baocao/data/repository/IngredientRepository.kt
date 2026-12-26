package com.example.baocao.data.repository

import com.example.baocao.data.local.IngredientDao
import com.example.baocao.data.local.IngredientEntity
import com.example.baocao.util.ValidationMode
import com.example.baocao.util.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

class IngredientRepository(private val ingredientDao: IngredientDao) {

    val allIngredients: Flow<List<IngredientEntity>> = ingredientDao.getAllIngredients()

    suspend fun addIngredient(ingredient: IngredientEntity): Long {
        val normalizedIngredient = normalizeIngredient(ingredient)
        validateCommonFields(normalizedIngredient)
        normalizedIngredient.expiryDate?.let { expiry ->
            val dateError = Validators.validateDate(
                input = expiry,
                mode = ValidationMode.ADD
            )
            require(dateError == null) {
                dateError ?: "Ngày hết hạn không hợp lệ"
            }
        }

        return withContext(Dispatchers.IO) {
            try {
                val resultId = ingredientDao.addOrIncreaseIngredient(normalizedIngredient)
                if (resultId > 0L) resultId else -1L
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                -1L
            }
        }
    }

    suspend fun updateIngredient(ingredient: IngredientEntity): Int {
        val normalizedIngredient = normalizeIngredient(ingredient)
        validateCommonFields(normalizedIngredient)

        return withContext(Dispatchers.IO) {
            val existing = ingredientDao.getIngredientById(normalizedIngredient.id)
                ?: return@withContext 0

            normalizedIngredient.expiryDate?.let { expiry ->
                val dateError = Validators.validateDate(
                    input = expiry,
                    mode = ValidationMode.EDIT,
                    originalDate = existing.expiryDate
                )
                require(dateError == null) {
                    dateError ?: "Ngày hết hạn không hợp lệ"
                }
            }

            ingredientDao.updateIngredientSafely(normalizedIngredient)
        }
    }

    suspend fun getIngredientById(id: Long): IngredientEntity? {
        return withContext(Dispatchers.IO) {
            ingredientDao.getIngredientById(id)
        }
    }

    suspend fun deleteIngredientById(id: Long): Int {
        if (id <= 0L) return 0
        return withContext(Dispatchers.IO) {
            ingredientDao.deleteIngredientById(id)
        }
    }

    private fun normalizeIngredient(ingredient: IngredientEntity): IngredientEntity {
        val normalizedId = IngredientDao.normalizeIngredientId(ingredient.ingredientId)
        val normalizedName = ingredient.NameVi.trim().replace(Regex("\\s+"), " ")
        val normalizedUnit = IngredientDao.normalizeUnit(ingredient.unit)
        val normalizedExpiry = ingredient.expiryDate?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedNote = ingredient.note?.trim()?.takeIf { it.isNotEmpty() }

        return ingredient.copy(
            ingredientId = normalizedId,
            NameVi = normalizedName,
            apiName = ingredient.apiName.trim(),
            category = ingredient.category.trim(),
            unit = normalizedUnit,
            expiryDate = normalizedExpiry,
            note = normalizedNote
        )
    }

    private fun validateCommonFields(ingredient: IngredientEntity) {
        val nameError = Validators.validateName(ingredient.NameVi)
        require(nameError == null) {
            nameError ?: "Tên nguyên liệu không hợp lệ"
        }

        val quantityError = Validators.validateQuantity(
            formatQuantityForValidation(ingredient.quantity)
        )
        require(quantityError == null) {
            quantityError ?: "Số lượng không hợp lệ"
        }

        require(ingredient.ingredientId.isNotBlank()) {
            "Mã nguyên liệu không được để trống"
        }
        require(ingredient.unit.isNotBlank()) {
            "Đơn vị không được để trống"
        }
    }

    private fun formatQuantityForValidation(quantity: Double): String {
        if (!quantity.isFinite()) return quantity.toString()
        val isWholeNumber =
            quantity % 1.0 == 0.0 &&
                quantity >= Long.MIN_VALUE.toDouble() &&
                quantity <= Long.MAX_VALUE.toDouble()
        return if (isWholeNumber) {
            quantity.toLong().toString()
        } else {
            quantity.toString()
        }
    }
}
