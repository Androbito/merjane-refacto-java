package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.services.implementations.stock.ProductStockHandler;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final Map<ProductType, ProductStockHandler> stockHandlers = new EnumMap<>(ProductType.class);

    public OrderService(OrderRepository orderRepository, List<ProductStockHandler> stockHandlers) {
        this.orderRepository = orderRepository;
        stockHandlers.forEach(handler -> this.stockHandlers.put(handler.supportedType(), handler));
    }

    /**
     * Processes every product of the order (stock decrement or customer notification)
     * and returns the id of the processed order.
     */
    public Long processOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NoSuchElementException("Order " + orderId + " not found"));
        order.getItems().forEach(this::processProduct);
        return order.getId();
    }

    /** Products of an unknown type are ignored, as they always have been. */
    private void processProduct(Product product) {
        ProductType.fromCode(product.getType())
                .map(stockHandlers::get)
                .ifPresent(handler -> handler.handleOrder(product));
    }
}
