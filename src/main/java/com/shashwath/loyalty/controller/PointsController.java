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

    // The size limit keeps a single request from loading the whole ledger. The page limit keeps the
    // offset (page x size) within the int range of Spring Data. A larger offset would end in a 500.
    @Operation(summary = "List the points history, newest first, one page at a time")
    @GetMapping("/transactions")
    public PageResponse<TransactionResponse> getTransactions(
            @PathVariable Long customerId,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return pointsService.getTransactions(customerId, page, size);
    }

    // Creates a ledger entry, so the status is 201. There is no Location header, because a single
    // entry has no address of its own.
    @Operation(summary = "Add points to a customer")
    @PostMapping("/earn")
    @ResponseStatus(HttpStatus.CREATED)
    public PointsChangeResponse earn(
            @PathVariable Long customerId, @Valid @RequestBody PointsRequest request) {
        return pointsService.earn(customerId, request);
    }

    // Also a 201, because redeeming creates a ledger entry too.
    @Operation(summary = "Spend points of a customer")
    @PostMapping("/redeem")
    @ResponseStatus(HttpStatus.CREATED)
    public PointsChangeResponse redeem(
            @PathVariable Long customerId, @Valid @RequestBody PointsRequest request) {
        return pointsService.redeem(customerId, request);
    }
}
