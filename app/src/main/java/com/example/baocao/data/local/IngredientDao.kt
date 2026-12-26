package com.example.baocao.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.baocao.util.SimpleDate
import com.example.baocao.util.Validators
import kotlinx.coroutines.flow.Flow
import java.util.Locale

@Dao
interface IngredientDao {
    @Query("SELECT * FROM fridge_ingredients ORDER BY name_vi COLLATE NOCASE ASC")
    fun getAllIngredients(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM fridge_ingredients WHERE id = :id LIMIT 1")
    suspend fun getIngredientById(id: Long): IngredientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredient(ingredient: IngredientEntity): Long

    @Update
    suspend fun updateIngredient(ingredient: IngredientEntity): Int

    @Delete
    suspend fun deleteIngredient(ingredient: IngredientEntity): Int

    @Query("DELETE FROM fridge_ingredients WHERE id = :id")
    suspend fun deleteIngredientById(id: Long): Int

    @Transaction
    suspend fun addOrIncreaseIngredient(ingredient: IngredientEntity): Long {
        val normalized = ingredient.normalized()
        val existing = getAllOnce(normalized.ingredientId, normalized.unit)
        if (existing == null) return insertIngredient(normalized)
        val merged = existing.copy(
            quantity = existing.quantity + normalized.quantity,
            expiryDate = earliest(existing.expiryDate, normalized.expiryDate),
            note = normalized.note ?: existing.note,
            updatedAt = System.currentTimeMillis()
        )
        updateIngredient(merged)
        return merged.id
    }

    @Query("SELECT * FROM fridge_ingredients WHERE ingredient_id = :ingredientId AND unit = :unit LIMIT 1")
    suspend fun getAllOnce(ingredientId: String, unit: String): IngredientEntity?

    private fun IngredientEntity.normalized() = copy(
        ingredientId = ingredientId.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), "_"),
        nameVi = nameVi.trim(), apiName = apiName.trim(), category = category.trim(), unit = unit.trim(),
        expiryDate = expiryDate?.trim()?.takeIf { it.isNotEmpty() }
    )

    companion object {
        fun earliest(first: String?, second: String?): String? {
            val dates = listOfNotNull(first, second).mapNotNull { Validators.parseFlexibleDate(it) }
            return dates.minOrNull()?.format()
        }
    }
}
