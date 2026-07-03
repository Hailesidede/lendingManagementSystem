package com.loanmanagement.system.domains.loan.jobs;

import com.loanmanagement.system.domains.loan.enums.InstallmentStatus;
import com.loanmanagement.system.domains.loan.entities.LoanInstallment;
import com.loanmanagement.system.domains.loan.repositories.LoanInstallmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoanSweepOrchestrator {

    private final LoanInstallmentRepository installmentRepository;
    private final LoanSweepProcessor sweepProcessor;

    private static final int BATCH_SIZE = 500;


    @Scheduled(cron = "0 1 0 * * ?")
    public void executeOverdueSweepJob() {
        log.info("Starting Daily Overdue Loan Sweep Job...");
        LocalDate today = LocalDate.now();
        int pageNumber = 0;
        int processedCount = 0;
        int failureCount = 0;

        List<InstallmentStatus> statuses = List.of(InstallmentStatus.PENDING, InstallmentStatus.PARTIALLY_PAID);

        Page<LoanInstallment> page;
        do {
            Pageable pageable = PageRequest.of(pageNumber, BATCH_SIZE);
            page = installmentRepository.findByDueDateBeforeAndStatusIn(today, statuses, pageable);

            for (LoanInstallment installment : page.getContent()) {
                try {
                    sweepProcessor.processOverdueInstallment(installment.getId(), today);
                    processedCount++;
                } catch (Exception e) {
                    // Catching the exception ensures one locked row doesn't kill the batch
                    log.error("Failed to process overdue installment ID: {}", installment.getId(), e);
                    failureCount++;
                }
            }
            pageNumber++;

        } while (page.hasNext());

        log.info("Completed Overdue Sweep Job. Processed successfully: {}, Failed: {}",
                processedCount, failureCount);
    }
}
