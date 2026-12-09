package com.rolloverbudget.backend.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class LockedConversionTest {

    private static final LocalDate NOV_29 = LocalDate.of(2026, 11, 29);
    private static final LocalDate NOV_30 = LocalDate.of(2026, 11, 30);

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void recordsWhatWasActuallyReceivedAndWorksOutTheRate() {
        LockedConversion conversion =
                LockedConversion.ofReceived(NOV_29, "MMK", bd("100000"), bd("665"));

        assertThat(conversion.baseAmount()).isEqualByComparingTo("665.00");
        assertThat(conversion.foreignPerBase()).isEqualByComparingTo("150.375940");
    }

    @Test
    void convertsAtTheRateOfTheDayWhenTheRateIsKnown() {
        LockedConversion conversion =
                LockedConversion.ofRate(NOV_29, "MMK", bd("100000"), bd("150"));

        assertThat(conversion.baseAmount()).isEqualByComparingTo("666.67");
    }

    @Test
    void aLaterWorseRateNeverChangesAnEarlierConversion() {
        LockedConversion saturday =
                LockedConversion.ofReceived(NOV_29, "MMK", bd("100000"), bd("665"));
        LockedConversion sunday =
                LockedConversion.ofReceived(NOV_30, "MMK", bd("100000"), bd("625"));

        // The same 100,000 MMK buys less the next day, but money already converted keeps its value.
        assertThat(saturday.baseAmount()).isEqualByComparingTo("665");
        assertThat(sunday.baseAmount()).isEqualByComparingTo("625");
        assertThat(LockedConversion.totalBase(List.of(saturday, sunday)))
                .isEqualByComparingTo("1290");
    }

    @Test
    void totalOfNoConversionsIsZero() {
        assertThat(LockedConversion.totalBase(List.of())).isEqualByComparingTo("0");
    }

    @Test
    void rejectsAmountsAndRatesThatAreNotPositive() {
        assertThatThrownBy(() -> LockedConversion.ofReceived(NOV_29, "MMK", bd("0"), bd("665")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LockedConversion.ofReceived(NOV_29, "MMK", bd("100000"), bd("-5")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LockedConversion.ofRate(NOV_29, "MMK", bd("100000"), bd("0")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsABlankCurrencyCode() {
        assertThatThrownBy(() -> LockedConversion.ofReceived(NOV_29, " ", bd("1000"), bd("7")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
