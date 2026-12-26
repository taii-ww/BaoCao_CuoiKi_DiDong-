# HƯỚNG DẪN BÁO CÁO — ĐỀ 27

**Đề:** Đề 27 – Giải cứu tủ lạnh – sử dụng thực phẩm hiệu quả  
**Sinh viên thực hiện:** SV03 – Trần Đức Tài – MSSV 2415053122241  
**Package dự án mới:** `com.example.baocao`  
**Repository:** `https://github.com/taii-ww/BaoCao_CuoiKi_DiDong-.git`  
**Branch cá nhân:** `challenge/2415053122241`  
**Branch tích hợp:** `exam-integration`

> Các đoạn mã dưới đây đã đổi package sang `com.example.baocao`. Khi copy, giữ nguyên cấu trúc thư mục và không đổi tên các resource vì mã Kotlin sử dụng View Binding.

## 1. Thiết lập Git tại dự án mới

```text
cd D:\baocao_dd
git init
git remote add origin https://github.com/taii-ww/BaoCao_CuoiKi_DiDong-.git
git checkout -b challenge/2415053122241
```

## 2. Chức năng SV03 — Cập nhật trạng thái thực phẩm và cảnh báo

Chức năng gồm: lưu dữ liệu thực phẩm trong Room, sửa/xóa thực phẩm, tính số ngày còn lại theo hạn sử dụng, hiển thị `Hết hạn hôm nay`, `Đã hết hạn`, `Còn N ngày`, đánh dấu cần dùng sớm và hiển thị tổng số thực phẩm cần dùng sớm.

### A. Danh sách file cần tạo/copy

#### `app/src/main/java/com/example/baocao/model/Ingredient.kt`

```kotlin
package com.example.baocao.model

data class Ingredient(
    val id: Long = 0,
    val name: String,
    val quantity: Int,
    val unit: String,
    val expiry: String,
    val shouldUseSoon: Boolean = false,
    val imageRes: Int,
    val formattedQuantity: String = quantity.toString()
)
```

#### `app/src/main/java/com/example/baocao/data/local/IngredientEntity.kt`

```kotlin
package com.example.baocao.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "fridge_ingredients",
    indices = [
        Index(value = ["ingredient_id", "unit", "expiry_date"], unique = true)
    ]
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "ingredient_id") val ingredientId: String,
    @ColumnInfo(name = "name_vi") val NameVi: String,
    @ColumnInfo(name = "api_name") val apiName: String,
    val category: String,
    val quantity: Double,
    val unit: String,
    @ColumnInfo(name = "expiry_date") val expiryDate: String? = null,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)
```

#### `app/src/main/java/com/example/baocao/util/SimpleDate.kt`

```kotlin
package com.example.baocao.util

import java.util.Calendar
import java.util.Locale

data class SimpleDate(val day: Int, val month: Int, val year: Int) : Comparable<SimpleDate> {
    override fun compareTo(other: SimpleDate): Int =
        compareValuesBy(this, other, SimpleDate::year, SimpleDate::month, SimpleDate::day)

    fun format(): String = String.format(Locale.US, "%02d/%02d/%04d", day, month, year)

    companion object {
        fun today(): SimpleDate {
            val calendar = Calendar.getInstance()
            return SimpleDate(
                calendar.get(Calendar.DAY_OF_MONTH),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.YEAR)
            )
        }
    }
}
```

#### `app/src/main/java/com/example/baocao/util/Validators.kt`

