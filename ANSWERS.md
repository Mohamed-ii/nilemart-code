# NileMart – answers

Written from reading and reasoning about the code. The sandbox I built it in could not download Maven
dependencies, so the checkpoint "try it" experiments (removing @Primary, the circular dependency, and so on)
are answered from how Spring behaves – please run them once yourself and confirm.

## Checkpoint 1

1. `new StandardPricingService()` is in `ManualWiring` (the class that builds the graph by hand). To switch to
   promotional pricing I edit `ManualWiring` – the line that creates `pricing`.
2. No. `ProductService` only knows the `PricingService` interface and receives it through its constructor, so any
   implementation fits.
3. With 60 such classes, one big "wiring" class would own all the `new` calls and every change of an implementation
   would have to be made there by hand. That is the job Spring's container takes over.
4. The entry is stored in the bucket chosen by the old hash code. After the sku changes, `hashCode` points to another
   bucket, so `get`/`containsKey` with the key no longer finds it – the entry is "lost" inside the map.

## Checkpoint 2

1. The bean names list contains `appConfig`, `inMemoryProductRepository`, `productService`,
   `standardPricingService`, `promotionalPricingService` (plus Spring's internal processors). `Product`, `Category`,
   `Money`, `Check` and the exceptions are not there: they have no stereotype annotation – they are data or
   utilities, created with `new` (or never created), not managed by the container.
2. Spring throws `NoUniqueBeanDefinitionException` for `PricingService` and names the two candidates:
   `promotionalPricingService` and `standardPricingService`.
3. No. `@ComponentScan` only registers a bean definition (the recipe). The container creates the singleton later,
   during refresh, when it instantiates the singletons.

## Checkpoint 3

1. `ZoneShippingCalculator` is marked `@Primary` on the bean, so the first parameter (no qualifier) gets it.
   `FreeShippingCalculator` is named `"freeShipping"` and the second parameter asks for it with
   `@Qualifier("freeShipping")` at the injection point.
2. Nothing breaks: `ZoneShippingCalculator` is still the only `@Primary`, so the first parameter still gets it, and the
   qualifier still finds `freeShipping` by name. The third calculator is simply never injected there. If the third one
   were also marked `@Primary`, there would be two primaries and Spring throws `NoUniqueBeanDefinitionException`
   ("more than one 'primary' bean"). A consumer that asks for the interface when no bean is primary would fail the same way.
3. `quote(Governorate.CAIRO, new BigDecimal("5000.00"))` is `0.00` and
   `quote(Governorate.MATROUH, new BigDecimal("999999.00"))` is `120.00`.
4. None. A new `@Component` class that implements `NotificationSender` is found by scanning and joins the
   `List<NotificationSender>` automatically (add `@Order` to place it).

## Checkpoint 4

1. `context.getBean(ProductService.class) == context.getBean(ProductService.class)` is `true` (singleton);
   the same line for `ShoppingCart` is `false` (prototype). `Main` prints both at Stage 4.
2. It prints once. The repository is a singleton: the container builds it once and calls `@PostConstruct` once after
   construction, not at every `getBean`.
3. A singleton is built once, so its constructor parameter is one cart for the whole life of the application – every
   customer would share it. The container has to be asked for each new cart: that is `CartRegistry`, through
   `ObjectProvider<ShoppingCart>.getObject()`.
4. `lines.get(sku)` returns `null` for an SKU that is not in the cart, and `null + qty` unboxes the `Integer` –
   `NullPointerException`. `getOrDefault(sku, 0)` gives 0 instead.
5. A `LinkedHashMap` keeps insertion order, so the cart shows lines in the order the customer added them; a `HashMap`
   gives no order.

## Checkpoint 6

1. The names include `productController`, `cartController`, `checkoutController`, `orderController`,
   `globalExceptionHandler`, `cartRegistry` and the three `WebConfig` beans (`templateResolver`, `templateEngine`,
   `thymeleafViewResolver`). The task names five controller classes: four `@Controller` classes plus the
   `@ControllerAdvice`. `StoreConsole` is not in the list: it is a plain object that `Main` builds with `new`.
2. `CartRegistry.open`: `ShoppingCart cart = provider.getObject();` – the `ObjectProvider` asks the container for a
   new prototype cart every time. Controllers never hold a cart; they call the registry.
3. Both front doors receive the same singleton `CartRegistry` from the container, so they see the same carts. If
   `StoreConsole` created its own `new CartRegistry(...)`, the console would have a second, separate map: a cart made
   in the console would not appear in the browser (and the other way round).
4. After a POST, returning a view name would render the page as the response of the POST, so F5 resends the form
   (a second cart/order/item). `redirect:/carts/N` makes the browser issue a new GET, so F5 just reloads the page
   (Post/Redirect/Get, WEB-03).
5. `synchronized` on `CheckoutService.placeOrder` decides who wins: the second thread waits, then finds the cart empty
   (or the stock gone). The loser sees the error page, e.g. 400 "The cart is empty." or 409 "Only N available for …".
6. The class is no longer a bean/handler, so no URL is mapped to `/carts` and friends. The browser shows Tomcat's own
   404 page for `/carts`, and the server log shows no error: the other controllers still work.

## Principles

| Principle | Where it appears |
|---|---|
| Encapsulation | `Product` and `ShoppingCart`: private fields, `lines()` returns an unmodifiable map, no quantity setter, `open` works once. |
| Abstraction, interfaces | `ProductService` depends on `ProductRepository` and `PricingService`; `ShippingQuoteService` on `ShippingCalculator`; `CheckoutService` on `NotificationSender`. |
| Polymorphism | `CheckoutService.placeOrder` calls `senders.forEach(sender -> sender.send(...))`; `GlobalExceptionHandler` uses `ex.status()`. |
| Inheritance | `AbstractNotificationSender` holds the final `send`; `SmsNotificationSender`/`EmailNotificationSender` only supply channel and address. `NotFoundException`/`OutOfStockException` extend `StoreException`. |
| Composition over inheritance | `CheckoutService` has five collaborators and extends nothing. |
| SOLID | S: `TaxCalculator` (only VAT). O: a new `NotificationSender` or `ShippingCalculator` needs no edit of existing classes. L: `ZoneShippingCalculator` and `FreeShippingCalculator` replace each other. I: `NotificationSender` has two methods. D: constructors take interfaces or beans, no `new` of a collaborator inside a bean. |
| Generics | `Repository<T, ID>` and `Check.found(Optional<T>, Supplier<? extends StoreException>)`. |
| Collections | `ConcurrentHashMap` (`InMemoryProductRepository`, `CartRegistry`), `LinkedHashMap` (`ShoppingCart.lines`), `EnumMap` (`ProductService.groupByCategory`), `EnumSet` (`Zone.governorates`), `CopyOnWriteArrayList` (`OrderRegistry`). |
| Streams and lambdas | `ShoppingCart.subtotal`, `ProductService.groupByCategory` and `search`, `OrderRegistry.revenue`, `CartRegistry.views`. |
| Optional | `ProductRepository.findBySku`, `OrderRegistry.findByNumber`; read with `Check.found`, never `.get()`. |
| Exceptions | The `StoreException` family (unchecked); `InMemoryProductRepository.loadCatalog` wraps the checked `IOException` with its cause. |
| Immutability, records | `Customer`, `Order`, `OrderLine`, `Quote`, `CartView`, `LineView` – compact constructors, `List.copyOf`, no setters. |
| Enums | `Zone`, `Governorate`, `Category` – fields, constructors, methods. |
| equals, hashCode, toString | `Product`: `@EqualsAndHashCode` on the sku only; proved with a `HashSet` in Stage 1 (`ManualWiring`). |
| Numbers and BigDecimal | `Money`, `ShippingQuoteService` (`compareTo` against the threshold); `getOrDefault` avoids a null `Integer` in `ShoppingCart.addItem`. |
| static, final, nested | `Money` and `Check` are final with a private constructor; constants are `static final`; fields are final unless they must change. |
| Default methods | `ProductRepository.findBySku`, `NotificationSender.supports`. |
| Concurrency | `CartRegistry` (`AtomicInteger`, `ConcurrentHashMap`), `OrderRegistry` (`AtomicInteger`, `CopyOnWriteArrayList`), `CheckoutService.placeOrder` (`synchronized`), `ShoppingCart.addItem` (`synchronized`). |
| I/O, try-with-resources | `InMemoryProductRepository.loadCatalog` (`BufferedReader`) and `Main` (server and container closed in order). |
| Date and time | `OrderRegistry.nextNumber`: `LocalDate.now(clock)` with `DateTimeFormatter.BASIC_ISO_DATE`. |
| Strings and formatting | `Money.format` (`DecimalFormat`, `Locale.US`) and `OrderRegistry.nextNumber` (`String.format("NM-%s-%05d", ...)`). |
