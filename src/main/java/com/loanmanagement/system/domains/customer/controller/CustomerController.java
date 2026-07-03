package com.loanmanagement.system.domains.customer.controller;

import com.loanmanagement.system.domains.customer.dtos.CustomerRegistrationRequest;
import com.loanmanagement.system.domains.customer.dtos.CustomerResponse;
import com.loanmanagement.system.domains.customer.services.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping
    public ResponseEntity<CustomerResponse> registerCustomer(@Valid @RequestBody CustomerRegistrationRequest request) {
        return new ResponseEntity<>(customerService.createCustomer(request), HttpStatus.CREATED);
    }

    @GetMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> fetchCustomerProfile(@PathVariable UUID customerId) {
        return ResponseEntity.ok(customerService.getCustomerByExternalId(customerId));
    }

    @PutMapping("/{customerId}/limit")
    public ResponseEntity<CustomerResponse> updateRiskExposureLimit(
            @PathVariable UUID customerId,
            @RequestParam BigDecimal newLimit) {
        return ResponseEntity.ok(customerService.adjustLoanLimit(customerId, newLimit));
    }
}