```kotlin
package com.example.baocao.util

import java.util.Calendar
import java.util.Locale

typealias ValidationRule = (String) -> String?

enum class ValidationMode { ADD, EDIT }

data class ValidationResult(
    val nameError: String? = null,
    val qtyError: String? = null,
    val dateError: String? = null
) {
    val isValid: Boolean get() = nameError == null && qtyError == null && dateError == null
}

object Validators {
    private val NAME_REGEX = Regex("^[\\p{L}][\\p{L} ]{1,49}$")
    private val INTEGER_REGEX = Regex("^-?\\d+$")
    private val DATE_REGEX = Regex("^(\\d{2})/(\\d{2})/(\\d{4})$")
    private val FLEXIBLE_DATE_REGEX = Regex("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$")

    fun validateAll(input: String, rules: List<ValidationRule>): String? =
        rules.firstNotNullOfOrNull { rule -> rule(input) }

    fun validateName(input: String): String? {
        val value = input.trim()
        return validateAll(value, listOf(
            { s -> if (s.isBlank()) "Vui lòng nhập tên nguyên liệu" else null },
            { s -> if (s.length !in 2..50) "Tên nguyên liệu phải từ 2 đến 50 ký tự" else null },
            { s -> if (!NAME_REGEX.matches(s)) "Tên nguyên liệu chỉ được chứa chữ cái và khoảng trắng" else null }
        ))
    }

    fun validateQuantity(input: String): String? {
        val value = input.trim()
        return validateAll(value, listOf(
            { s -> if (s.isBlank()) "Vui lòng nhập số lượng" else null },
            { s -> if (!INTEGER_REGEX.matches(s) || s.toIntOrNull() == null) "Số lượng phải là số nguyên dương" else null },
            { s -> if (s.toInt() <= 0) "Số lượng phải lớn hơn 0" else null }
        ))
    }

    fun validateDate(input: String, today: SimpleDate = SimpleDate.today(), mode: ValidationMode = ValidationMode.ADD, originalDate: String? = null): String? {
        val value = input.trim()
        return validateAll(value, listOf(
            { s -> if (s.isBlank()) "Vui lòng chọn ngày hết hạn" else null },
            { s -> if (!DATE_REGEX.matches(s)) "Ngày hết hạn phải có định dạng dd/MM/yyyy" else null },
            { s -> if (parseStrictDate(s) == null) "Ngày hết hạn không tồn tại" else null },
            { s ->
                val parsed = parseStrictDate(s)!!
                when (mode) {
                    ValidationMode.ADD -> if (parsed < today) "Ngày hết hạn không được ở trong quá khứ" else null
                    ValidationMode.EDIT -> {
                        val original = originalDate?.let { parseFlexibleDate(it) }
                        if (original != null && parsed < today && parsed != original) "Ngày hết hạn mới không được ở trong quá khứ" else null
                    }
                }
            }
        ))
    }

    fun validateIngredientForm(name: String, quantity: String, date: String, today: SimpleDate = SimpleDate.today(), mode: ValidationMode = ValidationMode.ADD, originalDate: String? = null) =
        ValidationResult(validateName(name), validateQuantity(quantity), validateDate(date, today, mode, originalDate))

    fun parseStrictDate(input: String): SimpleDate? {
        val match = DATE_REGEX.matchEntire(input.trim()) ?: return null
        return buildValidDate(match.groupValues[1].toInt(), match.groupValues[2].toInt(), match.groupValues[3].toInt())
    }

    fun parseFlexibleDate(input: String): SimpleDate? {
        val match = FLEXIBLE_DATE_REGEX.matchEntire(input.trim()) ?: return null
        return buildValidDate(match.groupValues[1].toInt(), match.groupValues[2].toInt(), match.groupValues[3].toInt())
    }

    fun isLeapYear(year: Int) = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
    fun daysInMonth(month: Int, year: Int) = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 0
    }

    private fun buildValidDate(day: Int, month: Int, year: Int): SimpleDate? {
        if (year < 1 || month !in 1..12) return null
        val maxDay = daysInMonth(month, year)
        return if (day in 1..maxDay) SimpleDate(day, month, year) else null
    }
}
```

#### `app/src/main/java/com/example/baocao/data/local/IngredientDao.kt`

