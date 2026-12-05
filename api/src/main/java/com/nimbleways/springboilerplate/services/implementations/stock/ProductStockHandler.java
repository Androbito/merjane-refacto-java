package com.nimbleways.springboilerplate.services.implementations.stock;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;

/**
 * Applies the stock rules of one product type when a product is ordered:
 * either a unit is taken from stock, or the customer is notified why it cannot be.
 */
public interface ProductStockHandler {

    ProductType supportedType();

    void handleOrder(Product product);
}
