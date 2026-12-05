package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;

import java.time.LocalDate;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
            ProductService productService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.productService = productService;
    }

    /**
     * Processes every product of the order (stock decrement or customer notification)
     * and returns the id of the processed order.
     */
    public Long processOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NoSuchElementException("Order " + orderId + " not found"));
        for (Product product : order.getItems()) {
            processProduct(product);
        }
        return order.getId();
    }

    private void processProduct(Product p) {
        if (p.getType().equals("NORMAL")) {
            if (p.getAvailable() > 0) {
                p.setAvailable(p.getAvailable() - 1);
                productRepository.save(p);
            } else {
                int leadTime = p.getLeadTime();
                if (leadTime > 0) {
                    productService.notifyDelay(leadTime, p);
                }
            }
        } else if (p.getType().equals("SEASONAL")) {
            if ((LocalDate.now().isAfter(p.getSeasonStartDate()) && LocalDate.now().isBefore(p.getSeasonEndDate())
                    && p.getAvailable() > 0)) {
                p.setAvailable(p.getAvailable() - 1);
                productRepository.save(p);
            } else {
                productService.handleSeasonalProduct(p);
            }
        } else if (p.getType().equals("EXPIRABLE")) {
            if (p.getAvailable() > 0 && p.getExpiryDate().isAfter(LocalDate.now())) {
                p.setAvailable(p.getAvailable() - 1);
                productRepository.save(p);
            } else {
                productService.handleExpiredProduct(p);
            }
        }
    }
}
