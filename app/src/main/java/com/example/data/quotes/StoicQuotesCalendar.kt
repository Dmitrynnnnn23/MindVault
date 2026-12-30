package com.example.data.quotes

import java.util.Calendar

object StoicQuotesCalendar {

    val monthThemes: List<Pair<String, String>> = listOf(
        "Январь" to "Ясность и фокус",
        "Февраль" to "Контроль над собой",
        "Март" to "Дисциплина и привычка",
        "Апрель" to "Учёба и сомнение",
        "Май" to "Действие вместо тревоги",
        "Июнь" to "Препятствия как путь",
        "Июль" to "Время и концентрация",
        "Август" to "Стойкость к трудностям",
        "Сентябрь" to "Глубина мысли",
        "Октябрь" to "Простота и достаточность",
        "Ноябрь" to "Принятие и хладнокровие",
        "Декабрь" to "Итог и верность себе"
    )

    val allQuotes: List<StoicQuote> by lazy {
        stoicQuotesFirstHalf + stoicQuotesSecondHalf
    }

    fun getQuoteForDate(monthOneBased: Int, dayOfMonth: Int): StoicQuote {
        return allQuotes.firstOrNull {
            it.monthIndex == monthOneBased && it.dayOfMonth == dayOfMonth
        } ?: allQuotes.first()
    }

    fun getTodayQuote(calendar: Calendar = Calendar.getInstance()): StoicQuote {
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return getQuoteForDate(month, day)
    }

    fun getQuotesForMonth(monthOneBased: Int): List<StoicQuote> =
        allQuotes.filter { it.monthIndex == monthOneBased }

    fun getThemeForMonth(monthOneBased: Int): String =
        monthThemes.getOrNull((monthOneBased - 1).coerceIn(0, 11))?.second ?: ""

    fun getMonthName(monthOneBased: Int): String =
        monthThemes.getOrNull((monthOneBased - 1).coerceIn(0, 11))?.first ?: ""
}