```kotlin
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

    @Query("SELECT * FROM fridge_ingredients WHERE ingredient_id = :ingredientId AND unit = :unit AND expiry_date = :expiryDate LIMIT 1")
    suspend fun getByIngredientUnitAndExpiry(ingredientId: String, unit: String, expiryDate: String): IngredientEntity?

    @Query("SELECT * FROM fridge_ingredients WHERE LOWER(TRIM(REPLACE(ingredient_id, ' ', '_'))) = :normalizedIngredientId AND LOWER(TRIM(unit)) = :normalizedUnit ORDER BY id ASC")
    suspend fun getByNormalizedIngredientAndUnit(normalizedIngredientId: String, normalizedUnit: String): List<IngredientEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIngredient(ingredient: IngredientEntity): Long

    @Update suspend fun updateIngredient(ingredient: IngredientEntity): Int
    @Delete suspend fun deleteIngredient(ingredient: IngredientEntity): Int
    @Delete suspend fun deleteIngredients(ingredients: List<IngredientEntity>): Int

    @Query("DELETE FROM fridge_ingredients WHERE id = :id")
    suspend fun deleteIngredientById(id: Long): Int

    @Transaction
    suspend fun addOrIncreaseIngredient(ingredient: IngredientEntity): Long {
        val normalizedId = normalizeIngredientId(ingredient.ingredientId)
        val normalizedUnit = normalizeUnit(ingredient.unit)
        if (normalizedId.isBlank() || normalizedUnit.isBlank() || !ingredient.quantity.isFinite() || ingredient.quantity <= 0.0) return -1L
        val now = System.currentTimeMillis()
        val normalizedExpiry = pickEarliestValidExpiryDate(listOf(ingredient.expiryDate))
        val existing = getByNormalizedIngredientAndUnit(normalizedId, normalizedUnit.lowercase(Locale.ROOT))
        if (existing.isEmpty()) return insertIngredient(ingredient.copy(ingredientId = normalizedId, NameVi = ingredient.NameVi.trim(), apiName = ingredient.apiName.trim(), category = ingredient.category.trim(), unit = normalizedUnit, expiryDate = normalizedExpiry, note = ingredient.note?.trim()?.takeIf { it.isNotEmpty() }, updatedAt = now))
        val primary = existing.first()
        val duplicates = existing.drop(1)
        if (duplicates.isNotEmpty()) deleteIngredients(duplicates)
        val mergedExpiry = pickEarliestValidExpiryDate(existing.map { it.expiryDate } + ingredient.expiryDate)
        val note = ingredient.note?.trim()?.takeIf { it.isNotEmpty() } ?: existing.asReversed().firstNotNullOfOrNull { it.note?.trim()?.takeIf { n -> n.isNotEmpty() } }
        if (updateIngredient(primary.copy(quantity = existing.sumOf { it.quantity } + ingredient.quantity, expiryDate = mergedExpiry, note = note, updatedAt = now)) <= 0) return -1L
        return primary.id
    }

    @Transaction
    suspend fun updateIngredientSafely(ingredient: IngredientEntity): Int {
        val normalizedId = normalizeIngredientId(ingredient.ingredientId)
        val normalizedUnit = normalizeUnit(ingredient.unit)
        if (normalizedId.isBlank() || normalizedUnit.isBlank() || !ingredient.quantity.isFinite() || ingredient.quantity <= 0.0) return 0
        val conflicts = getByNormalizedIngredientAndUnit(normalizedId, normalizedUnit.lowercase(Locale.ROOT)).filter { it.id != ingredient.id }
        if (conflicts.isNotEmpty()) throw IllegalStateException("Nguyên liệu \"${ingredient.NameVi.trim()}\" ($normalizedUnit) đã tồn tại trong tủ lạnh")
        return updateIngredient(ingredient.copy(ingredientId = normalizedId, NameVi = ingredient.NameVi.trim(), apiName = ingredient.apiName.trim(), category = ingredient.category.trim(), unit = normalizedUnit, expiryDate = pickEarliestValidExpiryDate(listOf(ingredient.expiryDate)), note = ingredient.note?.trim()?.takeIf { it.isNotEmpty() }, updatedAt = System.currentTimeMillis()))
    }

    companion object {
        internal fun normalizeIngredientId(raw: String) = raw.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), "_")
        internal fun normalizeUnit(raw: String) = raw.trim()
        internal fun pickEarliestValidExpiryDate(dates: List<String?>): String {
            var earliest: SimpleDate? = null
            dates.forEach { raw ->
                val parsed = raw?.trim()?.takeIf { it.isNotEmpty() }?.let { Validators.parseFlexibleDate(it) }
                if (parsed != null && (earliest == null || parsed < earliest!!)) earliest = parsed
            }
            return earliest?.format().orEmpty()
        }
    }
}
```

