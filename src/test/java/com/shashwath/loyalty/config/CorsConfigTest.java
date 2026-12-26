package com.shashwath.loyalty.config;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shashwath.loyalty.controller.CustomerController;
import com.shashwath.loyalty.service.CustomerService;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Checks which origins may call the API from a browser.
 *
 * <p>There is no browser here. We send the same Origin header that a browser would add by itself, and
 * look at the headers of the answer. {@code @WebMvcTest} also loads CorsConfig, because it includes
 * every WebMvcConfigurer.
 */
@WebMvcTest(CustomerController.class)
class CorsConfigTest {

    private static final String REACT_APP = "http://localhost:5173";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @Test
    void preflightFromTheReactAppIsAllowed() throws Exception {
        mockMvc.perform(options("/api/customers")
                        .header(HttpHeaders.ORIGIN, REACT_APP)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, REACT_APP))
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, Matchers.containsString("POST")));
    }

    @Test
    void getFromTheReactAppHasTheCorsHeader() throws Exception {
        when(customerService.list()).thenReturn(List.of());

        mockMvc.perform(get("/api/customers").header(HttpHeaders.ORIGIN, REACT_APP))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, REACT_APP));
    }

    // WHY this matters: the browser hides every answer that lacks the header, errors included.
    // React would then only see "Failed to fetch", and could not show our error messages.
    @Test
    void errorsForTheReactAppHaveTheCorsHeaderToo() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .header(HttpHeaders.ORIGIN, REACT_APP)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "email": "not-an-email"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, REACT_APP))
                .andExpect(jsonPath("$.message").value("Some fields are not valid"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
    }

    @Test
    void anUnknownOriginIsRefusedBeforeTheServiceIsCalled() throws Exception {
        mockMvc.perform(get("/api/customers").header(HttpHeaders.ORIGIN, "http://evil.example"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));

        verifyNoInteractions(customerService);
    }
}
