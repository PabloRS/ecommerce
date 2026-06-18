package com.gilatest.ecommerce.config;

import com.gilatest.ecommerce.model.Product;
import com.gilatest.ecommerce.repository.ProductRepository;
import com.gilatest.ecommerce.util.ProductCsvParser;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner seedProducts(ProductRepository productRepository) {
        return args -> {
            if (productRepository.count() > 0) {
                log.info("Database already has products; skipping CSV seed. Delete the data/ folder to reload from products.csv");
                return;
            }

            ClassPathResource resource = new ClassPathResource("data/products.csv");
            int imported = 0;
            int skipped = 0;

            try (CSVReader reader = new CSVReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                List<String[]> rows = reader.readAll();
                if (rows.isEmpty()) {
                    return;
                }

                for (int i = 1; i < rows.size(); i++) {
                    String[] row = rows.get(i);
                    if (isBlankRow(row)) {
                        continue;
                    }

                    try {
                        Product product = parseRow(row);
                        product.setCreatedAt(LocalDateTime.now());
                        product.setUpdatedAt(LocalDateTime.now());
                        productRepository.save(product);
                        imported++;
                    } catch (Exception ex) {
                        skipped++;
                        log.warn("Skipped seed row {}: {}", i + 1, ex.getMessage());
                    }
                }
            } catch (CsvException ex) {
                throw new IllegalStateException("Failed to read seed CSV", ex);
            }

            log.info("Seed complete: {} products imported, {} rows skipped", imported, skipped);
        };
    }

    private Product parseRow(String[] row) {
        if (row.length < 7) {
            throw new IllegalArgumentException("Expected 7 columns");
        }

        Product product = new Product();
        product.setName(row[0].trim());
        product.setSku(row[1].trim());
        product.setDescription(row[2]);
        product.setCategory(ProductCsvParser.parseCategory(row[3]));
        product.setPrice(ProductCsvParser.parsePrice(row[4], "price"));
        product.setStock(ProductCsvParser.parseStock(row[5], "stock"));
        product.setWeightKg(ProductCsvParser.parseOptionalDecimal(row[6], "weight_kg"));
        return product;
    }

    private boolean isBlankRow(String[] row) {
        return row.length == 0 || Arrays.stream(row).allMatch(cell -> cell == null || cell.isBlank());
    }
}
