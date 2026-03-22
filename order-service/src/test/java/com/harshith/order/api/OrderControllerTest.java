package com.harshith.order.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.harshith.order.model.Order;
import com.harshith.order.repository.OrderRepository;
import com.harshith.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean OrderService orderService;
    @MockBean OrderRepository orderRepo;

    @Test
    void createOrder_returns201() throws Exception {
        Order order = new Order();
        order.setCustomerId("cust-1");
        order.setTotalAmount(new BigDecimal("20.00"));
        when(orderService.createOrder(any())).thenReturn(order);

        var req = new CreateOrderRequest("cust-1",
                List.of(new CreateOrderRequest.OrderItemRequest("prod-1", 2, new BigDecimal("10.00"))));

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());
    }

    @Test
    void getOrder_returns404WhenNotFound() throws Exception {
        when(orderRepo.findById(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/orders/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
