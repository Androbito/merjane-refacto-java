package com.nimbleways.springboilerplate.entities;

import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
class ProductTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 7, 15);

    @Test
    void seasonBoundaryDaysAreOutOfSeason() {
        Product product = seasonal(TODAY.minusDays(10), TODAY.plusDays(10));

        assertThat(product.isInSeason(TODAY)).isTrue();
        assertThat(product.isInSeason(TODAY.minusDays(10))).isFalse();
        assertThat(product.isInSeason(TODAY.plusDays(10))).isFalse();
    }

    @Test
    void restockLandingExactlyOnSeasonEndIsStillInSeason() {
        Product product = seasonal(TODAY.minusDays(10), TODAY.plusDays(10));
        product.setLeadTime(10);

        assertThat(product.restockLandsAfterSeason(TODAY)).isFalse();

        product.setLeadTime(11);
        assertThat(product.restockLandsAfterSeason(TODAY)).isTrue();
    }

    @Test
    void productExpiresOnItsExpiryDate() {
        Product product = new Product(null, 1, 1, "EXPIRABLE", "Milk", TODAY, null, null);

        assertThat(product.isExpired(TODAY.minusDays(1))).isFalse();
        assertThat(product.isExpired(TODAY)).isTrue();
        assertThat(product.isExpired(TODAY.plusDays(1))).isTrue();
    }

    @Test
    void stockOperations() {
        Product product = new Product(null, 0, 1, "NORMAL", "Cable", null, null, null);

        assertThat(product.hasStock()).isTrue();
        assertThat(product.hasLeadTime()).isFalse();

        product.takeOneFromStock();
        assertThat(product.hasStock()).isFalse();

        product.setAvailable(7);
        product.markOutOfStock();
        assertThat(product.getAvailable()).isZero();
    }

    private static Product seasonal(LocalDate start, LocalDate end) {
        return new Product(null, 1, 1, "SEASONAL", "Grapes", null, start, end);
    }
}