#### `app/src/main/java/com/example/baocao/data/repository/IngredientRepository.kt`

```kotlin
package com.example.baocao.data.repository

import com.example.baocao.data.local.IngredientDao
import com.example.baocao.data.local.IngredientEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class IngredientRepository(private val ingredientDao: IngredientDao) {
    val allIngredients: Flow<List<IngredientEntity>> = ingredientDao.getAllIngredients()

    suspend fun addIngredient(ingredient: IngredientEntity): Long = withContext(Dispatchers.IO) {
        require(ingredient.quantity.isFinite() && ingredient.quantity > 0) { "Số lượng phải lớn hơn 0" }
        val normalized = ingredient.copy(
            ingredientId = IngredientDao.normalizeIngredientId(ingredient.ingredientId),
            NameVi = ingredient.NameVi.trim(), apiName = ingredient.apiName.trim(),
            category = ingredient.category.trim(), unit = IngredientDao.normalizeUnit(ingredient.unit)
        )
        ingredientDao.addOrIncreaseIngredient(normalized)
    }

    suspend fun updateIngredient(ingredient: IngredientEntity): Int = withContext(Dispatchers.IO) {
        require(ingredient.quantity.isFinite() && ingredient.quantity > 0) { "Số lượng phải lớn hơn 0" }
        ingredientDao.updateIngredientSafely(ingredient)
    }

    suspend fun deleteIngredientById(id: Long): Int = if (id <= 0) 0 else withContext(Dispatchers.IO) { ingredientDao.deleteIngredientById(id) }
    suspend fun getIngredientById(id: Long): IngredientEntity? = withContext(Dispatchers.IO) { ingredientDao.getIngredientById(id) }
}
```

#### `app/src/main/java/com/example/baocao/data/local/AppDatabase.kt`

```kotlin
package com.example.baocao.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [IngredientEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "cuu_ho_tu_lanh.db").build().also { INSTANCE = it }
        }
    }
}
```

#### `app/src/main/java/com/example/baocao/util/IngredientUnit.kt`

```kotlin
package com.example.baocao.util

import java.util.Locale

enum class IngredientUnit(val displayName: String) {
    QUA("Quả"), GRAM("Gram"), KG("Kg"), LIT("Lít"), ML("Ml"), HOP("Hộp"), BO("Bó"), CU("Củ");
    companion object {
        fun displayNames(): List<String> = entries.map { it.displayName }
        fun fromDisplayName(name: String): IngredientUnit? = entries.firstOrNull { it.displayName.equals(name.trim(), ignoreCase = true) }
    }
}

data class ParsedIngredient(val quantity: Double, val unit: IngredientUnit, val name: String) {
    val formattedQuantity: String get() = if (quantity % 1.0 == 0.0) quantity.toInt().toString() else quantity.toString()
}

object IngredientParser {
    private val WITH_UNIT_REGEX = Regex("^(\\d+(?:[.,]\\d+)?)\\s*([\\p{L}]+)\\s+(.+)$")
    private val WITHOUT_UNIT_REGEX = Regex("^(\\d+(?:[.,]\\d+)?)\\s+(.+)$")
    private val UNIT_MAP = mapOf("quả" to IngredientUnit.QUA, "qua" to IngredientUnit.QUA, "trái" to IngredientUnit.QUA, "trai" to IngredientUnit.QUA, "cái" to IngredientUnit.QUA, "cai" to IngredientUnit.QUA, "g" to IngredientUnit.GRAM, "gr" to IngredientUnit.GRAM, "gram" to IngredientUnit.GRAM, "gam" to IngredientUnit.GRAM, "kg" to IngredientUnit.KG, "kilogram" to IngredientUnit.KG, "ký" to IngredientUnit.KG, "ky" to IngredientUnit.KG, "l" to IngredientUnit.LIT, "lít" to IngredientUnit.LIT, "lit" to IngredientUnit.LIT, "ml" to IngredientUnit.ML, "hộp" to IngredientUnit.HOP, "hop" to IngredientUnit.HOP, "bó" to IngredientUnit.BO, "bo" to IngredientUnit.BO, "củ" to IngredientUnit.CU, "cu" to IngredientUnit.CU)
    fun mapUnit(symbol: String) = UNIT_MAP[symbol.trim().lowercase(Locale.ROOT)]
    fun parse(input: String): ParsedIngredient? {
        val normalized = input.trim().replace(Regex("\\s+"), " ")
        if (normalized.isEmpty()) return null
        val withUnit = WITH_UNIT_REGEX.matchEntire(normalized)
        if (withUnit != null) {
            val quantity = withUnit.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
            val unit = mapUnit(withUnit.groupValues[2])
            val name = withUnit.groupValues[3].trim()
            if (unit != null && quantity > 0 && name.any { it.isLetter() }) return ParsedIngredient(quantity, unit, name)
        }
        val withoutUnit = WITHOUT_UNIT_REGEX.matchEntire(normalized) ?: return null
        val quantity = withoutUnit.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val name = withoutUnit.groupValues[2].trim()
        return if (quantity > 0 && name.any { it.isLetter() } && mapUnit(name) == null) ParsedIngredient(quantity, IngredientUnit.QUA, name) else null
    }
}
```

