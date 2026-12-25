package com.shashwath.loyalty.controller;

// "import static" lets us call get(...) directly instead of MockMvcRequestBuilders.get(...),
// like "from module import function" in Python.
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Checks what the health endpoint sends back.
 *
 * <p>{@code @WebMvcTest} loads only the web part of the app and only the controller named here.
 * WHY not the whole app: a smaller test starts faster, and a failure points to one place.
 */
@WebMvcTest(HealthController.class)
class HealthControllerTest {

    // MockMvc sends pretend HTTP requests without a real server or port,
    // like TestClient in FastAPI.
    //
    // @Autowired asks Spring to hand us an object it has already created.
    // This is called dependency injection, and it is similar to Depends() in FastAPI.
    @Autowired
    private MockMvc mockMvc;

    // "throws Exception" is needed because perform(...) declares that it may fail with an
    // exception. Java makes us either handle that or pass it on. Here JUnit reports it.
    @Test
    void healthReturnsUpAndApplicationName() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                // "Compatible" still passes if a detail such as a charset is added later.
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                // In jsonPath, $ means the whole JSON document, so $.status is its "status" key.
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.application").value("loyalty-points"));
    }
}
