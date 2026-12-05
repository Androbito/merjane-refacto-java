package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.services.implementations.stock.ProductStockHandler;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@UnitTest
class OrderServiceTests {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductStockHandler normalHandler;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        when(normalHandler.supportedType()).thenReturn(ProductType.NORMAL);
        orderService = new OrderService(orderRepository, List.of(normalHandler));
    }

    @Test
    void dispatchesEachProductToTheHandlerOfItsType() {
        Product normal = product("NORMAL");
        Product unknown = product("MYSTERY");
        when(orderRepository.findById(42L)).thenReturn(Optional.of(new Order(42L, Set.of(normal, unknown))));

        Long processedId = orderService.processOrder(42L);

        assertThat(processedId).isEqualTo(42L);
        verify(normalHandler).handleOrder(normal);
        verify(normalHandler, never()).handleOrder(unknown);
    }

    @Test
    void failsWhenTheOrderDoesNotExist() {
        when(orderRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.processOrder(7L))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("7");
        verify(normalHandler, never()).handleOrder(any());
    }

    private static Product product(String type) {
        return new Product(null, 1, 1, type, type, null, null, null);
    }
}