#### `app/src/main/java/com/example/baocao/ui/fridge/FridgeViewModel.kt`

```kotlin
package com.example.baocao.ui.fridge

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.baocao.data.local.AppDatabase
import com.example.baocao.data.local.IngredientEntity
import com.example.baocao.data.repository.IngredientRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FridgeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = IngredientRepository(AppDatabase.getDatabase(application).ingredientDao())
    val allIngredients: Flow<List<IngredientEntity>> = repository.allIngredients

    fun updateIngredient(ingredient: IngredientEntity, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        try {
            if (repository.updateIngredient(ingredient) <= 0) withContext(Dispatchers.Main) { onError("Không tìm thấy thực phẩm để cập nhật") }
            else withContext(Dispatchers.Main) { onSuccess() }
        } catch (e: Exception) { withContext(Dispatchers.Main) { onError(e.message ?: "Không thể cập nhật thực phẩm") } }
    }

    fun deleteIngredientById(id: Long, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        try {
            if (repository.deleteIngredientById(id) == 1) withContext(Dispatchers.Main) { onSuccess() }
            else withContext(Dispatchers.Main) { onError("Không tìm thấy thực phẩm để xóa") }
        } catch (e: Exception) { withContext(Dispatchers.Main) { onError(e.message ?: "Không thể xóa thực phẩm") } }
    }

    suspend fun getIngredientById(id: Long) = withContext(Dispatchers.IO) { repository.getIngredientById(id) }
}
```

#### `app/src/main/java/com/example/baocao/ui/fridge/FridgeFragment.kt`

