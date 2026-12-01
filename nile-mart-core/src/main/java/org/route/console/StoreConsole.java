package org.route.console;

import org.route.cart.CartRegistry;
import org.route.cart.CartView;
import org.route.cart.ShoppingCart;
import org.route.checkout.CheckoutService;
import org.route.checkout.Quote;
import org.route.common.Money;
import org.route.common.StoreException;
import org.route.model.Customer;
import org.route.model.Governorate;
import org.route.model.Order;
import org.route.service.ProductService;

import java.util.Scanner;

public class StoreConsole {

    private final CartRegistry cartRegistry;
    private final ProductService productService;
    private final CheckoutService checkoutService;

    public StoreConsole(CartRegistry cartRegistry, ProductService productService, CheckoutService checkoutService) {
        this.cartRegistry = cartRegistry;
        this.productService = productService;
        this.checkoutService = checkoutService;
    }

    public void run() {
        Scanner in = new Scanner(System.in);
        boolean running = true;
        while (running) {
            printMenu();
            String choice = in.nextLine().strip();
            try {
                switch (choice) {
                    case "1" -> showProducts();
                    case "2" -> createCart(in);
                    case "3" -> addProduct(in);
                    case "4" -> showCart(in);
                    case "5" -> checkOut(in);
                    case "0" -> running = false;
                    default -> System.out.println("Please choose a number from the menu.");
                }
            } catch (StoreException e) {
                System.out.println(e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println(" NILEMART ");
        System.out.println("1. Show products");
        System.out.println("2. Create a cart");
        System.out.println("3. Add a product to a cart");
        System.out.println("4. Show a cart");
        System.out.println("5. Check out a cart");
        System.out.println("0. Exit");
        System.out.print("> ");
    }

    private void showProducts() {
        productService.groupByCategory().forEach((category, products) -> {
            System.out.println(category.getLabel());
            products.forEach(p -> System.out.printf("  %-12s %-28s %12s EGP   %s%n", p.getSku(), p.getName(),
                    Money.format(p.getPrice()), p.getStockQuantity() == 0 ? "Out of stock" : p.getStockQuantity() + " in stock"));
        });
    }

    private void createCart(Scanner in) {
        System.out.print("Full name: ");
        String name = in.nextLine();
        System.out.print("Phone (11 digits): ");
        String phone = in.nextLine();
        System.out.print("Email (optional): ");
        String email = in.nextLine();
        Customer customer = new Customer(name, phone, email);
        ShoppingCart cart = cartRegistry.open(customer);
        System.out.println("Cart " + cart.getNumber() + " created for " + customer.fullName() + ".");
    }

    private void addProduct(Scanner in) {
        ShoppingCart cart = askCart(in);
        System.out.print("SKU: ");
        String sku = in.nextLine().strip();
        System.out.print("Quantity: ");
        int qty = Integer.parseInt(in.nextLine().strip());
        cart.addItem(sku, qty);
        System.out.println("Added " + qty + " x " + productService.findBySku(sku).getName() + " to cart " + cart.getNumber() + ".");
    }

    private void showCart(Scanner in) {
        printCart(askCart(in).view());
    }

    private void checkOut(Scanner in) {
        ShoppingCart cart = askCart(in);
        System.out.print("Governorate (e.g. GIZA): ");
        Governorate governorate = parseGovernorate(in.nextLine());
        Quote quote = checkoutService.quote(cart, governorate);
        System.out.println("Subtotal " + Money.format(quote.subtotal()) + " | VAT " + Money.format(quote.vat())
                + " | Shipping " + Money.format(quote.shippingFee()) + " | Total " + Money.format(quote.total()) + " EGP");
        Order order = checkoutService.placeOrder(cart, governorate);
        System.out.println("Order " + order.orderNumber() + " placed.");
    }

    private ShoppingCart askCart(Scanner in) {
        System.out.print("Cart number: ");
        int number = Integer.parseInt(in.nextLine().strip());
        return cartRegistry.get(number);
    }

    private Governorate parseGovernorate(String text) {
        try {
            return Governorate.valueOf(text.strip().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException e) {
            throw new StoreException("Governorate " + text.strip() + " is not known.", e);
        }
    }

    private void printCart(CartView cart) {
        System.out.println("Cart " + cart.number() + " - " + cart.customer().fullName());
        if (cart.empty()) {
            System.out.println("  This cart is empty.");
        }
        cart.lines().forEach(line -> System.out.printf("  %-28s x%-3d %12s EGP%n",
                line.name(), line.quantity(), Money.format(line.linePrice())));
        System.out.println("  Subtotal: " + Money.format(cart.subtotal()) + " EGP");
    }
}
