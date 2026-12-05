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
class ExpirableProductStockHandlerTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 7, 15);

    @Mock
    private ProductRepository productRepository;
    @Mock
    private NotificationService notificationService;

    private ExpirableProductStockHandler handler;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        handler = new ExpirableProductStockHandler(productRepository, notificationService, fixedClock);
    }

    @Test
    void notExpiredAndInStock_takesOneUnit() {
        Product product = expirable(5, TODAY.plusDays(10));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isEqualTo(4);
        verify(productRepository).save(product);
        verifyNoInteractions(notificationService);
    }

    @Test
    void expired_notifiesExpirationAndResetsStock() {
        Product product = expirable(5, TODAY.minusDays(1));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(productRepository).save(product);
        verify(notificationService).sendExpirationNotification(product.getName(), TODAY.minusDays(1));
    }

    @Test
    void expiringToday_isTreatedAsExpired() {
        Product product = expirable(5, TODAY);

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendExpirationNotification(product.getName(), TODAY);
    }

    @Test
    void notExpiredButOutOfStock_notifiesExpiration() {
        // Legacy behaviour kept as-is: an out-of-stock expirable product is reported as expired.
        Product product = expirable(0, TODAY.plusDays(10));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendExpirationNotification(product.getName(), TODAY.plusDays(10));
    }

    private static Product expirable(int available, LocalDate expiryDate) {
        return new Product(null, 15, available, "EXPIRABLE", "Butter", expiryDate, null, null);
    }
}
