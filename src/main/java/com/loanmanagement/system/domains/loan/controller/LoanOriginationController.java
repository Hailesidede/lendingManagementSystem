package com.loanmanagement.system.domains.loan.controller;

import com.loanmanagement.system.domains.loan.dtos.LoanOriginationRequest;
import com.loanmanagement.system.domains.loan.dtos.LoanOriginationResponse;
import com.loanmanagement.system.domains.loan.services.LoanOriginationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/origination")
@RequiredArgsConstructor
public class LoanOriginationController {

    private final LoanOriginationService originationService;

    @PostMapping("/apply")
    public ResponseEntity<LoanOriginationResponse> applyForLoan(@Valid @RequestBody LoanOriginationRequest request) {
        LoanOriginationResponse response = originationService.originateLoan(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