```kotlin
package com.example.baocao.ui.fridge

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.baocao.R
import com.example.baocao.data.local.IngredientEntity
import com.example.baocao.databinding.FragmentFridgeBinding
import com.example.baocao.model.Ingredient
import com.example.baocao.util.SimpleDate
import com.example.baocao.util.Validators
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

class FridgeFragment : Fragment(R.layout.fragment_fridge) {
    private var _binding: FragmentFridgeBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: IngredientAdapter
    private var selectedCategory: String? = null
    private var latestEntities: List<IngredientEntity> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentFridgeBinding.bind(view)
        adapter = IngredientAdapter { navigateToIngredientDetail(it.id) }
        binding.rvIngredients.layoutManager = LinearLayoutManager(requireContext())
        binding.rvIngredients.adapter = adapter
        val viewModel = ViewModelProvider(requireActivity())[FridgeViewModel::class.java]
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allIngredients.collect { entities -> latestEntities = entities; renderFridge(entities) }
            }
        }
        binding.btnAddIngredient.setOnClickListener {
            parentFragmentManager.beginTransaction().replace(R.id.fragment_container, AddIngredientFragment()).addToBackStack(null).commit()
        }
        setupCategoryChips()
    }

    private fun setupCategoryChips() {
        val categories = mapOf(R.id.chipAll to null, R.id.chipVegetable to "Rau củ", R.id.chipMeat to "Thịt", R.id.chipWater to "Nước", R.id.chipEgg to "Trứng", R.id.chipFruit to "Trái cây", R.id.chipFish to "Cá", R.id.chipDry to "Đồ khô", R.id.chipOther to "Khác")
        binding.chipGroupCategory.setOnCheckedStateChangeListener { _, ids -> selectedCategory = categories[ids.firstOrNull() ?: R.id.chipAll]; renderFridge(latestEntities) }
    }

    private fun renderFridge(entities: List<IngredientEntity>) {
        if (_binding == null) return
        val today = SimpleDate.today()
        binding.tvTotalIngredients.text = getString(R.string.fridge_total, entities.size)
        binding.tvUseSoon.text = getString(R.string.fridge_use_soon, entities.count { isExpiringSoon(it.expiryDate, today) })
        val filtered = selectedCategory?.let { category -> entities.filter { it.category.equals(category, true) } } ?: entities
        adapter.updateData(sortIngredients(filtered).map { it.toUiModel(today) })
    }

    private fun navigateToIngredientDetail(id: Long) {
        parentFragmentManager.beginTransaction().replace(R.id.fragment_container, AddIngredientFragment().apply { arguments = Bundle().apply { putLong("ingredient_id", id) } }).addToBackStack(null).commit()
    }

    private fun IngredientEntity.toUiModel(today: SimpleDate): Ingredient {
        val (text, warning) = formatExpiry(expiryDate, today)
        return Ingredient(id, NameVi, quantity.toInt(), unit, text, warning, R.drawable.img_other, formatQuantity(quantity))
    }

    companion object {
        internal fun sortIngredients(entities: List<IngredientEntity>) = entities.sortedWith(compareBy<IngredientEntity>({ Validators.parseFlexibleDate(it.expiryDate.orEmpty()) == null }, { Validators.parseFlexibleDate(it.expiryDate.orEmpty()) }).thenByDescending { it.updatedAt })
        internal fun daysUntilExpiry(expiryDate: String?, today: SimpleDate = SimpleDate.today()): Long? {
            val date = expiryDate?.trim()?.let { Validators.parseFlexibleDate(it) } ?: return null
            fun millis(d: SimpleDate) = Calendar.getInstance().apply { set(d.year, d.month - 1, d.day, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
            return ((millis(date) - millis(today)).toDouble() / TimeUnit.DAYS.toMillis(1)).roundToLong()
        }
        internal fun isExpiringSoon(expiryDate: String?, today: SimpleDate = SimpleDate.today()) = (daysUntilExpiry(expiryDate, today) ?: return false) <= 3L
        internal fun formatExpiry(expiryDate: String?, today: SimpleDate = SimpleDate.today()): Pair<String, Boolean> {
            val days = daysUntilExpiry(expiryDate, today) ?: return if (expiryDate.isNullOrBlank()) "Chưa rõ HSD" to false else expiryDate to false
            return when { days < 0 -> "Đã hết hạn" to true; days == 0L -> "Hết hạn hôm nay" to true; days <= 3 -> "Còn $days ngày" to true; else -> "Còn $days ngày" to false }
        }
        internal fun formatQuantity(value: Double) = if (value % 1.0 == 0.0) value.toLong().toString() else value.toBigDecimal().stripTrailingZeros().toPlainString()
    }
}
```

#### `app/src/main/java/com/example/baocao/ui/fridge/IngredientAdapter.kt`

```kotlin
package com.example.baocao.ui.fridge

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.baocao.R
import com.example.baocao.databinding.ItemIngredientBinding
import com.example.baocao.model.Ingredient

class IngredientAdapter(private var ingredients: List<Ingredient> = emptyList(), private val onItemClick: (Ingredient) -> Unit) : RecyclerView.Adapter<IngredientAdapter.IngredientViewHolder>() {
    fun updateData(newList: List<Ingredient>) { ingredients = newList; notifyDataSetChanged() }
    class IngredientViewHolder(private val binding: ItemIngredientBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Ingredient, click: (Ingredient) -> Unit) {
            binding.ivIngredientIcon.setImageResource(item.imageRes)
            binding.tvIngredientName.text = item.name
            binding.tvIngredientMeta.text = "${item.formattedQuantity} ${item.unit} · ${item.expiry}"
            binding.tvUseSoon.visibility = if (item.shouldUseSoon) View.VISIBLE else View.GONE
            itemView.setOnClickListener { click(item) }
        }
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = IngredientViewHolder(ItemIngredientBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun onBindViewHolder(holder: IngredientViewHolder, position: Int) = holder.bind(ingredients[position], onItemClick)
    override fun getItemCount() = ingredients.size
}
```

