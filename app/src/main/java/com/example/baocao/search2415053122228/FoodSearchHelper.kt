package com.example.baocao.search2415053122228

import java.text.Normalizer
import java.util.Locale

data class FoodItem(
    val id: Int,
    val name: String,
    val category: String,
    val quantity: String,
    val expiryDate: String,
    val status: String
)

object FoodSearchHelper {
    const val ALL_CATEGORY = "Tất cả"
    const val STATUS_AVAILABLE = "Còn sử dụng"
    const val STATUS_USED = "Đã dùng"
    const val STATUS_EXPIRED = "Hết hạn"

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    val sampleFoods: List<FoodItem> = listOf(
        FoodItem(1, "Sữa tươi không đường", "Sữa & trứng", "2 hộp", "30/12/2026", STATUS_AVAILABLE),
        FoodItem(2, "Trứng gà ta", "Sữa & trứng", "10 quả", "05/01/2027", STATUS_AVAILABLE),
        FoodItem(3, "Cà rốt Đà Lạt", "Rau củ", "500 g", "02/01/2027", STATUS_AVAILABLE),
        FoodItem(4, "Cải ngọt hữu cơ", "Rau củ", "1 bó", "28/12/2026", STATUS_USED),
        FoodItem(5, "Cá hồi phi lê", "Thịt & cá", "300 g", "29/12/2026", STATUS_AVAILABLE),
        FoodItem(6, "Thịt bò thăn", "Thịt & cá", "400 g", "24/12/2026", STATUS_EXPIRED),
        FoodItem(7, "Nước cam ép", "Đồ uống", "1 chai", "01/01/2027", STATUS_AVAILABLE),
        FoodItem(8, "Trà xanh đóng chai", "Đồ uống", "2 chai", "15/01/2027", STATUS_USED),
        FoodItem(9, "Nước mắm Phú Quốc", "Gia vị", "1 chai", "30/06/2027", STATUS_AVAILABLE),
        FoodItem(10, "Đường cát trắng", "Gia vị", "1 kg", "20/12/2026", STATUS_EXPIRED)
    )

    fun getCategories(items: List<FoodItem>): List<String> {
        val result = mutableListOf(ALL_CATEGORY)
        for (item in items) {
            if (item.category.isNotBlank() && !result.contains(item.category)) {
                result.add(item.category)
            }
        }
        return result
    }

    fun normalize(text: String): String {
        val replaced = text.trim()
            .replace('đ', 'd')
            .replace('Đ', 'd')
            .lowercase(Locale.ROOT)
        val decomposed = Normalizer.normalize(replaced, Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "")
    }

    fun filterFoods(
        items: List<FoodItem>,
        query: String,
        selectedCategory: String
    ): List<FoodItem> {
        val normalizedQuery = normalize(query)
        val filterByCategory = selectedCategory.isNotBlank() && selectedCategory != ALL_CATEGORY

        return items.filter { item ->
            val matchesName = normalizedQuery.isEmpty() ||
                normalize(item.name).contains(normalizedQuery)
            val matchesCategory = !filterByCategory || item.category == selectedCategory
            matchesName && matchesCategory
        }
    }
}
