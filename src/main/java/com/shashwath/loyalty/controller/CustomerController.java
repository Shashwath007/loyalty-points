package com.shashwath.loyalty.controller;

import com.shashwath.loyalty.dto.CreateCustomerRequest;
import com.shashwath.loyalty.dto.CustomerResponse;
import com.shashwath.loyalty.service.CustomerService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The web endpoints for customers.
 *
 * <p>WHY it is so short: it only translates between HTTP and Java. The rules are in CustomerService.
 *
 * <p>{@code @RequestMapping} sets the start of the path for every method in this class, like
 * {@code APIRouter(prefix="/api/customers")} in FastAPI.
 */
@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // @PostMapping handles POST requests, like @router.post("") in FastAPI.
    // @RequestBody turns the JSON body into a CreateCustomerRequest.
    // @Valid runs the rules written on that record. If one fails, Spring answers 400 and this
    // method is never called. FastAPI does both of these automatically (and answers 422).
    //
    // ResponseEntity lets us choose the status and headers, not only the body.
    // WHY 201 and not 200: 201 Created says that something new now exists, and the Location
    // header says where to find it. The GET endpoint for that address comes in a later step.
    @PostMapping
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequest request) {
        CustomerResponse response = customerService.create(request);
        return ResponseEntity
                .created(URI.create("/api/customers/" + response.id()))
                .body(response);
    }
}
