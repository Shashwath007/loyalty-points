package com.shashwath.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shashwath.loyalty.dto.CreateCustomerRequest;
import com.shashwath.loyalty.dto.CustomerResponse;
import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.exception.DuplicateEmailException;
import com.shashwath.loyalty.mapper.CustomerMapper;
import com.shashwath.loyalty.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Checks the business rules on their own, without Spring and without a database.
 *
 * <p>WHY: these tests start very quickly, and if one fails, the problem is in the service.
 *
 * <p>{@code @ExtendWith} plugs extra behaviour into JUnit, similar to a pytest plugin. Here Mockito
 * uses it to create the fake objects before each test.
 */
@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    // @Mock creates a fake repository, like Mock(spec=CustomerRepository) in Python.
    // It does nothing until we tell it what to answer.
    @Mock
    private CustomerRepository customerRepository;

    // @Captor records the value passed to a fake, so that we can look at it afterwards.
    @Captor
    private ArgumentCaptor<Customer> savedCustomer;

    private CustomerService customerService;

    // @BeforeEach runs before every test, like setUp in unittest.
    // WHY a real mapper: it is simple and needs no database, so faking it would only hide mistakes.
    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerRepository, new CustomerMapper());
    }

    @Test
    void createSavesANewCustomerAndReturnsIt() {
        when(customerRepository.existsByEmail("asha@example.com")).thenReturn(false);
        // Hand back the customer that was passed in. The id and createdAt stay empty here,
        // because only the real database and JPA set them.
        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerResponse response =
                customerService.create(new CreateCustomerRequest("Asha Rao", "asha@example.com"));

        // verify checks that save was called exactly once, like assert_called_once in Python.
        verify(customerRepository).save(savedCustomer.capture());
        assertThat(savedCustomer.getValue().getName()).isEqualTo("Asha Rao");
        assertThat(savedCustomer.getValue().getEmail()).isEqualTo("asha@example.com");

        assertThat(response.name()).isEqualTo("Asha Rao");
        assertThat(response.email()).isEqualTo("asha@example.com");
    }

    @Test
    void createRejectsADuplicateEmailWithoutSaving() {
        when(customerRepository.existsByEmail("asha@example.com")).thenReturn(true);

        assertThatThrownBy(() ->
                customerService.create(new CreateCustomerRequest("Asha Again", "asha@example.com")))
                .isInstanceOf(DuplicateEmailException.class);

        verify(customerRepository, never()).save(any());
    }
}
