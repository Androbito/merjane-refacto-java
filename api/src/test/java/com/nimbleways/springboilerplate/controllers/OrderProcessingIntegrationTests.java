package com.nimbleways.springboilerplate.controllers;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Characterization tests: one scenario per business rule of the order processing,
 * exercised end to end through the HTTP endpoint so they stay valid across refactorings.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderProcessingIntegrationTests {

    private static final String NORMAL = "NORMAL";
    private static final String SEASONAL = "SEASONAL";
    private static final String EXPIRABLE = "EXPIRABLE";

    private final LocalDate today = LocalDate.now();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private ProductRepository productRepository;
    @MockBean
    private NotificationService notificationService;

    @Test
    void returnsTheProcessedOrderId() throws Exception {
        Order order = orderWith(product(NORMAL, 5, 3));

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(order.getId()));
    }

    @Test
    void productsOfUnknownTypeAreLeftUntouched() throws Exception {
        Product product = product("MYSTERY", 5, 3);

        process(orderWith(product));

        assertThat(available(product)).isEqualTo(5);
        verifyNoNotification();
    }

    @Nested
    class NormalProducts {

        @Test
        void inStock_decrementsAvailability() throws Exception {
            Product product = product(NORMAL, 5, 3);

            process(orderWith(product));

            assertThat(available(product)).isEqualTo(4);
            verifyNoNotification();
        }

        @Test
        void outOfStock_notifiesTheDelay() throws Exception {
            Product product = product(NORMAL, 0, 10);

            process(orderWith(product));

            assertThat(available(product)).isZero();
            verify(notificationService).sendDelayNotification(10, product.getName());
        }

        @Test
        void outOfStockWithoutLeadTime_doesNothing() throws Exception {
            Product product = product(NORMAL, 0, 0);

            process(orderWith(product));

            assertThat(available(product)).isZero();
            verifyNoNotification();
        }
    }

    @Nested
    class SeasonalProducts {

        @Test
        void inSeasonAndInStock_decrementsAvailability() throws Exception {
            Product product = seasonal(5, 3, today.minusDays(10), today.plusDays(30));

            process(orderWith(product));

            assertThat(available(product)).isEqualTo(4);
            verifyNoNotification();
        }

        @Test
        void inSeasonOutOfStock_restockBeforeSeasonEnd_notifiesTheDelay() throws Exception {
            Product product = seasonal(0, 3, today.minusDays(10), today.plusDays(30));

            process(orderWith(product));

            assertThat(available(product)).isZero();
            verify(notificationService).sendDelayNotification(3, product.getName());
        }

        @Test
        void inSeasonOutOfStock_restockAfterSeasonEnd_notifiesOutOfStock() throws Exception {
            Product product = seasonal(0, 40, today.minusDays(10), today.plusDays(30));

            process(orderWith(product));

            assertThat(available(product)).isZero();
            verify(notificationService).sendOutOfStockNotification(product.getName());
            verify(notificationService, never()).sendDelayNotification(anyInt(), anyString());
        }

        @Test
        void beforeSeasonStart_notifiesOutOfStockAndKeepsAvailability() throws Exception {
            Product product = seasonal(5, 3, today.plusDays(10), today.plusDays(60));

            process(orderWith(product));

            assertThat(available(product)).isEqualTo(5);
            verify(notificationService).sendOutOfStockNotification(product.getName());
        }

        @Test
        void afterSeasonEnd_notifiesOutOfStockAndResetsAvailability() throws Exception {
            Product product = seasonal(5, 3, today.minusDays(60), today.minusDays(10));

            process(orderWith(product));

            assertThat(available(product)).isZero();
            verify(notificationService).sendOutOfStockNotification(product.getName());
        }
    }

    @Nested
    class ExpirableProducts {

        @Test
        void notExpiredAndInStock_decrementsAvailability() throws Exception {
            Product product = expirable(5, 3, today.plusDays(10));

            process(orderWith(product));

            assertThat(available(product)).isEqualTo(4);
            verifyNoNotification();
        }

        @Test
        void expired_notifiesExpirationAndResetsAvailability() throws Exception {
            Product product = expirable(5, 3, today.minusDays(1));

            process(orderWith(product));

            assertThat(available(product)).isZero();
            verify(notificationService).sendExpirationNotification(product.getName(), today.minusDays(1));
        }

        @Test
        void expiringToday_isTreatedAsExpired() throws Exception {
            Product product = expirable(5, 3, today);

            process(orderWith(product));

            assertThat(available(product)).isZero();
            verify(notificationService).sendExpirationNotification(product.getName(), today);
        }

        @Test
        void notExpiredButOutOfStock_notifiesExpiration() throws Exception {
            // Legacy behaviour kept as-is: an out-of-stock expirable product is reported as expired.
            Product product = expirable(0, 3, today.plusDays(10));

            process(orderWith(product));

            assertThat(available(product)).isZero();
            verify(notificationService).sendExpirationNotification(product.getName(), today.plusDays(10));
        }
    }

    // --- helpers -----------------------------------------------------------------

    private void process(Order order) throws Exception {
        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId()))
                .andExpect(status().isOk());
    }

    private Order orderWith(Product... products) {
        Order order = new Order();
        order.setItems(Set.of(products));
        return orderRepository.save(order);
    }

    private Product product(String type, int available, int leadTime) {
        return save(new Product(null, leadTime, available, type, type + " product", null, null, null));
    }

    private Product seasonal(int available, int leadTime, LocalDate seasonStart, LocalDate seasonEnd) {
        return save(new Product(null, leadTime, available, SEASONAL, "Seasonal product", null, seasonStart, seasonEnd));
    }

    private Product expirable(int available, int leadTime, LocalDate expiryDate) {
        return save(new Product(null, leadTime, available, EXPIRABLE, "Expirable product", expiryDate, null, null));
    }

    private Product save(Product product) {
        return productRepository.save(product);
    }

    private int available(Product product) {
        return productRepository.findById(product.getId()).orElseThrow().getAvailable();
    }

    private void verifyNoNotification() {
        verify(notificationService, never()).sendDelayNotification(anyInt(), anyString());
        verify(notificationService, never()).sendOutOfStockNotification(anyString());
        verify(notificationService, never()).sendExpirationNotification(anyString(), any());
    }
}
