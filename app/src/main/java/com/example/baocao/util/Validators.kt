package com.example.baocao.util

import java.text.Normalizer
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

    fun normalizeForSearch(input: String): String {
        val withoutDiacritics = Normalizer.normalize(input.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return withoutDiacritics.replace('đ', 'd')
    }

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