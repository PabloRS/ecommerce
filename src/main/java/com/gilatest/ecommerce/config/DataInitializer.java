package com.gilatest.ecommerce.config;

import com.gilatest.ecommerce.model.Category;
import com.gilatest.ecommerce.model.Product;
import com.gilatest.ecommerce.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Locale;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedProducts(ProductRepository productRepository) {
        return args -> {
            if (productRepository.count() > 0) {
                return;
            }

            ClassPathResource resource = new ClassPathResource("data/products.csv");
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {

                reader.readLine();

                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isBlank()) {
                        continue;
                    }

                    String[] parts = parseCsvLine(line);
                    if (parts.length < 7) {
                        continue;
                    }

                    Product product = new Product();
                    product.setName(parts[0]);
                    product.setSku(parts[1]);
                    product.setDescription(parts[2]);
                    product.setCategory(Category.valueOf(parts[3].trim().toUpperCase(Locale.ROOT)));
                    product.setPrice(new BigDecimal(parts[4].trim()));
                    product.setStock(Integer.parseInt(parts[5].trim()));
                    product.setWeightKg(parts[6].isBlank() ? null : new BigDecimal(parts[6].trim()));
                    product.setCreatedAt(LocalDateTime.now());
                    product.setUpdatedAt(LocalDateTime.now());

                    productRepository.save(product);
                }
            }
        };
    }

    private String[] parseCsvLine(String line) {
        return line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
    }
}
