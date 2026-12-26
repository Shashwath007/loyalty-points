package com.shashwath.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.shashwath.loyalty.dto.BalanceResponse;
import com.shashwath.loyalty.dto.PageResponse;
import com.shashwath.loyalty.dto.PointsChangeResponse;
import com.shashwath.loyalty.dto.PointsRequest;
import com.shashwath.loyalty.dto.TransactionResponse;
import com.shashwath.loyalty.entity.Customer;
import com.shashwath.loyalty.entity.PointTransaction;
import com.shashwath.loyalty.entity.Tier;
import com.shashwath.loyalty.entity.TransactionType;
import com.shashwath.loyalty.exception.CustomerNotFoundException;
import com.shashwath.loyalty.exception.InsufficientPointsException;
import com.shashwath.loyalty.mapper.PointTransactionMapper;
import com.shashwath.loyalty.repository.CustomerRepository;
import com.shashwath.loyalty.repository.PointTransactionRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class PointsServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private PointTransactionRepository pointTransactionRepository;

    @Captor
    private ArgumentCaptor<PointTransaction> savedEntry;

    private PointsService pointsService;

    @BeforeEach
    void setUp() {
        pointsService = new PointsService(
                customerRepository, pointTransactionRepository, new PointTransactionMapper());
    }

    @Test
    void getBalanceReturnsTheBalanceOfTheCustomer() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customerWithPoints(120)));

        assertThat(pointsService.getBalance(1L)).isEqualTo(new BalanceResponse(1L, 120));
    }

    @Test
    void getBalanceThrowsForAnUnknownCustomer() {
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pointsService.getBalance(999L))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void earnAddsThePointsAndSavesOneLedgerEntry() {
        Customer customer = customerWithPoints(100);
        // Only the locking method is stubbed, so the test fails if the service uses findById.
        when(customerRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(customer));
        when(pointTransactionRepository.save(any(PointTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PointsChangeResponse response =
                pointsService.earn(1L, new PointsRequest(50L, "Order 1001"));

        assertThat(customer.getPointsBalance()).isEqualTo(150);

        verify(pointTransactionRepository).save(savedEntry.capture());
        PointTransaction entry = savedEntry.getValue();
        assertThat(entry.getCustomer()).isSameAs(customer);
        assertThat(entry.getType()).isEqualTo(TransactionType.EARN);
        assertThat(entry.getPoints()).isEqualTo(50);
        assertThat(entry.getDescription()).isEqualTo("Order 1001");

        assertThat(response.balance()).isEqualTo(150);
        assertThat(response.tier()).isEqualTo(Tier.SILVER);
        assertThat(response.transaction().type()).isEqualTo(TransactionType.EARN);
        assertThat(response.transaction().points()).isEqualTo(50);
        assertThat(response.transaction().description()).isEqualTo("Order 1001");
    }

    @Test
    void earnForAnUnknownCustomerThrowsAndSavesNothing() {
        when(customerRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pointsService.earn(999L, new PointsRequest(10L, "Nobody")))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining("999");

        verify(pointTransactionRepository, never()).save(any());
    }

    @Test
    void redeemTakesThePointsAndSavesOneLedgerEntry() {
        Customer customer = customerWithPoints(100);
        // Only the locking method is stubbed here too.
        when(customerRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(customer));
        when(pointTransactionRepository.save(any(PointTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PointsChangeResponse response =
                pointsService.redeem(1L, new PointsRequest(30L, "Coffee voucher"));

        assertThat(customer.getPointsBalance()).isEqualTo(70);

        verify(pointTransactionRepository).save(savedEntry.capture());
        PointTransaction entry = savedEntry.getValue();
        assertThat(entry.getCustomer()).isSameAs(customer);
        assertThat(entry.getType()).isEqualTo(TransactionType.REDEEM);
        // Always positive. The type gives the direction.
        assertThat(entry.getPoints()).isEqualTo(30);
        assertThat(entry.getDescription()).isEqualTo("Coffee voucher");

        assertThat(response.balance()).isEqualTo(70);
        assertThat(response.tier()).isEqualTo(Tier.SILVER);
        assertThat(response.transaction().type()).isEqualTo(TransactionType.REDEEM);
        assertThat(response.transaction().points()).isEqualTo(30);
        assertThat(response.transaction().description()).isEqualTo("Coffee voucher");
    }

    @Test
    void redeemingTooManyPointsThrowsAndSavesNoEntry() {
        Customer customer = customerWithPoints(70);
        when(customerRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> pointsService.redeem(1L, new PointsRequest(71L, "Too much")))
                .isInstanceOf(InsufficientPointsException.class)
                .hasMessage("Not enough points: 71 requested, 70 available");

        assertThat(customer.getPointsBalance()).isEqualTo(70);
        verify(pointTransactionRepository, never()).save(any());
    }

    @Test
    void redeemForAnUnknownCustomerThrowsAndSavesNoEntry() {
        when(customerRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pointsService.redeem(999L, new PointsRequest(10L, "Nobody")))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining("999");

        verify(pointTransactionRepository, never()).save(any());
    }

    @Test
    void getTransactionsAsksForTheRightPageAndReturnsIt() {
        Customer customer = customerWithPoints(100);
        when(customerRepository.existsById(1L)).thenReturn(true);
        // Only matches this exact page, size and sort order.
        Pageable secondPage = PageRequest.of(1, 2, Sort.by("id").descending());
        when(pointTransactionRepository.findByCustomerId(1L, secondPage))
                .thenReturn(new PageImpl<>(List.of(
                        new PointTransaction(customer, TransactionType.REDEEM, 25, "Coffee"),
                        new PointTransaction(customer, TransactionType.EARN, 10, "Order 1")),
                        secondPage, 5));

        PageResponse<TransactionResponse> response = pointsService.getTransactions(1L, 1, 2);

        assertThat(response.content()).extracting(TransactionResponse::description)
                .containsExactly("Coffee", "Order 1");
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(5);
        assertThat(response.totalPages()).isEqualTo(3);
    }

    @Test
    void getTransactionsForAnUnknownCustomerThrowsAndNeverReadsTheLedger() {
        when(customerRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> pointsService.getTransactions(999L, 0, 10))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining("999");

        verifyNoInteractions(pointTransactionRepository);
    }

    private Customer customerWithPoints(long points) {
        Customer customer = new Customer("Asha Rao", "asha@example.com");
        customer.addPoints(points);
        return customer;
    }
}
