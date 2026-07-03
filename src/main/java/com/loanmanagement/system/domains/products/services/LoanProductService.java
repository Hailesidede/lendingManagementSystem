package com.loanmanagement.system.domains.products.services;

import com.loanmanagement.system.core.exceptions.BusinessRuleException;
import com.loanmanagement.system.core.exceptions.ResourceNotFoundException;
import com.loanmanagement.system.domains.products.dtos.FeeDto;
import com.loanmanagement.system.domains.products.dtos.ProductCreationRequest;
import com.loanmanagement.system.domains.products.dtos.ProductResponse;
import com.loanmanagement.system.domains.products.entities.LoanProduct;
import com.loanmanagement.system.domains.products.enums.FeeCalculationType;
import com.loanmanagement.system.domains.products.repositories.LoanProductRepository;
import com.loanmanagement.system.domains.products.vo.FeeConfiguration;
import com.loanmanagement.system.domains.products.vo.ProductFee;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class LoanProductService {

    private final LoanProductRepository productRepository;

    public ProductResponse createProduct(ProductCreationRequest request) {
        if (productRepository.existsByNameIgnoreCase(request.name())) {
            throw new BusinessRuleException("A loan product with this name already exists.");
        }

        if (request.minPrincipalAmount().compareTo(request.maxPrincipalAmount()) > 0) {
            throw new BusinessRuleException("Minimum principal cannot be greater than maximum principal.");
        }

        // Validate all incoming fees dynamically
        List<ProductFee> mappedFees = request.fees().stream().map(feeDto -> {
            if (feeDto.calculationType().name().contains("PERCENTAGE")
                    && feeDto.amount().compareTo(new BigDecimal("100")) > 0) {
                throw new BusinessRuleException(feeDto.feeName() + " percentage cannot exceed 100%.");
            }
            return ProductFee.builder()
                    .feeName(feeDto.feeName())
                    .feeTrigger(feeDto.feeTrigger())
                    .calculationType(feeDto.calculationType())
                    .amount(feeDto.amount())
                    .applicationGraceDays(feeDto.applicationGraceDays())
                    .build();
        }).collect(Collectors.toList());

        LoanProduct product = LoanProduct.builder()
                .name(request.name())
                .description(request.description())
                .minPrincipalAmount(request.minPrincipalAmount())
                .maxPrincipalAmount(request.maxPrincipalAmount())
                .tenureDuration(request.tenureDuration())
                .tenureType(request.tenureType())
                .interestRatePercentage(request.interestRatePercentage())
                .fees(mappedFees)
                .build();

        return mapToResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductByExternalId(UUID externalId) {
        return mapToResponse(getProductEntity(externalId));
    }

    public LoanProduct getProductEntity(UUID externalId) {
        return productRepository.findByProductExternalId(externalId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan product not found."));
    }

    private ProductResponse mapToResponse(LoanProduct product) {
        List<FeeDto> feeDtos = product.getFees().stream()
                .map(f -> new FeeDto(f.getFeeName(), f.getFeeTrigger(), f.getCalculationType(), f.getAmount(), f.getApplicationGraceDays()))
                .toList();

        return new ProductResponse(
                product.getProductExternalId(),
                product.getName(),
                product.getDescription(),
                product.getMinPrincipalAmount(),
                product.getMaxPrincipalAmount(),
                product.getTenureDuration(),
                product.getTenureType().name(),
                product.getInterestRatePercentage(),
                feeDtos,
                product.getStatus().name()
        );
    }
}
