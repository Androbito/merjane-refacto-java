package com.nimbleways.springboilerplate.services.implementations.stock;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

/** EXPIRABLE products are sold normally until their expiry date, then become unavailable. */
@Component
class ExpirableProductStockHandler extends AbstractProductStockHandler {

    private final Clock clock;

    ExpirableProductStockHandler(ProductRepository productRepository, NotificationService notificationService,
            Clock clock) {
        super(productRepository, notificationService);
        this.clock = clock;
    }

    @Override
    public ProductType supportedType() {
        return ProductType.EXPIRABLE;
    }

    @Override
    public void handleOrder(Product product) {
        LocalDate today = LocalDate.now(clock);

        if (product.getAvailable() > 0 && product.getExpiryDate().isAfter(today)) {
            takeOneFromStock(product);
        } else {
            notifications().sendExpirationNotification(product.getName(), product.getExpiryDate());
            product.setAvailable(0);
            save(product);
        }
    }
}
