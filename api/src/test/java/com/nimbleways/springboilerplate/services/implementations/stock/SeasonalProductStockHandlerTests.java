package com.nimbleways.springboilerplate.services.implementations.stock;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
@UnitTest
class SeasonalProductStockHandlerTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 7, 15);

    @Mock
    private ProductRepository productRepository;
    @Mock
    private NotificationService notificationService;

    private SeasonalProductStockHandler handler;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        handler = new SeasonalProductStockHandler(productRepository, notificationService, fixedClock);
    }

    @Test
    void inSeasonAndInStock_takesOneUnit() {
        Product product = seasonal(5, 3, TODAY.minusDays(30), TODAY.plusDays(30));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isEqualTo(4);
        verify(productRepository).save(product);
        verifyNoInteractions(notificationService);
    }

    @Test
    void inSeasonOutOfStock_restockWithinSeason_notifiesTheDelay() {
        Product product = seasonal(0, 3, TODAY.minusDays(30), TODAY.plusDays(30));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(productRepository).save(product);
        verify(notificationService).sendDelayNotification(3, product.getName());
    }

    @Test
    void inSeasonOutOfStock_restockAfterSeasonEnd_notifiesOutOfStock() {
        Product product = seasonal(0, 40, TODAY.minusDays(30), TODAY.plusDays(30));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(productRepository).save(product);
        verify(notificationService).sendOutOfStockNotification(product.getName());
    }

    @Test
    void restockExactlyOnSeasonEnd_isStillDeliverable() {
        Product product = seasonal(0, 30, TODAY.minusDays(30), TODAY.plusDays(30));

        handler.handleOrder(product);

        verify(notificationService).sendDelayNotification(30, product.getName());
    }

    @Test
    void beforeSeasonStart_notifiesOutOfStockWithoutTouchingStock() {
        Product product = seasonal(5, 3, TODAY.plusDays(10), TODAY.plusDays(60));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isEqualTo(5);
        verify(productRepository).save(product);
        verify(notificationService).sendOutOfStockNotification(product.getName());
    }

    @Test
    void afterSeasonEnd_notifiesOutOfStockAndResetsStock() {
        Product product = seasonal(5, 3, TODAY.minusDays(60), TODAY.minusDays(10));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendOutOfStockNotification(product.getName());
    }

    private static Product seasonal(int available, int leadTime, LocalDate seasonStart, LocalDate seasonEnd) {
        return new Product(null, leadTime, available, "SEASONAL", "Watermelon", null, seasonStart, seasonEnd);
    }
}