### B. Resource và phụ thuộc của chức năng SV03

- Copy `fragment_fridge.xml`, `fragment_add_ingredient.xml`, `item_ingredient.xml` vào `app/src/main/res/layout/` từ dự án gốc; các ID trong layout phải giữ nguyên để View Binding sinh đúng tên.
- Copy các drawable được tham chiếu: `ic_add.xml`, `ic_back.xml`, `ic_calendar.xml`, `ic_arrow_right.xml`, `bg_circle_white.xml`, `bg_ingredient_image.xml`, `bg_orange_tag.xml`, `img_other.xml` và các ảnh nhóm thực phẩm `img_vegetable.xml`, `img_meat.xml`, `img_milk.xml`, `img_egg.xml`, `img_fruit.xml`, `img_fish.xml`, `img_dried_goods.xml`.
- Copy các chuỗi `fridge_*`, `ingredient_icon`, `back`, màu và style được layout tham chiếu từ `res/values/strings.xml`, `colors.xml`, `themes.xml`, `chip_styles.xml`.
- Bật `viewBinding = true`; thêm Room Runtime, Room KTX, Room Compiler KSP, Lifecycle ViewModel KTX, Lifecycle Runtime KTX, Coroutines Android, Material, ConstraintLayout và RecyclerView trong `app/build.gradle.kts`. Đổi `namespace` và `applicationId` thành `com.example.baocao`.

### C. Commit riêng chức năng SV03

```text
git add app/src/main/java/com/example/baocao/model/Ingredient.kt app/src/main/java/com/example/baocao/data/local/IngredientEntity.kt app/src/main/java/com/example/baocao/data/local/IngredientDao.kt app/src/main/java/com/example/baocao/data/local/AppDatabase.kt app/src/main/java/com/example/baocao/data/repository/IngredientRepository.kt app/src/main/java/com/example/baocao/util/SimpleDate.kt app/src/main/java/com/example/baocao/util/Validators.kt app/src/main/java/com/example/baocao/util/IngredientUnit.kt app/src/main/java/com/example/baocao/util/IngredientParser.kt app/src/main/java/com/example/baocao/ui/fridge/FridgeViewModel.kt app/src/main/java/com/example/baocao/ui/fridge/FridgeFragment.kt app/src/main/java/com/example/baocao/ui/fridge/IngredientAdapter.kt app/src/main/res/layout/fragment_fridge.xml app/src/main/res/layout/fragment_add_ingredient.xml app/src/main/res/layout/item_ingredient.xml
git status
git diff --staged
git commit -m "Cập nhật trạng thái thực phẩm và hiển thị cảnh báo"
```

## 3. Chức năng SV01 — Kiểm tra tên, số lượng, hạn sử dụng hợp lệ

Chức năng SV01 dùng lại `Validators.kt` ở trên và phần nhập liệu trong `AddIngredientFragment.kt`. Khi copy chức năng SV01, dùng đầy đủ các file sau:

- `app/src/main/java/com/example/baocao/util/SimpleDate.kt`
- `app/src/main/java/com/example/baocao/util/Validators.kt`
- `app/src/main/java/com/example/baocao/util/IngredientUnit.kt`
- `app/src/main/java/com/example/baocao/util/IngredientParser.kt`
- `app/src/main/java/com/example/baocao/ui/fridge/FridgeViewModel.kt`
- `app/src/main/java/com/example/baocao/ui/fridge/AddIngredientFragment.kt`
- `app/src/main/res/layout/fragment_add_ingredient.xml`

