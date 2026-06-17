package com.gilatest.ecommerce.mapper;

import com.gilatest.ecommerce.dto.ProductRequest;
import com.gilatest.ecommerce.dto.ProductResponse;
import com.gilatest.ecommerce.dto.PurchaseResponse;
import com.gilatest.ecommerce.model.OrderItem;
import com.gilatest.ecommerce.model.Product;
import com.gilatest.ecommerce.model.PurchaseOrder;

public final class ProductMapper {

    private ProductMapper() {
    }

    public static ProductResponse toResponse(Product product) {
        ProductResponse response = new ProductResponse();
        response.setId(product.getId());
        response.setName(product.getName());
        response.setSku(product.getSku());
        response.setDescription(product.getDescription());
        response.setCategory(product.getCategory());
        response.setPrice(product.getPrice());
        response.setStock(product.getStock());
        response.setWeightKg(product.getWeightKg());
        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());
        return response;
    }

    public static void updateEntity(Product product, ProductRequest request) {
        product.setName(request.getName());
        product.setSku(request.getSku());
        product.setDescription(request.getDescription());
        product.setCategory(request.getCategory());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setWeightKg(request.getWeightKg());
    }

    public static PurchaseResponse toPurchaseResponse(PurchaseOrder order) {
        PurchaseResponse response = new PurchaseResponse();
        response.setOrderId(order.getId());
        response.setCustomerEmail(order.getCustomerEmail());
        response.setTotalAmount(order.getTotalAmount());
        response.setPaymentReference(order.getPaymentReference());
        response.setPaymentStatus(order.getPaymentStatus());
        response.setCreatedAt(order.getCreatedAt());

        for (OrderItem item : order.getItems()) {
            PurchaseResponse.PurchaseItemResponse itemResponse = new PurchaseResponse.PurchaseItemResponse();
            itemResponse.setProductId(item.getProduct().getId());
            itemResponse.setProductName(item.getProduct().getName());
            itemResponse.setSku(item.getProduct().getSku());
            itemResponse.setQuantity(item.getQuantity());
            itemResponse.setUnitPrice(item.getUnitPrice());
            itemResponse.setLineTotal(item.getLineTotal());
            response.getItems().add(itemResponse);
        }

        return response;
    }
}
