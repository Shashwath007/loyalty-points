package com.shashwath.loyalty.controller;

import com.shashwath.loyalty.dto.CreateCustomerRequest;
import com.shashwath.loyalty.dto.CustomerResponse;
import com.shashwath.loyalty.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
@Tag(name = "Customers", description = "Register and look up customers")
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
    // header says where to find it. The getById method below answers at that address.
    //
    // WHY @ApiResponse: springdoc reads the code but does not run it. It cannot see that we build
    // a 201 inside the method, so it would document a 200. This only corrects the documentation.
    @Operation(summary = "Register a new customer")
    @ApiResponse(responseCode = "201", description = "Created")
    @PostMapping
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequest request) {
        CustomerResponse response = customerService.create(request);
        return ResponseEntity
                .created(URI.create("/api/customers/" + response.id()))
                .body(response);
    }

    // There is no path here, so this answers GET /api/customers.
    // Spring turns the Java list into a JSON array. With no customers it is an empty array and
    // still 200, because "there are none yet" is a normal answer and not an error.
    @Operation(summary = "List all customers")
    @GetMapping
    public List<CustomerResponse> list() {
        return customerService.list();
    }

    // {id} is a placeholder in the path, written the same way as in FastAPI.
    // @PathVariable takes that part of the path and passes it in as the id parameter.
    // Spring also converts the text to a Long. If it is not a number, such as "abc", Spring
    // answers 400 and this method is never called.
    @Operation(summary = "Get one customer")
    @GetMapping("/{id}")
    public CustomerResponse getById(@PathVariable Long id) {
        return customerService.getById(id);
    }
}