`Validators.kt` ở mục 2 là toàn bộ nội dung hoàn chỉnh. `AddIngredientFragment.kt` phải được copy nguyên văn từ file cùng tên của dự án gốc sau khi thay toàn bộ tiền tố package `com.ute.cuuhotulanh` thành `com.example.baocao`; file phụ thuộc vào `IngredientDao`, `IngredientEntity`, `FridgeViewModel`, `IngredientParser`, `IngredientUnit`, `ValidationMode`, `Validators` và View Binding `FragmentAddIngredientBinding`.

### Commit riêng chức năng SV01

```text
git add app/src/main/java/com/example/baocao/util/SimpleDate.kt app/src/main/java/com/example/baocao/util/Validators.kt app/src/main/java/com/example/baocao/util/IngredientUnit.kt app/src/main/java/com/example/baocao/util/IngredientParser.kt app/src/main/java/com/example/baocao/ui/fridge/FridgeViewModel.kt app/src/main/java/com/example/baocao/ui/fridge/AddIngredientFragment.kt app/src/main/res/layout/fragment_add_ingredient.xml
git status
git diff --staged
git commit -m "Kiểm tra tên số lượng và hạn sử dụng thực phẩm"
```

## 4. Chức năng SV02 — Tìm thực phẩm theo tên hoặc nhóm thực phẩm

Màn hình tủ lạnh hiển thị toàn bộ dữ liệu từ `IngredientDao.getAllIngredients()`, lọc theo nhóm bằng `selectedCategory` và các chip `chipAll`, `chipVegetable`, `chipMeat`, `chipWater`, `chipEgg`, `chipFruit`, `chipFish`, `chipDry`, `chipOther`. Tên được sắp xếp không phân biệt hoa thường trong truy vấn Room.

Các file cần copy:

- `app/src/main/java/com/example/baocao/data/local/IngredientEntity.kt`
- `app/src/main/java/com/example/baocao/data/local/IngredientDao.kt`
- `app/src/main/java/com/example/baocao/data/repository/IngredientRepository.kt`
- `app/src/main/java/com/example/baocao/ui/fridge/FridgeViewModel.kt`
- `app/src/main/java/com/example/baocao/ui/fridge/FridgeFragment.kt`
- `app/src/main/java/com/example/baocao/ui/fridge/IngredientAdapter.kt`
- `app/src/main/res/layout/fragment_fridge.xml`
- `app/src/main/res/layout/item_ingredient.xml`

Các file Kotlin nêu trên đã có toàn bộ nội dung hoàn chỉnh ở mục 2, chỉ cần copy đúng đường dẫn. Layout cần giữ nguyên ID của nhóm chip và RecyclerView. Nếu giao diện có ô tìm kiếm theo tên riêng, thêm logic lọc vào `renderFridge` bằng điều kiện `NameVi.contains(query, ignoreCase = true)` trước khi gọi `adapter.updateData`; không thay đổi truy vấn Room.

### Commit riêng chức năng SV02

```text
git add app/src/main/java/com/example/baocao/data/local/IngredientEntity.kt app/src/main/java/com/example/baocao/data/local/IngredientDao.kt app/src/main/java/com/example/baocao/data/repository/IngredientRepository.kt app/src/main/java/com/example/baocao/ui/fridge/FridgeViewModel.kt app/src/main/java/com/example/baocao/ui/fridge/FridgeFragment.kt app/src/main/java/com/example/baocao/ui/fridge/IngredientAdapter.kt app/src/main/res/layout/fragment_fridge.xml app/src/main/res/layout/item_ingredient.xml
git status
git diff --staged
git commit -m "Tìm thực phẩm theo tên hoặc nhóm thực phẩm"
```

## 5. Push và tích hợp nhóm

Sau khi đã copy mã nguồn, kiểm tra, build và commit riêng từng chức năng:

```text
git push origin challenge/2415053122241
```

Tích hợp vào branch `exam-integration`, tuyệt đối không merge vào `main` trong thời gian thi:

```text
git checkout exam-integration
git pull origin exam-integration
git merge challenge/2415053122241
git push origin exam-integration
```
