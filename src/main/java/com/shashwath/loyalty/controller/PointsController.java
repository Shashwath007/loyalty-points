package com.shashwath.loyalty.controller;

import com.shashwath.loyalty.dto.BalanceResponse;
import com.shashwath.loyalty.dto.PageResponse;
import com.shashwath.loyalty.dto.PointsChangeResponse;
import com.shashwath.loyalty.dto.PointsRequest;
import com.shashwath.loyalty.dto.TransactionResponse;
import com.shashwath.loyalty.service.PointsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The web endpoints for a customer's points.
 *
 * <p>The path placeholder is in {@code @RequestMapping}, so every method here gets a customerId.
 * WHY this path: points always belong to one customer, and the address shows that.
 */
@Tag(name = "Points", description = "Earn and redeem points, and see the balance and history")
@RestController
@RequestMapping("/api/customers/{customerId}/points")
public class PointsController {

    private final PointsService pointsService;

    public PointsController(PointsService pointsService) {
        this.pointsService = pointsService;
    }

    @Operation(summary = "Get the current points balance")
    @GetMapping("/balance")
    public BalanceResponse getBalance(@PathVariable Long customerId) {
        return pointsService.getBalance(customerId);
    }

    // @RequestParam reads a value from the part of the address after the question mark, such as
    // ?page=1&size=20. It is like page: int = Query(0, ge=0) in FastAPI. The default is written
    // as text, because everything in an address is text. Spring converts it to an int.
    //
    // @Min and @Max are checked before this method runs, and a wrong value gives a 400.
    // WHY there is a maximum size: without one, a single request could ask for a million entries,
    // and that would slow down the database and the app for everybody else.
    // WHY there is a maximum page: to reach a page, the database skips page x size entries, and
    // Spring cannot skip more than 2,147,483,647. A larger number would fail with a 500, although
    // the mistake is in the request. With these two limits, we never skip more than 100 million.
    @Operation(summary = "List the points history, newest first, one page at a time")
    @GetMapping("/transactions")
    public PageResponse<TransactionResponse> getTransactions(
            @PathVariable Long customerId,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return pointsService.getTransactions(customerId, page, size);
    }

    // @ResponseStatus sets the status for a successful answer, like status_code=201 in FastAPI.
    // WHY 201: every call creates a new ledger entry.
    // WHY no ResponseEntity and Location header, as for a new customer: a single ledger entry has
    // no address of its own that we could point to.
    // springdoc also reads @ResponseStatus, so the documentation says 201 without any help.
    @Operation(summary = "Add points to a customer")
    @PostMapping("/earn")
    @ResponseStatus(HttpStatus.CREATED)
    public PointsChangeResponse earn(
            @PathVariable Long customerId, @Valid @RequestBody PointsRequest request) {
        return pointsService.earn(customerId, request);
    }

    // WHY 201 here too: redeeming takes points away, but it also creates a new ledger entry.
    @Operation(summary = "Spend points of a customer")
    @PostMapping("/redeem")
    @ResponseStatus(HttpStatus.CREATED)
    public PointsChangeResponse redeem(
            @PathVariable Long customerId, @Valid @RequestBody PointsRequest request) {
        return pointsService.redeem(customerId, request);
    }
}
