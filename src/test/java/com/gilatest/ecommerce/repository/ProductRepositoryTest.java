package com.gilatest.ecommerce.repository;

import com.gilatest.ecommerce.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;

    private Product mouse;
    private Product shirt;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();

        mouse = saveProduct("Wireless Mouse", "WM-042", "Ergonomic wireless mouse", "Electronics",
                new BigDecimal("29.99"), 75, new BigDecimal("0.12"));

        shirt = saveProduct("Cotton T-Shirt", "TS-041", "Organic cotton shirt", "Clothing",
                new BigDecimal("14.99"), 1000, new BigDecimal("0.20"));
    }

    @Test
    void saveAndFindById_returnsPersistedProduct() {
        Product found = productRepository.findById(mouse.getId()).orElseThrow();

        assertThat(found.getSku()).isEqualTo("WM-042");
        assertThat(found.getName()).isEqualTo("Wireless Mouse");
        assertThat(found.getPrice()).isEqualByComparingTo(new BigDecimal("29.99"));
    }

    @Test
    void findBySku_returnsProductWhenExists() {
        Product found = productRepository.findBySku("TS-041").orElseThrow();

        assertThat(found.getId()).isEqualTo(shirt.getId());
        assertThat(found.getName()).isEqualTo("Cotton T-Shirt");
    }

    @Test
    void findBySku_returnsEmptyWhenNotFound() {
        assertThat(productRepository.findBySku("UNKNOWN")).isEmpty();
    }

    @Test
    void existsBySku_returnsTrueWhenSkuExists() {
        assertThat(productRepository.existsBySku("WM-042")).isTrue();
    }

    @Test
    void existsBySku_returnsFalseWhenSkuDoesNotExist() {
        assertThat(productRepository.existsBySku("UNKNOWN")).isFalse();
    }

    @Test
    void search_matchesByNameCaseInsensitive() {
        List<Product> results = productRepository.search("wireless");

        assertThat(results).extracting(Product::getSku).containsExactly("WM-042");
    }

    @Test
    void search_matchesBySku() {
        List<Product> results = productRepository.search("TS-041");

        assertThat(results).extracting(Product::getSku).containsExactly("TS-041");
    }

    @Test
    void search_matchesByDescription() {
        List<Product> results = productRepository.search("organic");

        assertThat(results).extracting(Product::getSku).containsExactly("TS-041");
    }

    @Test
    void search_matchesByCategory() {
        List<Product> results = productRepository.search("clothing");

        assertThat(results).extracting(Product::getSku).containsExactly("TS-041");
    }

    @Test
    void search_returnsEmptyWhenNoMatch() {
        List<Product> results = productRepository.search("nonexistent-term");

        assertThat(results).isEmpty();
    }

    @Test
    void search_returnsMultipleMatches() {
        List<Product> results = productRepository.search("WM");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getSku()).isEqualTo("WM-042");
    }

    @Test
    void delete_removesProduct() {
        productRepository.deleteById(mouse.getId());

        assertThat(productRepository.findById(mouse.getId())).isEmpty();
        assertThat(productRepository.count()).isEqualTo(1);
    }

    @Test
    void findAll_returnsAllProducts() {
        List<Product> all = productRepository.findAll();

        assertThat(all).hasSize(2);
        assertThat(all).extracting(Product::getSku).containsExactlyInAnyOrder("WM-042", "TS-041");
    }

    private Product saveProduct(String name, String sku, String description, String category,
                                BigDecimal price, int stock, BigDecimal weightKg) {
        Product product = new Product();
        product.setName(name);
        product.setSku(sku);
        product.setDescription(description);
        product.setCategory(category);
        product.setPrice(price);
        product.setStock(stock);
        product.setWeightKg(weightKg);
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());
        return productRepository.save(product);
    }
}
