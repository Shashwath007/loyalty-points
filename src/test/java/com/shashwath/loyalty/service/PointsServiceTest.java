package com.shashwath.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.shashwath.loyalty.dto.BalanceResponse;
import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.exception.CustomerNotFoundException;
import com.shashwath.loyalty.repository.CustomerRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Checks the rules for points on their own, without Spring and without a database. */
@ExtendWith(MockitoExtension.class)
class PointsServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    // WHY a fake customer: a real one always starts at 0, and nothing can change that yet. A test
    // with 0 would also pass if the service forgot to read the balance at all.
    @Mock
    private Customer customer;

    // @InjectMocks creates the real service and passes the fakes above to its constructor.
    @InjectMocks
    private PointsService pointsService;

    @Test
    void getBalanceReturnsTheBalanceOfTheCustomer() {
        when(customer.getPointsBalance()).thenReturn(120L);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

        assertThat(pointsService.getBalance(1L)).isEqualTo(new BalanceResponse(1L, 120));
    }

    @Test
    void getBalanceThrowsForAnUnknownCustomer() {
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pointsService.getBalance(999L))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining("999");
    }
}
