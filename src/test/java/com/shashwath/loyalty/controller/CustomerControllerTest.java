package com.shashwath.loyalty.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shashwath.loyalty.dto.CreateCustomerRequest;
import com.shashwath.loyalty.dto.CustomerResponse;
import com.shashwath.loyalty.entity.Tier;
import com.shashwath.loyalty.exception.CustomerNotFoundException;
import com.shashwath.loyalty.exception.DuplicateEmailException;
import com.shashwath.loyalty.service.CustomerService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Checks the HTTP side of the customer endpoints: status codes, headers, JSON and validation. */
@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    // Asha is a new customer. Ravi has earned 1000 points and spent 800 of them.
    private static final CustomerResponse ASHA = new CustomerResponse(
            1L, "Asha Rao", "asha@example.com", 0, 0, Tier.SILVER,
            Instant.parse("2026-01-15T10:30:00Z"));

    private static final CustomerResponse RAVI = new CustomerResponse(
            2L, "Ravi Kumar", "ravi@example.com", 200, 1000, Tier.GOLD,
            Instant.parse("2026-01-16T11:45:00Z"));

    @Autowired
    private MockMvc mockMvc;

    // @MockitoBean puts a fake service into Spring in place of the real one, similar to
    // app.dependency_overrides in FastAPI.
    // WHY: @WebMvcTest does not load services, and this test is only about the web layer.
    @MockitoBean
    private CustomerService customerService;

    @Test
    void validInputReturns201WithLocationAndBody() throws Exception {
        when(customerService.create(new CreateCustomerRequest("Asha Rao", "asha@example.com")))
                .thenReturn(ASHA);

        // Three double quotes start a text block, much like a triple-quoted string in Python.
        postCustomer("""
                {"name": "Asha Rao", "email": "asha@example.com"}
                """)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/customers/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value("asha@example.com"))
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.lifetimePoints").value(0))
                .andExpect(jsonPath("$.tier").value("SILVER"))
                .andExpect(jsonPath("$.createdAt").value("2026-01-15T10:30:00Z"));
    }

    @Test
    void spacesAndCapitalLettersAreCleanedUpBeforeTheServiceIsCalled() throws Exception {
        when(customerService.create(any())).thenReturn(ASHA);

        postCustomer("""
                {"name": "  Asha Rao  ", "email": "  Asha@Example.COM  "}
                """)
                .andExpect(status().isCreated());

        // Two records are equal when all their values are equal, so this checks both fields.
        // Creating the expected record also runs the clean-up, but these values are already
        // clean, so it changes nothing here.
        verify(customerService).create(new CreateCustomerRequest("Asha Rao", "asha@example.com"));
    }

    @Test
    void blankNameAndInvalidEmailReturn400WithoutCallingTheService() throws Exception {
        // Two separate requests. WHY: sent together, one broken rule would be enough to get a
        // 400, and we would not notice if the other rule had stopped working.
        postCustomer("""
                {"name": "   ", "email": "asha@example.com"}
                """)
                .andExpect(status().isBadRequest());

        postCustomer("""
                {"name": "Asha Rao", "email": "not-an-email"}
                """)
                .andExpect(status().isBadRequest());

        verify(customerService, never()).create(any());
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        when(customerService.create(any())).thenThrow(new DuplicateEmailException());

        postCustomer("""
                {"name": "Asha Again", "email": "asha@example.com"}
                """)
                .andExpect(status().isConflict());
    }

    @Test
    void existingIdReturns200AndTheCustomer() throws Exception {
        when(customerService.getById(1L)).thenReturn(ASHA);

        // {id} is filled in with the value after the comma.
        mockMvc.perform(get("/api/customers/{id}", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value("asha@example.com"))
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.lifetimePoints").value(0))
                .andExpect(jsonPath("$.tier").value("SILVER"))
                .andExpect(jsonPath("$.createdAt").value("2026-01-15T10:30:00Z"));
    }

    @Test
    void unknownIdReturns404() throws Exception {
        when(customerService.getById(999L)).thenThrow(new CustomerNotFoundException(999L));

        mockMvc.perform(get("/api/customers/{id}", 999))
                .andExpect(status().isNotFound());
    }

    @Test
    void idThatIsNotANumberReturns400WithoutCallingTheService() throws Exception {
        mockMvc.perform(get("/api/customers/{id}", "abc"))
                .andExpect(status().isBadRequest());

        verify(customerService, never()).getById(any());
    }

    @Test
    void listReturns200AndBothCustomersInOrder() throws Exception {
        when(customerService.list()).thenReturn(List.of(ASHA, RAVI));

        // $[0] is the first item of the JSON array, just like items[0] in Python.
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Asha Rao"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].name").value("Ravi Kumar"))
                .andExpect(jsonPath("$[1].balance").value(200))
                .andExpect(jsonPath("$[1].lifetimePoints").value(1000))
                .andExpect(jsonPath("$[1].tier").value("GOLD"));
    }

    private ResultActions postCustomer(String json) throws Exception {
        return mockMvc.perform(post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}
