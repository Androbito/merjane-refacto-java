package com.nimbleways.springboilerplate.services.implementations.stock;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;

import org.springframework.stereotype.Component;

/** NORMAL products: when out of stock, the customer is simply told the restock delay. */
@Component
class NormalProductStockHandler extends AbstractProductStockHandler {

    NormalProductStockHandler(ProductRepository productRepository, NotificationService notificationService) {
        super(productRepository, notificationService);
    }

    @Override
    public ProductType supportedType() {
        return ProductType.NORMAL;
    }

    @Override
    public void handleOrder(Product product) {
        if (product.getAvailable() > 0) {
            takeOneFromStock(product);
        } else if (product.getLeadTime() > 0) {
            notifyDelay(product);
        }
    }
}
