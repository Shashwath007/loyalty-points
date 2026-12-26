package com.shashwath.loyalty.service;

import com.shashwath.loyalty.dto.BalanceResponse;
import com.shashwath.loyalty.dto.PageResponse;
import com.shashwath.loyalty.dto.PointsChangeResponse;
import com.shashwath.loyalty.dto.PointsRequest;
import com.shashwath.loyalty.dto.TransactionResponse;
import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.entity.PointTransaction;
import com.shashwath.loyalty.entity.TransactionType;
import com.shashwath.loyalty.exception.CustomerNotFoundException;
import com.shashwath.loyalty.mapper.PointTransactionMapper;
import com.shashwath.loyalty.repository.CustomerRepository;
import com.shashwath.loyalty.repository.PointTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every change of points writes the balance and a ledger entry in one transaction, so that the two
 * always agree.
 */
@Service
public class PointsService {

    private final CustomerRepository customerRepository;
    private final PointTransactionRepository pointTransactionRepository;
    private final PointTransactionMapper pointTransactionMapper;

    public PointsService(
            CustomerRepository customerRepository,
            PointTransactionRepository pointTransactionRepository,
            PointTransactionMapper pointTransactionMapper) {
        this.customerRepository = customerRepository;
        this.pointTransactionRepository = pointTransactionRepository;
        this.pointTransactionMapper = pointTransactionMapper;
    }

    @Transactional(readOnly = true)
    public BalanceResponse getBalance(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
        return new BalanceResponse(customerId, customer.getPointsBalance());
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> getTransactions(Long customerId, int page, int size) {
        // Without this, an unknown customer would look like one without any entries.
        if (!customerRepository.existsById(customerId)) {
            throw new CustomerNotFoundException(customerId);
        }

        // Sorted by id and not by createdAt: two entries can have the same time, and an entry could
        // then appear on two pages or on none.
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<PointTransaction> entries =
                pointTransactionRepository.findByCustomerId(customerId, pageable);

        return PageResponse.from(entries.map(pointTransactionMapper::toResponse));
    }

    @Transactional
    public PointsChangeResponse earn(Long customerId, PointsRequest request) {
        Customer customer = lockCustomer(customerId);

        // No save needed, because Hibernate writes the changed customer when the transaction
        // commits.
        customer.addPoints(request.points());

        return saveLedgerEntry(customer, TransactionType.EARN, request);
    }

    // Three things keep the balance from going below zero: the row lock, the check in
    // Customer.redeemPoints, and the check constraint in the database.
    @Transactional
    public PointsChangeResponse redeem(Long customerId, PointsRequest request) {
        // Lock before looking at the balance. Otherwise two requests could both see enough points
        // and spend the same ones.
        Customer customer = lockCustomer(customerId);

        customer.redeemPoints(request.points());

        return saveLedgerEntry(customer, TransactionType.REDEEM, request);
    }

    // The lock is held until the transaction of the caller ends.
    private Customer lockCustomer(Long customerId) {
        return customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
    }

    // Call this after the balance has changed, because the response contains the new balance and
    // tier.
    private PointsChangeResponse saveLedgerEntry(
            Customer customer, TransactionType type, PointsRequest request) {
        PointTransaction transaction = pointTransactionRepository.save(new PointTransaction(
                customer, type, request.points(), request.description()));

        return new PointsChangeResponse(
                pointTransactionMapper.toResponse(transaction),
                customer.getPointsBalance(),
                customer.getTier());
    }
}
