package com.gilatest.ecommerce.service;

import com.gilatest.ecommerce.dto.ProductRequest;
import com.gilatest.ecommerce.dto.ProductResponse;
import com.gilatest.ecommerce.exception.BusinessException;
import com.gilatest.ecommerce.exception.ResourceNotFoundException;
import com.gilatest.ecommerce.model.Product;
import com.gilatest.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product product;
    private ProductRequest request;

    @BeforeEach
    void setUp() {
        product = buildProduct(1L, "SKU-001", 100);
        request = buildRequest("Test Product", "SKU-001");
    }

    @Test
    void findAll_returnsMappedProducts() {
        when(productRepository.findAll()).thenReturn(List.of(product));

        List<ProductResponse> result = productService.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSku()).isEqualTo("SKU-001");
        assertThat(result.get(0).getName()).isEqualTo("Test Product");
    }

    @Test
    void findById_returnsProductWhenExists() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ProductResponse result = productService.findById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getSku()).isEqualTo("SKU-001");
    }

    @Test
    void findById_throwsWhenNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found with id: 99");
    }

    @Test
    void search_withBlankQuery_returnsAllProducts() {
        when(productRepository.findAll()).thenReturn(List.of(product));

        List<ProductResponse> result = productService.search("   ");

        assertThat(result).hasSize(1);
        verify(productRepository, never()).search(any());
    }

    @Test
    void search_withNullQuery_returnsAllProducts() {
        when(productRepository.findAll()).thenReturn(List.of(product));

        List<ProductResponse> result = productService.search(null);

        assertThat(result).hasSize(1);
        verify(productRepository, never()).search(any());
    }

    @Test
    void search_withQuery_callsRepositorySearch() {
        when(productRepository.search("headphones")).thenReturn(List.of(product));

        List<ProductResponse> result = productService.search("headphones");

        assertThat(result).hasSize(1);
        verify(productRepository).search("headphones");
    }

    @Test
    void create_savesAndReturnsProduct() {
        when(productRepository.existsBySku("SKU-001")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        ProductResponse result = productService.create(request);

        assertThat(result.getSku()).isEqualTo("SKU-001");
        assertThat(result.getName()).isEqualTo("Test Product");

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertThat(captor.getValue().getCreatedAt()).isNotNull();
        assertThat(captor.getValue().getUpdatedAt()).isNotNull();
    }

    @Test
    void create_throwsWhenSkuExists() {
        when(productRepository.existsBySku("SKU-001")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("SKU already exists: SKU-001");

        verify(productRepository, never()).save(any());
    }

    @Test
    void update_savesAndReturnsProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        request.setName("Updated Name");
        ProductResponse result = productService.update(1L, request);

        assertThat(result.getName()).isEqualTo("Updated Name");
        verify(productRepository).save(product);
        assertThat(product.getUpdatedAt()).isNotNull();
    }

    @Test
    void update_throwsWhenSkuConflictWithAnotherProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsBySku("SKU-NEW")).thenReturn(true);

        request.setSku("SKU-NEW");

        assertThatThrownBy(() -> productService.update(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("SKU already exists: SKU-NEW");
    }

    @Test
    void update_allowsSameSku() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        ProductResponse result = productService.update(1L, request);

        assertThat(result.getSku()).isEqualTo("SKU-001");
        verify(productRepository, never()).existsBySku(any());
    }

    @Test
    void delete_removesProductWhenExists() {
        when(productRepository.existsById(1L)).thenReturn(true);

        productService.delete(1L);

        verify(productRepository).deleteById(1L);
    }

    @Test
    void delete_throwsWhenNotFound() {
        when(productRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> productService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found with id: 99");

        verify(productRepository, never()).deleteById(any());
    }

    @Test
    void getProductEntity_returnsProductWhenExists() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        Product result = productService.getProductEntity(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void save_setsTimestampsAndPersists() {
        Product newProduct = buildProduct(null, "SKU-NEW", 50);
        when(productRepository.save(newProduct)).thenAnswer(invocation -> {
            Product saved = invocation.getArgument(0);
            saved.setId(2L);
            return saved;
        });

        Product result = productService.save(newProduct);

        assertThat(result.getId()).isEqualTo(2L);
        assertThat(newProduct.getCreatedAt()).isNotNull();
        assertThat(newProduct.getUpdatedAt()).isNotNull();
    }

    @Test
    void save_preservesExistingCreatedAt() {
        LocalDateTime createdAt = LocalDateTime.of(2024, 1, 1, 0, 0);
        product.setCreatedAt(createdAt);

        when(productRepository.save(product)).thenReturn(product);

        productService.save(product);

        assertThat(product.getCreatedAt()).isEqualTo(createdAt);
        assertThat(product.getUpdatedAt()).isNotNull();
    }

    private Product buildProduct(Long id, String sku, int stock) {
        Product p = new Product();
        p.setId(id);
        p.setName("Test Product");
        p.setSku(sku);
        p.setDescription("Description");
        p.setCategory("Electronics");
        p.setPrice(new BigDecimal("29.99"));
        p.setStock(stock);
        p.setWeightKg(new BigDecimal("0.5"));
        p.setCreatedAt(LocalDateTime.now());
        p.setUpdatedAt(LocalDateTime.now());
        return p;
    }

    private ProductRequest buildRequest(String name, String sku) {
        ProductRequest req = new ProductRequest();
        req.setName(name);
        req.setSku(sku);
        req.setDescription("Description");
        req.setCategory("Electronics");
        req.setPrice(new BigDecimal("29.99"));
        req.setStock(100);
        req.setWeightKg(new BigDecimal("0.5"));
        return req;
    }
}
