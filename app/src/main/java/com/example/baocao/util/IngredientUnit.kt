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