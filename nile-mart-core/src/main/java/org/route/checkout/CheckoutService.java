package org.route.checkout;

import lombok.RequiredArgsConstructor;
import org.route.cart.CartView;
import org.route.cart.LineView;
import org.route.cart.ShoppingCart;
import org.route.common.Money;
import org.route.common.OutOfStockException;
import org.route.common.StoreException;
import org.route.model.Governorate;
import org.route.model.Order;
import org.route.model.OrderLine;
import org.route.model.Product;
import org.route.notification.NotificationSender;
import org.route.service.ProductService;
import org.route.shipping.ShippingQuoteService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final ProductService productService;
    private final ShippingQuoteService shippingQuoteService;
    private final TaxCalculator taxCalculator;
    private final OrderRegistry orderRegistry;
    private final List<NotificationSender> senders;

    public Quote quote(ShoppingCart cart, Governorate governorate) {
        if (cart.isEmpty()) {
            throw new StoreException("The cart is empty.");
        }
        BigDecimal subtotal = cart.subtotal();
        BigDecimal vat = taxCalculator.vat(subtotal);
        BigDecimal shipping = shippingQuoteService.quote(governorate, subtotal);
        return new Quote(subtotal, vat, shipping, subtotal.add(vat).add(shipping));
    }


    public synchronized Order placeOrder(ShoppingCart cart, Governorate governorate) {
        synchronized (cart) {
            if (cart.isEmpty()) {
                throw new StoreException("The cart is empty.");
            }
            CartView view = cart.view();
            view.lines().forEach(line -> checkStock(line));
            Quote quote = quote(cart, governorate);
            view.lines().forEach(line -> productService.reduceStock(line.sku(), line.quantity()));

            List<OrderLine> lines = view.lines().stream()
                    .map(line -> new OrderLine(line.sku(), line.name(), line.quantity(), line.linePrice()))
                    .toList();
            Order order = new Order(orderRegistry.nextNumber(), cart.getCustomer(), governorate, lines,
                    quote.subtotal(), quote.vat(), quote.shippingFee(), quote.total());
            orderRegistry.save(order);

            String message = "Order " + order.orderNumber() + " confirmed. Total " + Money.format(order.total()) + " EGP";
            senders.forEach(sender -> sender.send(order.customer(), message));

            cart.clear();
            return order;
        }
    }

    private void checkStock(LineView line) {
        Product product = productService.findBySku(line.sku());
        if (product.getStockQuantity() == 0) {
            throw new OutOfStockException(product.getName() + " is out of stock.");
        }
        if (product.getStockQuantity() < line.quantity()) {
            throw new OutOfStockException("Only " + product.getStockQuantity() + " available for " + product.getName() + ".");
        }
    }
}
