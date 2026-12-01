package org.route.pricing;

import org.route.common.Money;
import org.route.model.Product;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class PromotionalPricingService implements PricingService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BigDecimal discountPercent;

    public PromotionalPricingService(@Value("${store.discount-amount}") BigDecimal discountPercent) {
        this.discountPercent = discountPercent;
    }

    @Override
    public BigDecimal getPrice(Product product, int qty) {
        BigDecimal gross = product.getPrice().multiply(BigDecimal.valueOf(qty));
        BigDecimal payable = gross.multiply(HUNDRED.subtract(discountPercent))
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        return Money.scale(payable);
    }
}
