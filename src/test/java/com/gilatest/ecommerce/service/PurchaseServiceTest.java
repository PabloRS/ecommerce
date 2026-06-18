package com.gilatest.ecommerce.service;

import com.gilatest.ecommerce.dto.PurchaseRequest;
import com.gilatest.ecommerce.dto.PurchaseResponse;
import com.gilatest.ecommerce.exception.BusinessException;
import com.gilatest.ecommerce.model.Product;
import com.gilatest.ecommerce.model.PurchaseOrder;
import com.gilatest.ecommerce.repository.PurchaseOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PurchaseServiceTest {

    @Mock
    private ProductService productService;

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @InjectMocks
    private PurchaseService purchaseService;

    private Product product;

    @BeforeEach
    void setUp() {
        product = buildProduct(1L, "Test Product", new BigDecimal("29.99"), 10);

        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenAnswer(invocation -> {
            PurchaseOrder order = invocation.getArgument(0);
            order.setId(100L);
            return order;
        });
    }

    @Test
    void purchase_createsOrderWithApprovedPayment() {
        when(productService.getProductEntity(1L)).thenReturn(product);
        when(productService.save(any(Product.class))).thenReturn(product);

        PurchaseRequest request = buildRequest("buyer@example.com", 1L, 2);

        PurchaseResponse response = purchaseService.purchase(request);

        assertThat(response.getOrderId()).isEqualTo(100L);
        assertThat(response.getCustomerEmail()).isEqualTo("buyer@example.com");
        assertThat(response.getPaymentStatus()).isEqualTo("APPROVED");
        assertThat(response.getPaymentReference()).startsWith("PAY-");
        assertThat(response.getTotalAmount()).isEqualByComparingTo(new BigDecimal("59.98"));
        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).getQuantity()).isEqualTo(2);
        assertThat(response.getItems().get(0).getLineTotal()).isEqualByComparingTo(new BigDecimal("59.98"));

        assertThat(product.getStock()).isEqualTo(8);
        verify(productService).save(product);
    }

    @Test
    void purchase_mergesDuplicateProductIdsInRequest() {
        when(productService.getProductEntity(1L)).thenReturn(product);
        when(productService.save(any(Product.class))).thenReturn(product);

        PurchaseRequest request = new PurchaseRequest();
        request.setCustomerEmail("buyer@example.com");

        PurchaseRequest.PurchaseItemRequest item1 = new PurchaseRequest.PurchaseItemRequest();
        item1.setProductId(1L);
        item1.setQuantity(2);

        PurchaseRequest.PurchaseItemRequest item2 = new PurchaseRequest.PurchaseItemRequest();
        item2.setProductId(1L);
        item2.setQuantity(3);

        request.setItems(List.of(item1, item2));

        PurchaseResponse response = purchaseService.purchase(request);

        assertThat(response.getTotalAmount()).isEqualByComparingTo(new BigDecimal("149.95"));
        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).getQuantity()).isEqualTo(5);
        assertThat(product.getStock()).isEqualTo(5);
    }

    @Test
    void purchase_throwsWhenInsufficientStock() {
        when(productService.getProductEntity(1L)).thenReturn(product);

        PurchaseRequest request = buildRequest("buyer@example.com", 1L, 11);

        assertThatThrownBy(() -> purchaseService.purchase(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Insufficient stock for Test Product")
                .hasMessageContaining("Available: 10")
                .hasMessageContaining("requested: 11");

        verify(purchaseOrderRepository, never()).save(any());
        verify(productService, never()).save(any());
    }

    @Test
    void purchase_handlesMultipleProducts() {
        Product product2 = buildProduct(2L, "Second Product", new BigDecimal("10.00"), 20);

        when(productService.getProductEntity(1L)).thenReturn(product);
        when(productService.getProductEntity(2L)).thenReturn(product2);
        when(productService.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PurchaseRequest request = new PurchaseRequest();
        request.setCustomerEmail("buyer@example.com");

        PurchaseRequest.PurchaseItemRequest item1 = new PurchaseRequest.PurchaseItemRequest();
        item1.setProductId(1L);
        item1.setQuantity(2);

        PurchaseRequest.PurchaseItemRequest item2 = new PurchaseRequest.PurchaseItemRequest();
        item2.setProductId(2L);
        item2.setQuantity(3);

        request.setItems(List.of(item1, item2));

        PurchaseResponse response = purchaseService.purchase(request);

        assertThat(response.getTotalAmount()).isEqualByComparingTo(new BigDecimal("89.98"));
        assertThat(response.getItems()).hasSize(2);
        assertThat(product.getStock()).isEqualTo(8);
        assertThat(product2.getStock()).isEqualTo(17);
    }

    @Test
    void purchase_persistsOrderWithLineItems() {
        when(productService.getProductEntity(1L)).thenReturn(product);
        when(productService.save(any(Product.class))).thenReturn(product);

        PurchaseRequest request = buildRequest("buyer@example.com", 1L, 1);

        purchaseService.purchase(request);

        ArgumentCaptor<PurchaseOrder> orderCaptor = ArgumentCaptor.forClass(PurchaseOrder.class);
        verify(purchaseOrderRepository).save(orderCaptor.capture());

        PurchaseOrder savedOrder = orderCaptor.getValue();
        assertThat(savedOrder.getCustomerEmail()).isEqualTo("buyer@example.com");
        assertThat(savedOrder.getPaymentStatus()).isEqualTo("APPROVED");
        assertThat(savedOrder.getCreatedAt()).isNotNull();
        assertThat(savedOrder.getItems()).hasSize(1);
        assertThat(savedOrder.getItems().get(0).getProduct()).isEqualTo(product);
        assertThat(savedOrder.getItems().get(0).getUnitPrice()).isEqualByComparingTo(new BigDecimal("29.99"));
    }

    private PurchaseRequest buildRequest(String email, Long productId, int quantity) {
        PurchaseRequest request = new PurchaseRequest();
        request.setCustomerEmail(email);

        PurchaseRequest.PurchaseItemRequest item = new PurchaseRequest.PurchaseItemRequest();
        item.setProductId(productId);
        item.setQuantity(quantity);

        request.setItems(List.of(item));
        return request;
    }

    private Product buildProduct(Long id, String name, BigDecimal price, int stock) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        p.setSku("SKU-" + id);
        p.setDescription("Description");
        p.setCategory("Electronics");
        p.setPrice(price);
        p.setStock(stock);
        p.setWeightKg(new BigDecimal("0.5"));
        p.setCreatedAt(LocalDateTime.now());
        p.setUpdatedAt(LocalDateTime.now());
        return p;
    }
}
