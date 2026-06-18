package com.gilatest.ecommerce.controller;

import com.gilatest.ecommerce.dto.PurchaseRequest;
import com.gilatest.ecommerce.dto.PurchaseResponse;
import com.gilatest.ecommerce.service.PurchaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PurchaseController.class)
class PurchaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchaseService purchaseService;

    @Test
    void purchase_returnsCreatedOrder() throws Exception {
        PurchaseResponse response = buildPurchaseResponse();
        when(purchaseService.purchase(any(PurchaseRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerEmail": "buyer@example.com",
                                  "items": [
                                    {
                                      "productId": 1,
                                      "quantity": 2
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(100))
                .andExpect(jsonPath("$.customerEmail").value("buyer@example.com"))
                .andExpect(jsonPath("$.paymentStatus").value("APPROVED"))
                .andExpect(jsonPath("$.totalAmount").value(59.98))
                .andExpect(jsonPath("$.items[0].quantity").value(2));

        verify(purchaseService).purchase(any(PurchaseRequest.class));
    }

    @Test
    void purchase_returnsBadRequestWhenEmailInvalid() throws Exception {
        mockMvc.perform(post("/api/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerEmail": "not-an-email",
                                  "items": [
                                    {
                                      "productId": 1,
                                      "quantity": 1
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void purchase_returnsBadRequestWhenItemsEmpty() throws Exception {
        mockMvc.perform(post("/api/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerEmail": "buyer@example.com",
                                  "items": []
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void purchase_returnsBadRequestWhenQuantityInvalid() throws Exception {
        mockMvc.perform(post("/api/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerEmail": "buyer@example.com",
                                  "items": [
                                    {
                                      "productId": 1,
                                      "quantity": 0
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    private PurchaseResponse buildPurchaseResponse() {
        PurchaseResponse response = new PurchaseResponse();
        response.setOrderId(100L);
        response.setCustomerEmail("buyer@example.com");
        response.setTotalAmount(new BigDecimal("59.98"));
        response.setPaymentReference("PAY-TEST-001");
        response.setPaymentStatus("APPROVED");
        response.setCreatedAt(LocalDateTime.now());

        PurchaseResponse.PurchaseItemResponse item = new PurchaseResponse.PurchaseItemResponse();
        item.setProductId(1L);
        item.setProductName("Wireless Mouse");
        item.setSku("WM-042");
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("29.99"));
        item.setLineTotal(new BigDecimal("59.98"));
        response.setItems(List.of(item));

        return response;
    }
}
