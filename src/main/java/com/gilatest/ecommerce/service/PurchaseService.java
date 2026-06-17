package com.gilatest.ecommerce.service;

import com.gilatest.ecommerce.dto.PurchaseRequest;
import com.gilatest.ecommerce.dto.PurchaseResponse;
import com.gilatest.ecommerce.exception.BusinessException;
import com.gilatest.ecommerce.mapper.ProductMapper;
import com.gilatest.ecommerce.model.OrderItem;
import com.gilatest.ecommerce.model.Product;
import com.gilatest.ecommerce.model.PurchaseOrder;
import com.gilatest.ecommerce.repository.PurchaseOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class PurchaseService {

    private static final String PAYMENT_STATUS = "APPROVED";

    private final ProductService productService;
    private final PurchaseOrderRepository purchaseOrderRepository;

    public PurchaseService(ProductService productService, PurchaseOrderRepository purchaseOrderRepository) {
        this.productService = productService;
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    public PurchaseResponse purchase(PurchaseRequest request) {
        Map<Long, Integer> quantities = mergeQuantities(request);
        Map<Long, Product> products = loadProducts(quantities);

        validateStock(quantities, products);

        PurchaseOrder order = new PurchaseOrder();
        order.setCustomerEmail(request.getCustomerEmail());
        order.setPaymentReference("PAY-" + UUID.randomUUID());
        order.setPaymentStatus(PAYMENT_STATUS);
        order.setCreatedAt(LocalDateTime.now());

        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Product product = products.get(entry.getKey());
            int quantity = entry.getValue();

            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setQuantity(quantity);
            item.setUnitPrice(product.getPrice());
            item.setLineTotal(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
            order.addItem(item);

            product.setStock(product.getStock() - quantity);
            productService.save(product);

            total = total.add(item.getLineTotal());
        }

        order.setTotalAmount(total);
        PurchaseOrder saved = purchaseOrderRepository.save(order);

        return ProductMapper.toPurchaseResponse(saved);
    }

    private Map<Long, Integer> mergeQuantities(PurchaseRequest request) {
        Map<Long, Integer> quantities = new HashMap<>();
        for (PurchaseRequest.PurchaseItemRequest item : request.getItems()) {
            quantities.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }
        return quantities;
    }

    private Map<Long, Product> loadProducts(Map<Long, Integer> quantities) {
        Map<Long, Product> products = new HashMap<>();
        for (Long productId : quantities.keySet()) {
            products.put(productId, productService.getProductEntity(productId));
        }
        return products;
    }

    private void validateStock(Map<Long, Integer> quantities, Map<Long, Product> products) {
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Product product = products.get(entry.getKey());
            int requested = entry.getValue();
            if (product.getStock() < requested) {
                throw new BusinessException(
                        "Insufficient stock for " + product.getName() + ". Available: "
                                + product.getStock() + ", requested: " + requested);
            }
        }
    }
}
