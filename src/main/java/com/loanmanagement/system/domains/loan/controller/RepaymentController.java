package com.loanmanagement.system.domains.loan.controller;

import com.loanmanagement.system.domains.loan.dtos.RepaymentRequest;
import com.loanmanagement.system.domains.loan.dtos.RepaymentResponse;
import com.loanmanagement.system.domains.loan.services.RepaymentIngestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/repayments")
@RequiredArgsConstructor
public class RepaymentController {

    private final RepaymentIngestionService repaymentService;

    @PostMapping
    public ResponseEntity<RepaymentResponse> processPayment(@Valid @RequestBody RepaymentRequest request) {
        RepaymentResponse response = repaymentService.processRepayment(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
