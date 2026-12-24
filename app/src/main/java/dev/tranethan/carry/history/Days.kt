package dev.tranethan.carry.history

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val weekday = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)
private val thisYear = DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH)
private val otherYear = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

fun olderDayText(day: LocalDate, today: LocalDate): String = day.format(
    when {
        day < today && day > today.minusWeeks(1) -> weekday
        day.year == today.year -> thisYear
        else -> otherYear
    },
)
