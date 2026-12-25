package com.shashwath.loyalty.mapper;

import com.shashwath.loyalty.dto.CreateCustomerRequest;
import com.shashwath.loyalty.dto.CustomerResponse;
import com.shashwath.loyalty.entity.Customer;
import org.springframework.stereotype.Component;

/**
 * Converts between the API's records and the database entity.
 *
 * <p>WHY a separate class: the conversion lives in one place, so the service can focus on the
 * business rules.
 *
 * <p>{@code @Component} tells Spring to create one object of this class at startup and hand it to
 * any class that asks for it. An object managed by Spring like this is called a bean.
 */
@Component
public class CustomerMapper {

    public Customer toEntity(CreateCustomerRequest request) {
        // A record's values are read with name(), not getName().
        return new Customer(request.name(), request.email());
    }

    public CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                customer.getPointsBalance(),
                customer.getLifetimePoints(),
                customer.getTier(),
                customer.getCreatedAt());
    }
}
