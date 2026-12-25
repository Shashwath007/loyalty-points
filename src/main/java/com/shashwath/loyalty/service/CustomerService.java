package com.shashwath.loyalty.service;

import com.shashwath.loyalty.dto.CreateCustomerRequest;
import com.shashwath.loyalty.dto.CustomerResponse;
import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.exception.CustomerNotFoundException;
import com.shashwath.loyalty.exception.DuplicateEmailException;
import com.shashwath.loyalty.mapper.CustomerMapper;
import com.shashwath.loyalty.repository.CustomerRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The business rules for customers.
 *
 * <p>WHY the rules live here and not in the controller: the controller's job is HTTP (paths, status
 * codes, JSON). A rule such as "emails must be unique" is true no matter how a request arrives.
 * Here it can be reused, for example by a file import, and tested without a web server.
 *
 * <p>{@code @Service} works like {@code @Component}: Spring creates one object of this class. The
 * different name tells the reader that this class holds business logic.
 */
@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    // Constructor injection: Spring sees what this constructor needs and passes it in. With only
    // one constructor, no annotation is required.
    //
    // WHY this is better than @Autowired on a field:
    // - The fields can be final, so they are always set and never change.
    // - The object cannot exist without what it needs.
    // - A test can simply call new CustomerService(...) with fake parts, without Spring.
    public CustomerService(CustomerRepository customerRepository, CustomerMapper customerMapper) {
        this.customerRepository = customerRepository;
        this.customerMapper = customerMapper;
    }

    // @Transactional runs the whole method in one database transaction, like
    // "with session.begin():" in SQLAlchemy or @transaction.atomic in Django.
    // If the method finishes, the changes are saved. If it throws a RuntimeException, they are
    // all undone, so we never keep half-finished work.
    @Transactional
    public CustomerResponse create(CreateCustomerRequest request) {
        // This check gives a clear error in the normal case, but it is not a full guarantee.
        // Two requests at the same moment can both get "false" here, and both try to save.
        // The real safety net is the unique constraint in the database: it accepts one row and
        // rejects the other. The catch block below turns that rejection into the same clear error.
        if (customerRepository.existsByEmail(request.email())) {
            throw new DuplicateEmailException();
        }

        Customer customer = customerMapper.toEntity(request);
        Customer saved;
        // try and catch work like try and except in Python.
        try {
            // WHY saveAndFlush and not save: save is allowed to wait and send its SQL later, after
            // this method has ended. saveAndFlush sends it now, so an error happens inside this
            // try block, where we can catch it.
            // We use the object it returns, because it has the new id and createdAt.
            saved = customerRepository.saveAndFlush(customer);
        } catch (DataIntegrityViolationException ex) {
            // WHY we catch it here and not in the global handler: this exception only says that
            // some database rule was broken. Here we know which one. The name and email have
            // already been validated, so only the unique email can be the problem.
            // We leave out the original exception, because its text contains the email address.
            throw new DuplicateEmailException();
        }
        return customerMapper.toResponse(saved);
    }

    // WHY readOnly = true: it says that this method only reads. Hibernate then does not have to
    // check every loaded object for changes at the end, which saves time and memory. It also
    // protects us: a change made here by mistake would not be saved.
    @Transactional(readOnly = true)
    public CustomerResponse getById(Long id) {
        // findById returns an Optional, a box that holds one customer or is empty.
        // - map converts the customer if there is one, and does nothing to an empty box.
        // - orElseThrow opens the box, or throws if it is empty.
        // In Python this would be:
        //     if customer is None:
        //         raise CustomerNotFoundException(id)
        //     return to_response(customer)
        // WHY Optional: the type itself reminds us that there may be no customer.
        //
        // customerMapper::toResponse is a method reference. It passes the method itself without
        // calling it, like passing mapper.to_response (no brackets) in Python.
        // "() -> new ..." is a lambda, so the exception is only created when it is needed.
        return customerRepository.findById(id)
                .map(customerMapper::toResponse)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    // Returning every customer is fine for a small app. A large table would need pagination,
    // which means sending one page at a time. PointsService does that for the transaction history.
    @Transactional(readOnly = true)
    public List<CustomerResponse> list() {
        // WHY we sort: without an ORDER BY, a database may return rows in any order.
        // Sort.by("id") uses the field name in the Customer class.
        //
        // A stream passes the items through one step at a time. This one does the same as
        // [to_response(c) for c in customers] in Python, and toList() collects the results.
        return customerRepository.findAll(Sort.by("id")).stream()
                .map(customerMapper::toResponse)
                .toList();
    }
}
