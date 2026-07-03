package com.loanmanagement.system.domain.loan;

import com.loanmanagement.system.core.exceptions.BusinessRuleException;
import com.loanmanagement.system.domains.customer.entities.Customer;
import com.loanmanagement.system.domains.customer.enums.CustomerStatus;
import com.loanmanagement.system.domains.customer.services.CustomerService;
import com.loanmanagement.system.domains.loan.dtos.LoanOriginationRequest;
import com.loanmanagement.system.domains.loan.dtos.LoanOriginationResponse;
import com.loanmanagement.system.domains.loan.entities.Loan;
import com.loanmanagement.system.domains.loan.repositories.LoanRepository;
import com.loanmanagement.system.domains.loan.services.LoanOriginationService;
import com.loanmanagement.system.domains.products.entities.LoanProduct;
import com.loanmanagement.system.domains.products.enums.TenureType;
import com.loanmanagement.system.domains.products.services.LoanProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanOriginationServiceTest {
    @Mock
    private LoanRepository loanRepository;
    @Mock
    private CustomerService customerService;
    @Mock
    private LoanProductService productService;

    @InjectMocks
    private LoanOriginationService originationService;

    @Captor
    private ArgumentCaptor<Loan> loanCaptor;

    private Customer validCustomer;
    private LoanProduct validProduct;

    // Correctly mapped to your system's requirement for UUID
    private UUID customerId;
    private UUID productId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        productId = UUID.randomUUID();

        validCustomer = Customer.builder()
                .customerExternalId(customerId)
                .status(CustomerStatus.ACTIVE)
                .totalLoanLimit(new BigDecimal("100000.00"))
                .availableLoanLimit(new BigDecimal("50000.00"))
                .build();

        validProduct = LoanProduct.builder()
                .productExternalId(productId)
                .minPrincipalAmount(new BigDecimal("1000.00"))
                .maxPrincipalAmount(new BigDecimal("100000.00"))
                .interestRatePercentage(new BigDecimal("10.00"))
                .tenureType(TenureType.MONTHS)
                .tenureDuration(6)
                .build();
    }

    @Test
    @DisplayName("Should successfully originate loan and deduct customer limit")
    void shouldOriginateLoanSuccessfully() {
        // Arrange: using UUIDs exactly as defined in LoanOriginationRequest record
        LoanOriginationRequest request = new LoanOriginationRequest(
                customerId, productId, new BigDecimal("10000.00"), 6, false, null
        );

        when(customerService.getCustomerEntity(customerId)).thenReturn(validCustomer);
        when(productService.getProductEntity(productId)).thenReturn(validProduct);

        when(loanRepository.save(any(Loan.class))).thenAnswer(i -> i.getArguments()[0]);

        // Act
        LoanOriginationResponse response = originationService.originateLoan(request);

        // Assert
        verify(loanRepository).save(loanCaptor.capture());
        Loan savedLoan = loanCaptor.getValue();

        assertNotNull(response);
        assertEquals(6, savedLoan.getInstallments().size());

        // Ensure the limit dropped from 50000 to 40000
        assertEquals(new BigDecimal("40000.00"), validCustomer.getAvailableLoanLimit());

        // Ensure 10% flat interest was added: 10000 + 1000 = 11000
        assertEquals(0, new BigDecimal("11000.00").compareTo(savedLoan.getOutstandingBalance()));
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when requested amount exceeds product limits")
    void shouldThrowExceptionWhenAmountExceedsProductMax() {
        // Arrange
        LoanOriginationRequest request = new LoanOriginationRequest(
                customerId, productId, new BigDecimal("150000.00"), 6, false, null
        );

        validCustomer.setAvailableLoanLimit(new BigDecimal("200000.00"));

        when(customerService.getCustomerEntity(customerId)).thenReturn(validCustomer);
        when(productService.getProductEntity(productId)).thenReturn(validProduct);

        // Act & Assert
        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> originationService.originateLoan(request));

        assertEquals("Requested principal falls outside product bounds.", exception.getMessage());
        verify(loanRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should enforce Consolidated Billing Day requirement")
    void shouldEnforceConsolidatedBillingDay() {
        // Arrange - Flag is true, but day is intentionally left null
        LoanOriginationRequest request = new LoanOriginationRequest(
                customerId, productId, new BigDecimal("5000.00"), 6, true, null
        );

        when(customerService.getCustomerEntity(customerId)).thenReturn(validCustomer);
        when(productService.getProductEntity(productId)).thenReturn(validProduct);

        // Act & Assert
        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> originationService.originateLoan(request));

        assertEquals("Consolidated billing requires a specified billing day.", exception.getMessage());
    }
}
