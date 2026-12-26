package com.example.baocao.search2415053122228

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodSearchHelperTest {

    private val foods = FoodSearchHelper.sampleFoods

    @Test
    fun searchSua_ignoresDiacritics() {
        val result = FoodSearchHelper.filterFoods(foods, "sua", FoodSearchHelper.ALL_CATEGORY)
        assertEquals(1, result.size)
        assertEquals("Sữa tươi không đường", result.first().name)
    }

    @Test
    fun searchTrungUppercase_ignoresCaseAndDiacritics() {
        val result = FoodSearchHelper.filterFoods(foods, "TRUNG", FoodSearchHelper.ALL_CATEGORY)
        assertEquals(1, result.size)
        assertEquals("Trứng gà ta", result.first().name)
    }

    @Test
    fun normalizeAndSearch_handlesLowerAndUpperDWithStroke() {
        assertEquals("duong", FoodSearchHelper.normalize("Đường"))
        assertEquals("da lat", FoodSearchHelper.normalize("đà lạt"))

        val byLower = FoodSearchHelper.filterFoods(foods, "đường", FoodSearchHelper.ALL_CATEGORY)
        val byPlain = FoodSearchHelper.filterFoods(foods, "duong", FoodSearchHelper.ALL_CATEGORY)
        assertTrue(byLower.any { it.name == "Đường cát trắng" })
        assertTrue(byPlain.any { it.name == "Đường cát trắng" })

        val byUpper = FoodSearchHelper.filterFoods(foods, "ĐÀ LẠT", FoodSearchHelper.ALL_CATEGORY)
        assertEquals(1, byUpper.size)
        assertEquals("Cà rốt Đà Lạt", byUpper.first().name)
    }

    @Test
    fun filterByCategory_returnsOnlyMatchingCategory() {
        val result = FoodSearchHelper.filterFoods(foods, "", "Rau củ")
        assertEquals(2, result.size)
        assertTrue(result.all { it.category == "Rau củ" })
    }

    @Test
    fun combinedFilter_queryCaAndMeatFishCategory() {
        val result = FoodSearchHelper.filterFoods(foods, "ca", "Thịt & cá")
        assertEquals(1, result.size)
        assertEquals("Cá hồi phi lê", result.first().name)
    }

    @Test
    fun nonMatchingQuery_returnsEmptyList() {
        val result = FoodSearchHelper.filterFoods(foods, "khongtontai123", FoodSearchHelper.ALL_CATEGORY)
        assertTrue(result.isEmpty())
    }
}
