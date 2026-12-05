package com.nimbleways.springboilerplate.services.implementations.stock;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;

/** Outcomes shared by every product type: a unit is taken from stock, or the customer is notified. */
abstract class AbstractProductStockHandler implements ProductStockHandler {

    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    protected AbstractProductStockHandler(ProductRepository productRepository,
            NotificationService notificationService) {
        this.productRepository = productRepository;
        this.notificationService = notificationService;
    }

    protected void takeOneFromStock(Product product) {
        product.takeOneFromStock();
        productRepository.save(product);
    }

    protected void notifyDelay(Product product) {
        productRepository.save(product);
        notificationService.sendDelayNotification(product.getLeadTime(), product.getName());
    }

    protected void notifyOutOfStock(Product product) {
        productRepository.save(product);
        notificationService.sendOutOfStockNotification(product.getName());
    }

    protected void notifyExpired(Product product) {
        productRepository.save(product);
        notificationService.sendExpirationNotification(product.getName(), product.getExpiryDate());
    }
}
