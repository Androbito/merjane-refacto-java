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
class NormalProductStockHandlerTests {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private NotificationService notificationService;

    private NormalProductStockHandler handler;

    @BeforeEach
    void setUp() {
        handler = new NormalProductStockHandler(productRepository, notificationService);
    }

    @Test
    void inStock_takesOneUnit() {
        Product product = normal(5, 3);

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isEqualTo(4);
        verify(productRepository).save(product);
        verifyNoInteractions(notificationService);
    }

    @Test
    void outOfStock_notifiesTheLeadTime() {
        Product product = normal(0, 10);

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(productRepository).save(product);
        verify(notificationService).sendDelayNotification(10, product.getName());
    }

    @Test
    void outOfStockWithoutLeadTime_doesNothing() {
        Product product = normal(0, 0);

        handler.handleOrder(product);

        verifyNoInteractions(productRepository, notificationService);
    }

    private static Product normal(int available, int leadTime) {
        return new Product(null, leadTime, available, "NORMAL", "USB Cable", null, null, null);
    }
}
