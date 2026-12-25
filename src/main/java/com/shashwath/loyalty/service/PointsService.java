package com.shashwath.loyalty.service;

import com.shashwath.loyalty.dto.BalanceResponse;
import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.exception.CustomerNotFoundException;
import com.shashwath.loyalty.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The business rules for points.
 *
 * <p>WHY it is separate from CustomerService: that class is about who the customers are, and this one
 * is about their points. Smaller classes with one topic are easier to read and test.
 */
@Service
public class PointsService {

    private final CustomerRepository customerRepository;

    public PointsService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // The balance is stored on the customer, so we read one row and never add up the ledger.
    @Transactional(readOnly = true)
    public BalanceResponse getBalance(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
        return new BalanceResponse(customerId, customer.getPointsBalance());
    }
}
