package com.ledgerflow.payment.adapter.in.scheduling;

import com.ledgerflow.payment.application.port.in.FindStuckPaymentsUseCase;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Triggers the stuck-payment check; the use case logs any finding. Off when {@code payment.reconciliation.enabled} is false. */
@Component
@ConditionalOnProperty(name = "payment.reconciliation.enabled", havingValue = "true", matchIfMissing = true)
class StuckPaymentsJob {

    private final FindStuckPaymentsUseCase stuckPayments;
    private final Duration threshold;

    StuckPaymentsJob(
            FindStuckPaymentsUseCase stuckPayments,
            @Value("${payment.reconciliation.stuck-after}") Duration threshold) {
        this.stuckPayments = stuckPayments;
        this.threshold = threshold;
    }

    @Scheduled(cron = "${payment.reconciliation.cron}")
    void run() {
        stuckPayments.findStuckPayments(threshold);
    }
}
