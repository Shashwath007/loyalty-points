package com.shashwath.loyalty.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shashwath.loyalty.controller.CustomerController;
import com.shashwath.loyalty.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Checks that every kind of error gets the right status and the same JSON shape.
 *
 * <p>{@code @WebMvcTest} also loads classes marked with {@code @RestControllerAdvice}, so the real
 * GlobalExceptionHandler is used here. Only the service is fake.
 */
@WebMvcTest(CustomerController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @Test
    void invalidFieldsReturn400WithOneEntryPerProblem() throws Exception {
        postCustomer("""
                {"name": "", "email": "not-an-email"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Some fields are not valid"))
                .andExpect(jsonPath("$.path").value("/api/customers"))
                // Sorted by field, so email always comes before name.
                .andExpect(jsonPath("$.fieldErrors.length()").value(2))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("email"))
                .andExpect(jsonPath("$.fieldErrors[0].message")
                        .value("must be a well-formed email address"))
                .andExpect(jsonPath("$.fieldErrors[1].field").value("name"))
                .andExpect(jsonPath("$.fieldErrors[1].message").value("must not be blank"));
    }

    @Test
    void brokenJsonReturns400() throws Exception {
        postCustomer("{\"name\":")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The request body is missing, "
                        + "is not valid JSON, or has a value of the wrong type"));
    }

    @Test
    void idThatIsNotANumberReturns400() throws Exception {
        mockMvc.perform(get("/api/customers/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The value for 'id' is not valid"));
    }

    @Test
    void unknownCustomerReturns404WithNoFieldErrors() throws Exception {
        when(customerService.getById(999L)).thenThrow(new CustomerNotFoundException(999L));

        mockMvc.perform(get("/api/customers/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No customer with id 999"))
                // An empty list, and not null or a missing key.
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors", empty()));
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        when(customerService.create(any())).thenThrow(new DuplicateEmailException());

        postCustomer("""
                {"name": "Asha Again", "email": "asha@example.com"}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("A customer with this email already exists"));
    }

    // WHY this test matters: without the parent class of our handler, this would be a 500.
    @Test
    void wrongMethodReturns405() throws Exception {
        mockMvc.perform(delete("/api/customers/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Method 'DELETE' is not supported."));
    }

    @Test
    void unknownAddressReturns404() throws Exception {
        mockMvc.perform(get("/api/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("There is no endpoint at this address"));
    }

    @Test
    void unexpectedErrorReturns500WithoutPrivateDetails() throws Exception {
        String privateMessage = "secret detail about table customers";
        when(customerService.list()).thenThrow(new IllegalStateException(privateMessage));

        MockHttpServletResponse response = mockMvc.perform(get("/api/customers"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong on our side"))
                .andReturn().getResponse();

        // Look at the whole response, headers included, and not only at the message field.
        assertThat(response.getContentAsString()).doesNotContain(privateMessage);
        assertThat(response.getHeaderNames()).allSatisfy(name ->
                assertThat(response.getHeaders(name).toString()).doesNotContain(privateMessage));
    }

    private ResultActions postCustomer(String json) throws Exception {
        return mockMvc.perform(post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}
