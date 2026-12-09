package com.rolloverbudget.backend.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The outcome for one budget day.
 *
 * @param allowance the daily allowance received that day
 * @param spent total daily spending that day (credits make it smaller)
 * @param balance running balance at the end of the day; negative means a deficit carried forward
 */
public record DayResult(LocalDate date, BigDecimal allowance, BigDecimal spent, BigDecimal balance) {}
