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
import com.shashwath.loyalty.entity.Tier;
import com.shashwath.loyalty.exception.CustomerNotFoundException;
import com.shashwath.loyalty.exception.DuplicateEmailException;
import com.shashwath.loyalty.mapper.CustomerMapper;
import com.shashwath.loyalty.repository.CustomerRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Captor
    private ArgumentCaptor<Customer> savedCustomer;

    private CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerRepository, new CustomerMapper());
    }

    @Test
    void createSavesANewCustomerAndReturnsIt() {
        when(customerRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(customerRepository.saveAndFlush(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerResponse response =
                customerService.create(new CreateCustomerRequest("Asha Rao", "asha@example.com"));

        verify(customerRepository).saveAndFlush(savedCustomer.capture());
        assertThat(savedCustomer.getValue().getName()).isEqualTo("Asha Rao");
        assertThat(savedCustomer.getValue().getEmail()).isEqualTo("asha@example.com");

        assertThat(response.name()).isEqualTo("Asha Rao");
        assertThat(response.email()).isEqualTo("asha@example.com");
        assertThat(response.balance()).isZero();
        assertThat(response.lifetimePoints()).isZero();
        assertThat(response.tier()).isEqualTo(Tier.SILVER);
    }

    @Test
    void createRejectsADuplicateEmailWithoutSaving() {
        when(customerRepository.existsByEmail("asha@example.com")).thenReturn(true);

        assertThatThrownBy(() ->
                customerService.create(new CreateCustomerRequest("Asha Again", "asha@example.com")))
                .isInstanceOf(DuplicateEmailException.class);

        verify(customerRepository, never()).saveAndFlush(any());
    }

    // Two requests at the same moment: the check finds nothing, but the other request saves first.
    @Test
    void createReportsADuplicateWhenTheDatabaseRejectsTheEmail() {
        when(customerRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(customerRepository.saveAndFlush(any(Customer.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));

        assertThatThrownBy(() ->
                customerService.create(new CreateCustomerRequest("Asha Again", "asha@example.com")))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void getByIdReturnsTheMatchingCustomer() {
        // Different numbers, so that mixed up fields in the mapper would be noticed.
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        customer.addPoints(1000);
        customer.redeemPoints(800);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

        CustomerResponse response = customerService.getById(1L);

        assertThat(response.name()).isEqualTo("Asha Rao");
        assertThat(response.email()).isEqualTo("asha@example.com");
        assertThat(response.balance()).isEqualTo(200);
        assertThat(response.lifetimePoints()).isEqualTo(1000);
        assertThat(response.tier()).isEqualTo(Tier.GOLD);
    }

    @Test
    void getByIdThrowsForAnUnknownId() {
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getById(999L))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void listAsksForSortingByIdAndKeepsTheOrderOfTheRepository() {
        // Not in alphabetical order, to show that the service keeps the order of the repository.
        when(customerRepository.findAll(Sort.by("id"))).thenReturn(List.of(
                new Customer("Ravi Kumar", "ravi@example.com"),
                new Customer("Asha Rao", "asha@example.com")));

        List<CustomerResponse> customers = customerService.list();

        assertThat(customers).extracting(CustomerResponse::name)
                .containsExactly("Ravi Kumar", "Asha Rao");
        verify(customerRepository).findAll(Sort.by("id"));
    }
}
