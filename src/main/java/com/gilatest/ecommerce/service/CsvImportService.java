package com.gilatest.ecommerce.service;

import com.gilatest.ecommerce.dto.CsvImportResult;
import com.gilatest.ecommerce.exception.BusinessException;
import com.gilatest.ecommerce.model.Category;
import com.gilatest.ecommerce.model.Product;
import com.gilatest.ecommerce.repository.ProductRepository;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class CsvImportService {

    private static final List<String> EXPECTED_HEADERS = List.of(
            "name", "sku", "description", "category", "price", "stock", "weight_kg"
    );

    private final ProductRepository productRepository;

    public CsvImportService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public CsvImportResult importProducts(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("CSV file is required");
        }

        CsvImportResult result = new CsvImportResult();

        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            List<String[]> rows = reader.readAll();
            if (rows.isEmpty()) {
                throw new BusinessException("CSV file is empty");
            }

            Map<String, Integer> headerIndex = parseHeader(rows.get(0));

            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (isBlankRow(row)) {
                    continue;
                }

                try {
                    Product parsed = parseRow(row, headerIndex);
                    Optional<Product> existing = productRepository.findBySku(parsed.getSku());

                    if (existing.isPresent()) {
                        Product product = existing.get();
                        applyValues(product, parsed);
                        product.setUpdatedAt(LocalDateTime.now());
                        productRepository.save(product);
                        result.setUpdated(result.getUpdated() + 1);
                    } else {
                        parsed.setCreatedAt(LocalDateTime.now());
                        parsed.setUpdatedAt(LocalDateTime.now());
                        productRepository.save(parsed);
                        result.setImported(result.getImported() + 1);
                    }
                } catch (Exception ex) {
                    result.setSkipped(result.getSkipped() + 1);
                    result.addError("Row " + (i + 1) + ": " + ex.getMessage());
                }
            }
        } catch (IOException | CsvException ex) {
            throw new BusinessException("Failed to read CSV file: " + ex.getMessage());
        }

        return result;
    }

    private Map<String, Integer> parseHeader(String[] headerRow) {
        Map<String, Integer> headerIndex = new HashMap<>();
        for (int i = 0; i < headerRow.length; i++) {
            String header = headerRow[i].trim().toLowerCase(Locale.ROOT);
            headerIndex.put(header, i);
        }

        for (String expected : EXPECTED_HEADERS) {
            if (!headerIndex.containsKey(expected)) {
                throw new BusinessException("Missing required CSV column: " + expected);
            }
        }

        return headerIndex;
    }

    private Product parseRow(String[] row, Map<String, Integer> headerIndex) {
        Product product = new Product();
        product.setName(requiredValue(row, headerIndex, "name"));
        product.setSku(requiredValue(row, headerIndex, "sku"));
        product.setDescription(optionalValue(row, headerIndex, "description"));
        product.setCategory(parseCategory(requiredValue(row, headerIndex, "category")));
        product.setPrice(parseDecimal(requiredValue(row, headerIndex, "price"), "price"));
        product.setStock(parseInteger(requiredValue(row, headerIndex, "stock"), "stock"));
        product.setWeightKg(parseOptionalDecimal(optionalValue(row, headerIndex, "weight_kg"), "weight_kg"));
        return product;
    }

    private void applyValues(Product target, Product source) {
        target.setName(source.getName());
        target.setDescription(source.getDescription());
        target.setCategory(source.getCategory());
        target.setPrice(source.getPrice());
        target.setStock(source.getStock());
        target.setWeightKg(source.getWeightKg());
    }

    private String requiredValue(String[] row, Map<String, Integer> headerIndex, String column) {
        String value = optionalValue(row, headerIndex, column);
        if (value == null || value.isBlank()) {
            throw new BusinessException(column + " is required");
        }
        return value.trim();
    }

    private String optionalValue(String[] row, Map<String, Integer> headerIndex, String column) {
        Integer index = headerIndex.get(column);
        if (index == null || index >= row.length) {
            return null;
        }
        return row[index];
    }

    private Category parseCategory(String value) {
        try {
            return Category.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Invalid category: " + value + ". Allowed: "
                    + Arrays.toString(Category.values()));
        }
    }

    private BigDecimal parseDecimal(String value, String field) {
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException ex) {
            throw new BusinessException("Invalid decimal for " + field + ": " + value);
        }
    }

    private BigDecimal parseOptionalDecimal(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return parseDecimal(value, field);
    }

    private Integer parseInteger(String value, String field) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new BusinessException("Invalid integer for " + field + ": " + value);
        }
    }

    private boolean isBlankRow(String[] row) {
        return row.length == 0 || Arrays.stream(row).allMatch(cell -> cell == null || cell.isBlank());
    }
}
