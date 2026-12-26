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

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    public CustomerService(CustomerRepository customerRepository, CustomerMapper customerMapper) {
        this.customerRepository = customerRepository;
        this.customerMapper = customerMapper;
    }

    @Transactional
    public CustomerResponse create(CreateCustomerRequest request) {
        // Gives a clear error in the normal case. Two requests at the same moment can both pass
        // this check, and then the unique constraint decides.
        if (customerRepository.existsByEmail(request.email())) {
            throw new DuplicateEmailException();
        }

        Customer customer = customerMapper.toEntity(request);
        Customer saved;
        try {
            // Flush now, so that a violated constraint is thrown inside this try block.
            saved = customerRepository.saveAndFlush(customer);
        } catch (DataIntegrityViolationException ex) {
            // The input is already validated, so only the unique email can fail here. The original
            // exception is left out, because its text contains the email address.
            throw new DuplicateEmailException();
        }
        return customerMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getById(Long id) {
        return customerRepository.findById(id)
                .map(customerMapper::toResponse)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    // Loads all customers. A large table would need paging.
    @Transactional(readOnly = true)
    public List<CustomerResponse> list() {
        return customerRepository.findAll(Sort.by("id")).stream()
                .map(customerMapper::toResponse)
                .toList();
    }
}
