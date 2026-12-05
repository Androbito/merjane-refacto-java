package com.nimbleways.springboilerplate.services.implementations.stock;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

/**
 * SEASONAL products are only sold during their season. When out of stock, a delay is
 * announced unless the restock would land after the season: the product is then unavailable.
 */
@Component
class SeasonalProductStockHandler extends AbstractProductStockHandler {

    private final Clock clock;

    SeasonalProductStockHandler(ProductRepository productRepository, NotificationService notificationService,
            Clock clock) {
        super(productRepository, notificationService);
        this.clock = clock;
    }

    @Override
    public ProductType supportedType() {
        return ProductType.SEASONAL;
    }

    @Override
    public void handleOrder(Product product) {
        LocalDate today = LocalDate.now(clock);
        boolean inSeason = today.isAfter(product.getSeasonStartDate()) && today.isBefore(product.getSeasonEndDate());

        if (inSeason && product.getAvailable() > 0) {
            takeOneFromStock(product);
        } else if (today.plusDays(product.getLeadTime()).isAfter(product.getSeasonEndDate())) {
            notifications().sendOutOfStockNotification(product.getName());
            product.setAvailable(0);
            save(product);
        } else if (product.getSeasonStartDate().isAfter(today)) {
            notifications().sendOutOfStockNotification(product.getName());
            save(product);
        } else {
            notifyDelay(product);
        }
    }
}
