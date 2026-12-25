package com.shashwath.loyalty.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shashwath.loyalty.dto.BalanceResponse;
import com.shashwath.loyalty.exception.CustomerNotFoundException;
import com.shashwath.loyalty.service.PointsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Checks the HTTP side of the points endpoints. */
@WebMvcTest(PointsController.class)
class PointsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PointsService pointsService;

    @Test
    void balanceReturns200AndTheBalance() throws Exception {
        when(pointsService.getBalance(1L)).thenReturn(new BalanceResponse(1L, 120));

        mockMvc.perform(get("/api/customers/{customerId}/points/balance", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.balance").value(120));
    }

    @Test
    void balanceOfAnUnknownCustomerReturns404() throws Exception {
        when(pointsService.getBalance(999L)).thenThrow(new CustomerNotFoundException(999L));

        mockMvc.perform(get("/api/customers/{customerId}/points/balance", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("No customer with id 999"));
    }
}
