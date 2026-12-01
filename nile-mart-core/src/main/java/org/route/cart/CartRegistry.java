package org.route.cart;

import org.route.common.Check;
import org.route.common.NotFoundException;
import org.route.model.Customer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;


@Component
public class CartRegistry {

    private final ObjectProvider<ShoppingCart> provider;
    private final AtomicInteger counter = new AtomicInteger(0);
    private final Map<Integer, ShoppingCart> carts = new ConcurrentHashMap<>();

    public CartRegistry(ObjectProvider<ShoppingCart> provider) {
        this.provider = provider;
    }

    public ShoppingCart open(Customer customer) {
        ShoppingCart cart = provider.getObject();
        cart.open(counter.incrementAndGet(), customer);
        carts.put(cart.getNumber(), cart);
        return cart;
    }

    public ShoppingCart get(int number) {
        return Check.found(Optional.ofNullable(carts.get(number)),
                () -> new NotFoundException("Cart " + number + " was not found."));
    }

    public List<CartView> views() {
        return carts.values().stream()
                .sorted(Comparator.comparingInt(ShoppingCart::getNumber))
                .map(ShoppingCart::view)
                .toList();
    }
}
