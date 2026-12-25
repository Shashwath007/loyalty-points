package com.shashwath.loyalty.controller;

import com.shashwath.loyalty.dto.BalanceResponse;
import com.shashwath.loyalty.dto.PointsChangeResponse;
import com.shashwath.loyalty.dto.PointsRequest;
import com.shashwath.loyalty.service.PointsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The web endpoints for a customer's points.
 *
 * <p>The path placeholder is in {@code @RequestMapping}, so every method here gets a customerId.
 * WHY this path: points always belong to one customer, and the address shows that.
 */
@RestController
@RequestMapping("/api/customers/{customerId}/points")
public class PointsController {

    private final PointsService pointsService;

    public PointsController(PointsService pointsService) {
        this.pointsService = pointsService;
    }

    @GetMapping("/balance")
    public BalanceResponse getBalance(@PathVariable Long customerId) {
        return pointsService.getBalance(customerId);
    }

    // @ResponseStatus sets the status for a successful answer, like status_code=201 in FastAPI.
    // WHY 201: every call creates a new ledger entry.
    // WHY no ResponseEntity and Location header, as for a new customer: a single ledger entry has
    // no address of its own that we could point to.
    @PostMapping("/earn")
    @ResponseStatus(HttpStatus.CREATED)
    public PointsChangeResponse earn(
            @PathVariable Long customerId, @Valid @RequestBody PointsRequest request) {
        return pointsService.earn(customerId, request);
    }

    // WHY 201 here too: redeeming takes points away, but it also creates a new ledger entry.
    @PostMapping("/redeem")
    @ResponseStatus(HttpStatus.CREATED)
    public PointsChangeResponse redeem(
            @PathVariable Long customerId, @Valid @RequestBody PointsRequest request) {
        return pointsService.redeem(customerId, request);
    }
}
