package com.gilatest.ecommerce.controller;

import com.gilatest.ecommerce.dto.CsvImportResult;
import com.gilatest.ecommerce.dto.ProductRequest;
import com.gilatest.ecommerce.dto.ProductResponse;
import com.gilatest.ecommerce.dto.PurchaseRequest;
import com.gilatest.ecommerce.dto.PurchaseResponse;
import com.gilatest.ecommerce.service.CsvImportService;
import com.gilatest.ecommerce.service.ProductService;
import com.gilatest.ecommerce.service.PurchaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private CsvImportService csvImportService;

    @Test
    void listProducts_returnsAllWhenQueryMissing() throws Exception {
        when(productService.findAll()).thenReturn(List.of(buildProductResponse(1L, "WM-042")));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("WM-042"))
                .andExpect(jsonPath("$[0].name").value("Wireless Mouse"));

        verify(productService).findAll();
    }

    @Test
    void listProducts_searchesWhenQueryProvided() throws Exception {
        when(productService.search("mouse")).thenReturn(List.of(buildProductResponse(1L, "WM-042")));

        mockMvc.perform(get("/api/products").param("q", "mouse"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("WM-042"));

        verify(productService).search("mouse");
    }

    @Test
    void listProducts_returnsAllWhenQueryIsBlank() throws Exception {
        when(productService.findAll()).thenReturn(List.of(buildProductResponse(1L, "WM-042")));

        mockMvc.perform(get("/api/products").param("q", "   "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("WM-042"));

        verify(productService).findAll();
    }

    @Test
    void searchProducts_returnsSearchResults() throws Exception {
        when(productService.search("electronics")).thenReturn(List.of(buildProductResponse(1L, "WM-042")));

        mockMvc.perform(get("/api/products/search").param("q", "electronics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Electronics"));

        verify(productService).search("electronics");
    }

    @Test
    void getProduct_returnsProductById() throws Exception {
        when(productService.findById(1L)).thenReturn(buildProductResponse(1L, "WM-042"));

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sku").value("WM-042"));

        verify(productService).findById(1L);
    }

    @Test
    void createProduct_returnsCreatedProduct() throws Exception {
        ProductResponse response = buildProductResponse(1L, "WM-042");
        when(productService.create(any(ProductRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Wireless Mouse",
                                  "sku": "WM-042",
                                  "description": "Ergonomic mouse",
                                  "category": "Electronics",
                                  "price": 29.99,
                                  "stock": 75,
                                  "weightKg": 0.12
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("WM-042"));

        verify(productService).create(any(ProductRequest.class));
    }

    @Test
    void createProduct_returnsBadRequestWhenInvalid() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "sku": "",
                                  "category": "",
                                  "price": -1,
                                  "stock": -1
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateProduct_returnsUpdatedProduct() throws Exception {
        ProductResponse response = buildProductResponse(1L, "WM-042");
        response.setName("Updated Mouse");
        when(productService.update(eq(1L), any(ProductRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Updated Mouse",
                                  "sku": "WM-042",
                                  "description": "Ergonomic mouse",
                                  "category": "Electronics",
                                  "price": 29.99,
                                  "stock": 75,
                                  "weightKg": 0.12
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Mouse"));

        verify(productService).update(eq(1L), any(ProductRequest.class));
    }

    @Test
    void deleteProduct_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());

        verify(productService).delete(1L);
    }

    @Test
    void importProducts_returnsImportResult() throws Exception {
        CsvImportResult result = new CsvImportResult();
        result.setImported(2);
        result.setUpdated(1);
        result.setSkipped(0);

        when(csvImportService.importProducts(any())).thenReturn(result);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "products.csv",
                "text/csv",
                "name,sku,description,category,price,stock,weight_kg\n".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/products/import").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(2))
                .andExpect(jsonPath("$.updated").value(1));

        verify(csvImportService).importProducts(any());
    }

    private ProductResponse buildProductResponse(Long id, String sku) {
        ProductResponse response = new ProductResponse();
        response.setId(id);
        response.setName("Wireless Mouse");
        response.setSku(sku);
        response.setDescription("Ergonomic mouse");
        response.setCategory("Electronics");
        response.setPrice(new BigDecimal("29.99"));
        response.setStock(75);
        response.setWeightKg(new BigDecimal("0.12"));
        response.setCreatedAt(LocalDateTime.now());
        response.setUpdatedAt(LocalDateTime.now());
        return response;
    }
}
