package com.gilatest.ecommerce.controller;

import com.gilatest.ecommerce.dto.CsvImportResult;
import com.gilatest.ecommerce.dto.ProductRequest;
import com.gilatest.ecommerce.dto.ProductResponse;
import com.gilatest.ecommerce.service.CsvImportService;
import com.gilatest.ecommerce.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final CsvImportService csvImportService;

    public ProductController(ProductService productService, CsvImportService csvImportService) {
        this.productService = productService;
        this.csvImportService = csvImportService;
    }

    @GetMapping
    public List<ProductResponse> listProducts(@RequestParam(required = false) String q) {
        if (q != null && !q.isBlank()) {
            return productService.search(q);
        }
        return productService.findAll();
    }

    @GetMapping("/search")
    public List<ProductResponse> searchProducts(@RequestParam String q) {
        return productService.search(q);
    }

    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable Long id) {
        return productService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/{id}")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable Long id) {
        productService.delete(id);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvImportResult importProducts(@RequestParam("file") MultipartFile file) {
        return csvImportService.importProducts(file);
    }
}
