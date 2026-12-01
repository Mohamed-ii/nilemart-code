package org.route.repository;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.route.common.StoreException;
import org.route.model.Category;
import org.route.model.Product;
import org.springframework.stereotype.Repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryProductRepository implements ProductRepository {

    // ConcurrentHashMap: the web server calls this from many threads
    private final Map<String, Product> products = new ConcurrentHashMap<>();

    @PostConstruct
    void loadCatalog() {
        InputStream in = getClass().getResourceAsStream("/products.csv");
        if (in == null) {
            throw new StoreException("The catalog could not be loaded.");
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            reader.lines()
                    .skip(1) // the header line
                    .filter(line -> !line.isBlank())
                    .map(this::parse)
                    .forEach(this::save);
        } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
            // IOException is checked: catch it where it happens, keep the cause, throw an unchecked one
            throw new StoreException("The catalog could not be loaded.", e);
        }
        System.out.println("Catalog loaded: " + products.size() + " products");
    }

    @PreDestroy
    void close() {
        System.out.println("Catalog closed.");
    }

    private Product parse(String line) {
        String[] part = line.split(",");
        return new Product(part[0].strip(), part[1].strip(), Category.valueOf(part[2].strip()),
                new BigDecimal(part[3].strip()), Integer.parseInt(part[4].strip()));
    }

    @Override
    public List<Product> findAll() {
        return List.copyOf(products.values());
    }

    @Override
    public Optional<Product> findById(String sku) {
        return Optional.ofNullable(products.get(sku));
    }

    @Override
    public Product save(Product product) {
        products.put(product.getSku(), product);
        return product;
    }
}
