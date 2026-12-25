package com.shashwath.loyalty.service;

import com.shashwath.loyalty.dto.BalanceResponse;
import com.shashwath.loyalty.dto.PointsChangeResponse;
import com.shashwath.loyalty.dto.PointsRequest;
import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.entity.PointTransaction;
import com.shashwath.loyalty.entity.TransactionType;
import com.shashwath.loyalty.exception.CustomerNotFoundException;
import com.shashwath.loyalty.mapper.PointTransactionMapper;
import com.shashwath.loyalty.repository.CustomerRepository;
import com.shashwath.loyalty.repository.PointTransactionRepository;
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

    // The balance is stored on the customer, so we read one row and never add up the ledger.
    @Transactional(readOnly = true)
    public BalanceResponse getBalance(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
        return new BalanceResponse(customerId, customer.getPointsBalance());
    }

    // WHY one transaction: the new balance and the ledger entry must always agree. They are saved
    // together, or, if anything goes wrong, not at all.
    @Transactional
    public PointsChangeResponse earn(Long customerId, PointsRequest request) {
        Customer customer = lockCustomer(customerId);

        // We never call save on the customer. Hibernate remembers how the object looked when it
        // was loaded, and compares it when the transaction ends. If something is different, it
        // writes the UPDATE itself. This is called dirty checking, and a SQLAlchemy session does
        // the same. (In Django you would have to call customer.save().)
        customer.addPoints(request.points());

        return saveLedgerEntry(customer, TransactionType.EARN, request);
    }

    // Three layers make sure that the balance never goes below zero:
    //   1. The row lock: requests for the same customer take turns.
    //   2. The check in Customer.redeemPoints: it refuses to spend more than there is.
    //   3. The check constraint in the database: the last safety net if our code has a bug.
    //
    // If anything here throws an exception, Spring undoes the whole transaction. That also
    // releases the lock, so the next request for this customer can continue.
    @Transactional
    public PointsChangeResponse redeem(Long customerId, PointsRequest request) {
        // WHY the lock comes first, before we look at the balance: without it, two requests
        // could both see 100 points, both decide that this is enough, and both spend the same
        // 100 points. This kind of bug is called "check then act": what we checked is no longer
        // true when we act on it. With the lock, nobody can change the balance in between.
        Customer customer = lockCustomer(customerId);

        customer.redeemPoints(request.points());

        return saveLedgerEntry(customer, TransactionType.REDEEM, request);
    }

    // The two methods below are shared by earn and redeem. They have no @Transactional of their
    // own, because they simply run inside the transaction of the method that calls them.

    // Loads the customer and locks the row. The lock is held until the transaction ends, which is
    // when earn or redeem returns or throws. Until then, any other request that wants to change
    // the points of the same customer waits.
    private Customer lockCustomer(Long customerId) {
        return customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
    }

    // Writes one line in the ledger and builds the answer. Call it after the balance has changed,
    // because the answer contains the new balance and the new tier.
    private PointsChangeResponse saveLedgerEntry(
            Customer customer, TransactionType type, PointsRequest request) {
        // The ledger entry is a new object that Hibernate does not know yet, so we do save it.
        PointTransaction transaction = pointTransactionRepository.save(new PointTransaction(
                customer, type, request.points(), request.description()));

        return new PointsChangeResponse(
                pointTransactionMapper.toResponse(transaction),
                customer.getPointsBalance(),
                customer.getTier());
    }
}
