package com.shashwath.loyalty.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shashwath.loyalty.dto.BalanceResponse;
import com.shashwath.loyalty.dto.PageResponse;
import com.shashwath.loyalty.dto.PointsChangeResponse;
import com.shashwath.loyalty.dto.PointsRequest;
import com.shashwath.loyalty.dto.TransactionResponse;
import com.shashwath.loyalty.entity.Tier;
import com.shashwath.loyalty.entity.TransactionType;
import com.shashwath.loyalty.exception.CustomerNotFoundException;
import com.shashwath.loyalty.exception.InsufficientPointsException;
import com.shashwath.loyalty.service.PointsService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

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

    @Test
    void earnReturns201WithTheEntryAndTheNewBalance() throws Exception {
        TransactionResponse entry = new TransactionResponse(
                7L, TransactionType.EARN, 120, "Order 1001", Instant.parse("2026-01-15T10:30:00Z"));
        when(pointsService.earn(1L, new PointsRequest(120L, "Order 1001")))
                .thenReturn(new PointsChangeResponse(entry, 270, Tier.SILVER));

        postEarn("""
                {"points": 120, "description": "Order 1001"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transaction.id").value(7))
                .andExpect(jsonPath("$.transaction.type").value("EARN"))
                .andExpect(jsonPath("$.transaction.points").value(120))
                .andExpect(jsonPath("$.transaction.description").value("Order 1001"))
                .andExpect(jsonPath("$.transaction.createdAt").value("2026-01-15T10:30:00Z"))
                .andExpect(jsonPath("$.balance").value(270))
                .andExpect(jsonPath("$.tier").value("SILVER"));
    }

    @Test
    void earnWithInvalidFieldsReturns400WithoutCallingTheService() throws Exception {
        postEarn("""
                {"points": 0, "description": "   "}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(2))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("description"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must not be blank"))
                .andExpect(jsonPath("$.fieldErrors[1].field").value("points"))
                .andExpect(jsonPath("$.fieldErrors[1].message").value("must be greater than 0"));

        verify(pointsService, never()).earn(any(), any());
    }

    // Without our setting in application.properties, 10.5 would silently become 10.
    @Test
    void earnWithDecimalPointsReturns400WithoutCallingTheService() throws Exception {
        postEarn("""
                {"points": 10.5, "description": "Half"}
                """)
                .andExpect(status().isBadRequest());

        verify(pointsService, never()).earn(any(), any());
    }

    @Test
    void redeemReturns201WithTheEntryAndTheNewBalance() throws Exception {
        TransactionResponse entry = new TransactionResponse(
                8L, TransactionType.REDEEM, 30, "Coffee voucher",
                Instant.parse("2026-01-15T10:30:00Z"));
        when(pointsService.redeem(1L, new PointsRequest(30L, "Coffee voucher")))
                .thenReturn(new PointsChangeResponse(entry, 70, Tier.GOLD));

        postRedeem("""
                {"points": 30, "description": "Coffee voucher"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transaction.id").value(8))
                .andExpect(jsonPath("$.transaction.type").value("REDEEM"))
                .andExpect(jsonPath("$.transaction.points").value(30))
                .andExpect(jsonPath("$.transaction.description").value("Coffee voucher"))
                .andExpect(jsonPath("$.transaction.createdAt").value("2026-01-15T10:30:00Z"))
                .andExpect(jsonPath("$.balance").value(70))
                .andExpect(jsonPath("$.tier").value("GOLD"));
    }

    @Test
    void redeemWithoutEnoughPointsReturns409() throws Exception {
        when(pointsService.redeem(1L, new PointsRequest(71L, "Too much")))
                .thenThrow(new InsufficientPointsException(71, 70));

        postRedeem("""
                {"points": 71, "description": "Too much"}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Not enough points: 71 requested, 70 available"));
    }

    @Test
    void redeemWithInvalidFieldsReturns400WithoutCallingTheService() throws Exception {
        postRedeem("""
                {"points": -5, "description": "   "}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(2))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("description"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must not be blank"))
                .andExpect(jsonPath("$.fieldErrors[1].field").value("points"))
                .andExpect(jsonPath("$.fieldErrors[1].message").value("must be greater than 0"));

        verify(pointsService, never()).redeem(any(), any());
    }

    @Test
    void redeemReturns409WhenTheCustomerStaysLocked() throws Exception {
        when(pointsService.redeem(1L, new PointsRequest(10L, "Coffee")))
                .thenThrow(new PessimisticLockingFailureException("secret SQL detail"));

        postRedeem("""
                {"points": 10, "description": "Coffee"}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("This customer is being updated by "
                        + "another request. Please try again."));
    }

    @Test
    void transactionsReturns200AndTheRequestedPage() throws Exception {
        TransactionResponse entry = new TransactionResponse(
                7L, TransactionType.EARN, 120, "Order 1001", Instant.parse("2026-01-15T10:30:00Z"));
        when(pointsService.getTransactions(1L, 2, 3))
                .thenReturn(new PageResponse<>(List.of(entry), 2, 3, 7, 3));

        mockMvc.perform(get("/api/customers/{customerId}/points/transactions", 1)
                        .param("page", "2")
                        .param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(7))
                .andExpect(jsonPath("$.content[0].type").value("EARN"))
                .andExpect(jsonPath("$.content[0].points").value(120))
                .andExpect(jsonPath("$.content[0].description").value("Order 1001"))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-01-15T10:30:00Z"))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(3))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void transactionsWithoutParametersUsesPage0AndSize10() throws Exception {
        when(pointsService.getTransactions(1L, 0, 10))
                .thenReturn(new PageResponse<>(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/customers/{customerId}/points/transactions", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10));

        verify(pointsService).getTransactions(1L, 0, 10);
    }

    @Test
    void transactionsWithAnInvalidPageAndSizeReturns400WithoutCallingTheService() throws Exception {
        mockMvc.perform(get("/api/customers/{customerId}/points/transactions", 1)
                        .param("page", "-1")
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Some fields are not valid"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(2))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("page"))
                .andExpect(jsonPath("$.fieldErrors[0].message")
                        .value("must be greater than or equal to 0"))
                .andExpect(jsonPath("$.fieldErrors[1].field").value("size"))
                .andExpect(jsonPath("$.fieldErrors[1].message")
                        .value("must be less than or equal to 100"));

        // anyInt() and not any(): any() gives null, and null cannot become an int.
        verify(pointsService, never()).getTransactions(any(), anyInt(), anyInt());
    }

    // One more than the largest page we allow.
    @Test
    void transactionsWithAHugePageReturns400WithoutCallingTheService() throws Exception {
        mockMvc.perform(get("/api/customers/{customerId}/points/transactions", 1)
                        .param("page", "1000001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(1))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("page"))
                .andExpect(jsonPath("$.fieldErrors[0].message")
                        .value("must be less than or equal to 1000000"));

        verify(pointsService, never()).getTransactions(any(), anyInt(), anyInt());
    }

    @Test
    void transactionsOfAnUnknownCustomerReturns404() throws Exception {
        when(pointsService.getTransactions(999L, 0, 10))
                .thenThrow(new CustomerNotFoundException(999L));

        mockMvc.perform(get("/api/customers/{customerId}/points/transactions", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("No customer with id 999"));
    }

    private ResultActions postEarn(String json) throws Exception {
        return postPoints("earn", json);
    }

    private ResultActions postRedeem(String json) throws Exception {
        return postPoints("redeem", json);
    }

    private ResultActions postPoints(String action, String json) throws Exception {
        return mockMvc.perform(post("/api/customers/{customerId}/points/{action}", 1, action)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}
