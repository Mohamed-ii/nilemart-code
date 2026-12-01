package org.route.cart;

import lombok.Getter;
import org.route.common.Money;
import org.route.common.OutOfStockException;
import org.route.common.StoreException;
import org.route.model.Customer;
import org.route.model.Product;
import org.route.service.ProductService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Scope("prototype")
public class ShoppingCart {

    private final ProductService productService;
    private final int maxQuantityPerProduct;

    @Getter
    private int number;
    @Getter
    private Customer customer;

    private final Map<String, Integer> lines = new LinkedHashMap<>();

    public ShoppingCart(ProductService productService,
                        @Value("${store.max-quantity-per-product}") int maxQuantityPerProduct) {
        this.productService = productService;
        this.maxQuantityPerProduct = maxQuantityPerProduct;
    }

    public synchronized void open(int number, Customer customer) {
        if (this.customer != null) {
            throw new IllegalStateException("Cart " + this.number + " is already open.");
        }
        this.number = number;
        this.customer = customer;
    }

    public synchronized void addItem(String sku, int qty) {
        if (qty < 1) {
            throw new StoreException("The quantity must be at least 1.");
        }
        Product product = productService.findBySku(sku);
        if (product.getStockQuantity() == 0) {
            throw new OutOfStockException(product.getName() + " is out of stock.");
        }
        int newQty = lines.getOrDefault(sku, 0) + qty;
        if (newQty > maxQuantityPerProduct) {
            throw new StoreException("You can add at most " + maxQuantityPerProduct + " of " + product.getName() + ".");
        }
        if (newQty > product.getStockQuantity()) {
            throw new OutOfStockException("Only " + product.getStockQuantity() + " available for " + product.getName() + ".");
        }
        lines.put(sku, newQty);
    }

    public synchronized BigDecimal subtotal() {
        return lines.entrySet().stream()
                .map(line -> productService.getPrice(line.getKey(), line.getValue()))
                .reduce(Money.ZERO, BigDecimal::add);
    }

    public synchronized boolean isEmpty() {
        return lines.isEmpty();
    }

    public synchronized void clear() {
        lines.clear();
    }

    public synchronized Map<String, Integer> lines() {
        return Collections.unmodifiableMap(lines);
    }

    public synchronized CartView view() {
        List<LineView> lineViews = lines.entrySet().stream()
                .map(line -> new LineView(line.getKey(),
                        productService.findBySku(line.getKey()).getName(),
                        line.getValue(),
                        productService.getPrice(line.getKey(), line.getValue())))
                .toList();
        int itemCount = lineViews.stream().mapToInt(LineView::quantity).sum();
        BigDecimal subtotal = lineViews.stream().map(LineView::linePrice).reduce(Money.ZERO, BigDecimal::add);
        return new CartView(number, customer, lineViews, itemCount, subtotal, lineViews.isEmpty());
    }
}
