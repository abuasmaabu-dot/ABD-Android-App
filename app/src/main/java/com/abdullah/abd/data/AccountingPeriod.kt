package com.abdullah.abd.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class AccountingPeriod(val start: LocalDate) {
    init { require(start.dayOfWeek == DayOfWeek.FRIDAY) }
    val end: LocalDate get() = start.plusDays(6)
    val monday: LocalDate get() = start.plusDays(3)
    val key: String get() = start.toString()
    val previous: AccountingPeriod get() = AccountingPeriod(start.minusWeeks(1))
    fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)
    fun isCollectionDay(date: LocalDate): Boolean = contains(date) && !date.isAfter(monday)
    fun canRequestClosing(date: LocalDate, mondaySubmissionConfirmed: Boolean): Boolean =
        mondaySubmissionConfirmed && contains(date) && !date.isBefore(monday)

    companion object {
        val zone: ZoneId = ZoneId.of("Asia/Dubai")
        fun today(): LocalDate = LocalDate.now(zone)
        fun forDate(date: LocalDate = today()): AccountingPeriod =
            AccountingPeriod(date.with(TemporalAdjusters.previousOrSame(DayOfWeek.FRIDAY)))
    }
}
