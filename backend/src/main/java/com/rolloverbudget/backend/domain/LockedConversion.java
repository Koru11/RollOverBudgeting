package com.rolloverbudget.backend.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Objects;

/**
 * One conversion of foreign money (for example Kyat) into the base currency (Baht), frozen at the
 * rate of the day it happened.
 *
 * <p>This is the heart of "my money must not change value after I convert it". The record is
 * immutable: once created, {@link #baseAmount()} can never change, whatever the exchange rate does
 * tomorrow. The budget only ever uses {@code baseAmount}.
 *
 * <p>Rate convention: {@code foreignPerBase} is how much foreign money one unit of base currency
 * costs, for example 150 MMK per 1 THB.
 */
public record LockedConversion(
        LocalDate date,
        String foreignCurrency,
        BigDecimal foreignAmount,
        BigDecimal foreignPerBase,
        BigDecimal baseAmount) {

    public LockedConversion {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(foreignCurrency, "foreignCurrency");
        if (foreignCurrency.isBlank()) {
            throw new IllegalArgumentException("foreignCurrency must not be blank");
        }
        requirePositive("foreignAmount", foreignAmount);
        requirePositive("foreignPerBase", foreignPerBase);
        requirePositive("baseAmount", baseAmount);
    }

    /**
     * Preferred way: the user records what they actually received. The rate is worked out from it,
     * so the real money in hand is the source of truth (agent and bank rates differ from any
     * published rate).
     */
    public static LockedConversion ofReceived(
            LocalDate date,
            String foreignCurrency,
            BigDecimal foreignAmount,
            BigDecimal baseReceived) {
        requirePositive("foreignAmount", foreignAmount);
        requirePositive("baseReceived", baseReceived);
        BigDecimal rate = foreignAmount.divide(baseReceived, 6, RoundingMode.HALF_UP);
        return new LockedConversion(
                date, foreignCurrency, foreignAmount, rate, Money.round(baseReceived));
    }

    /** Convenience: the user knows the rate, and the base amount is calculated from it. */
    public static LockedConversion ofRate(
            LocalDate date,
            String foreignCurrency,
            BigDecimal foreignAmount,
            BigDecimal foreignPerBase) {
        requirePositive("foreignAmount", foreignAmount);
        requirePositive("foreignPerBase", foreignPerBase);
        BigDecimal base = Money.round(foreignAmount.divide(foreignPerBase, 10, RoundingMode.HALF_UP));
        return new LockedConversion(date, foreignCurrency, foreignAmount, foreignPerBase, base);
    }

    /** Adds up the base-currency value of several conversions, for example a month of income. */
    public static BigDecimal totalBase(Collection<LockedConversion> conversions) {
        Objects.requireNonNull(conversions, "conversions");
        return conversions.stream()
                .map(LockedConversion::baseAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static void requirePositive(String name, BigDecimal value) {
        Objects.requireNonNull(value, name);
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(name + " must be greater than zero");
        }
    }
}
