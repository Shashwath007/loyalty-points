package com.shashwath.loyalty.controller;

import com.shashwath.loyalty.dto.BalanceResponse;
import com.shashwath.loyalty.service.PointsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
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
}
