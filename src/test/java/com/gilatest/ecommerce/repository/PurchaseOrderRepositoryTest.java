package com.gilatest.ecommerce.repository;

import com.gilatest.ecommerce.model.OrderItem;
import com.gilatest.ecommerce.model.Product;
import com.gilatest.ecommerce.model.PurchaseOrder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class PurchaseOrderRepositoryTest {

    @Autowired
    private PurchaseOrderRepository purchaseOrderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Product product;

    @BeforeEach
    void setUp() {
        purchaseOrderRepository.deleteAll();
        productRepository.deleteAll();

        product = new Product();
        product.setName("Wireless Mouse");
        product.setSku("WM-042");
        product.setDescription("Ergonomic mouse");
        product.setCategory("Electronics");
        product.setPrice(new BigDecimal("29.99"));
        product.setStock(75);
        product.setWeightKg(new BigDecimal("0.12"));
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());
        product = productRepository.save(product);
    }

    @Test
    void saveAndFindById_returnsPersistedOrder() {
        PurchaseOrder order = buildOrder("buyer@example.com", new BigDecimal("59.98"));
        PurchaseOrder saved = purchaseOrderRepository.save(order);

        PurchaseOrder found = purchaseOrderRepository.findById(saved.getId()).orElseThrow();

        assertThat(found.getCustomerEmail()).isEqualTo("buyer@example.com");
        assertThat(found.getPaymentStatus()).isEqualTo("APPROVED");
        assertThat(found.getPaymentReference()).isEqualTo("PAY-TEST-001");
        assertThat(found.getTotalAmount()).isEqualByComparingTo(new BigDecimal("59.98"));
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    void save_persistsOrderItemsWithCascade() {
        PurchaseOrder order = buildOrder("buyer@example.com", new BigDecimal("29.99"));

        OrderItem item = new OrderItem();
        item.setProduct(product);
        item.setQuantity(1);
        item.setUnitPrice(product.getPrice());
        item.setLineTotal(product.getPrice());
        order.addItem(item);

        PurchaseOrder saved = purchaseOrderRepository.save(order);
        entityManager.flush();
        entityManager.clear();

        PurchaseOrder found = purchaseOrderRepository.findById(saved.getId()).orElseThrow();

        assertThat(found.getItems()).hasSize(1);
        assertThat(found.getItems().get(0).getProduct().getSku()).isEqualTo("WM-042");
        assertThat(found.getItems().get(0).getLineTotal()).isEqualByComparingTo(new BigDecimal("29.99"));
    }

    @Test
    void findAll_returnsAllOrders() {
        purchaseOrderRepository.save(buildOrder("first@example.com", new BigDecimal("10.00")));
        purchaseOrderRepository.save(buildOrder("second@example.com", new BigDecimal("20.00")));

        List<PurchaseOrder> orders = purchaseOrderRepository.findAll();

        assertThat(orders).hasSize(2);
        assertThat(orders).extracting(PurchaseOrder::getCustomerEmail)
                .containsExactlyInAnyOrder("first@example.com", "second@example.com");
    }

    @Test
    void delete_removesOrder() {
        PurchaseOrder saved = purchaseOrderRepository.save(buildOrder("buyer@example.com", new BigDecimal("15.00")));

        purchaseOrderRepository.deleteById(saved.getId());

        assertThat(purchaseOrderRepository.findById(saved.getId())).isEmpty();
        assertThat(purchaseOrderRepository.count()).isZero();
    }

    @Test
    void count_returnsNumberOfOrders() {
        assertThat(purchaseOrderRepository.count()).isZero();

        purchaseOrderRepository.save(buildOrder("buyer@example.com", new BigDecimal("10.00")));

        assertThat(purchaseOrderRepository.count()).isEqualTo(1);
    }

    private PurchaseOrder buildOrder(String email, BigDecimal total) {
        PurchaseOrder order = new PurchaseOrder();
        order.setCustomerEmail(email);
        order.setTotalAmount(total);
        order.setPaymentReference("PAY-TEST-001");
        order.setPaymentStatus("APPROVED");
        order.setCreatedAt(LocalDateTime.now());
        return order;
    }
}
