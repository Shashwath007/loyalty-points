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
        // This locks the customer's row. The lock is held until the transaction ends, which is
        // when this method returns or throws. Until then, any other request that wants to change
        // the points of the same customer waits.
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));

        // We never call save on the customer. Hibernate remembers how the object looked when it
        // was loaded, and compares it when the transaction ends. If something is different, it
        // writes the UPDATE itself. This is called dirty checking, and a SQLAlchemy session does
        // the same. (In Django you would have to call customer.save().)
        customer.addPoints(request.points());

        // The ledger entry is a new object that Hibernate does not know yet, so we do save it.
        PointTransaction transaction = pointTransactionRepository.save(new PointTransaction(
                customer, TransactionType.EARN, request.points(), request.description()));

        return new PointsChangeResponse(
                pointTransactionMapper.toResponse(transaction), customer.getPointsBalance());
    }
}
