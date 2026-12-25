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
        when(customerRepository.saveAndFlush(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerResponse response =
                customerService.create(new CreateCustomerRequest("Asha Rao", "asha@example.com"));

        // verify checks that saveAndFlush was called exactly once, like assert_called_once in Python.
        verify(customerRepository).saveAndFlush(savedCustomer.capture());
        assertThat(savedCustomer.getValue().getName()).isEqualTo("Asha Rao");
        assertThat(savedCustomer.getValue().getEmail()).isEqualTo("asha@example.com");

        assertThat(response.name()).isEqualTo("Asha Rao");
        assertThat(response.email()).isEqualTo("asha@example.com");
        // Every new customer starts with nothing, in the lowest tier.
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

    // Two requests arrive at the same moment: the check finds nothing, but by the time we save,
    // the other request has already taken the email and the database says no.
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
        // The balance and the lifetime points are different on purpose. WHY: if the mapper mixed
        // them up, two equal numbers would hide the mistake.
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        customer.addPoints(1000);
        customer.redeemPoints(800);
        // Optional.of puts a value in the box. The fake only answers like this for id 1.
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
        // Ravi comes first on purpose. WHY: it shows that the service keeps the order it is
        // given. The sorting itself is the job of the database.
        when(customerRepository.findAll(Sort.by("id"))).thenReturn(List.of(
                new Customer("Ravi Kumar", "ravi@example.com"),
                new Customer("Asha Rao", "asha@example.com")));

        List<CustomerResponse> customers = customerService.list();

        // extracting picks one value from each item, like [c.name for c in customers].
        assertThat(customers).extracting(CustomerResponse::name)
                .containsExactly("Ravi Kumar", "Asha Rao");
        verify(customerRepository).findAll(Sort.by("id"));
    }
}
