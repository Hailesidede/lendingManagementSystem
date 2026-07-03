package com.loanmanagement.system.domains.customer.services;

import com.loanmanagement.system.core.events.CustomerRegisteredEvent;
import com.loanmanagement.system.core.exceptions.BusinessRuleException;
import com.loanmanagement.system.core.exceptions.ResourceNotFoundException;
import com.loanmanagement.system.domains.customer.dtos.CustomerRegistrationRequest;
import com.loanmanagement.system.domains.customer.dtos.CustomerResponse;
import com.loanmanagement.system.domains.customer.entities.Customer;
import com.loanmanagement.system.domains.customer.enums.CustomerSegment;
import com.loanmanagement.system.domains.customer.repositories.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CustomerService {
    private final CustomerRepository customerRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CustomerResponse createCustomer(CustomerRegistrationRequest request) {
        if (customerRepository.findByEmail(request.email()).isPresent()) {
            throw new BusinessRuleException("A customer record with this email address already exists.");
        }
        if (customerRepository.findByNationalId(request.nationalId()).isPresent()) {
            throw new BusinessRuleException("A customer record with this National ID already exists.");
        }

        Customer customer = Customer.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .phoneNumber(request.phoneNumber())
                .nationalId(request.nationalId())
                .creditScore(request.creditScore())
                .totalLoanLimit(request.totalLoanLimit())
                .customerSegment(CustomerSegment.STANDARD)
                .availableLoanLimit(request.totalLoanLimit()) // Init available = total
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        eventPublisher.publishEvent(new CustomerRegisteredEvent(
                savedCustomer.getCustomerExternalId(),
                savedCustomer.getEmail(),
                savedCustomer.getPhoneNumber()
        ));
        return mapToResponse(savedCustomer);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerByExternalId(UUID externalId) {
        Customer customer = getCustomerEntity(externalId);
        return mapToResponse(customer);
    }

    public CustomerResponse adjustLoanLimit(UUID externalId, BigDecimal newTotalLimit) {
        Customer customer = getCustomerEntity(externalId);

        BigDecimal difference = newTotalLimit.subtract(customer.getTotalLoanLimit());

        customer.setTotalLoanLimit(newTotalLimit);
        customer.setAvailableLoanLimit(customer.getAvailableLoanLimit().add(difference));

        if (customer.getAvailableLoanLimit().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("Cannot reduce limit lower than current outstanding dynamic exposure.");
        }

        return mapToResponse(customerRepository.save(customer));
    }

    public Customer getCustomerEntity(UUID externalId) {
        return customerRepository.findByCustomerExternalId(externalId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found."));
    }


    private CustomerResponse mapToResponse(Customer customer) {
        return new CustomerResponse(
                customer.getCustomerExternalId(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getEmail(),
                customer.getPhoneNumber(),
                customer.getTotalLoanLimit(),
                customer.getAvailableLoanLimit(),
                customer.getStatus().name()
        );
    }
}
