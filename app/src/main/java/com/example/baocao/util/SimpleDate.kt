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