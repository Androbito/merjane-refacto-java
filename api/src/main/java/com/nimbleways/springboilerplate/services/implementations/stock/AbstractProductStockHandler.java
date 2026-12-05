package com.nimbleways.springboilerplate.services.implementations.stock;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;

/** Operations shared by every product type: take a unit from stock, or announce a restock delay. */
abstract class AbstractProductStockHandler implements ProductStockHandler {

    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    protected AbstractProductStockHandler(ProductRepository productRepository,
            NotificationService notificationService) {
        this.productRepository = productRepository;
        this.notificationService = notificationService;
    }

    protected NotificationService notifications() {
        return notificationService;
    }

    protected void takeOneFromStock(Product product) {
        product.setAvailable(product.getAvailable() - 1);
        productRepository.save(product);
    }

    protected void notifyDelay(Product product) {
        productRepository.save(product);
        notificationService.sendDelayNotification(product.getLeadTime(), product.getName());
    }

    protected void save(Product product) {
        productRepository.save(product);
    }
}
