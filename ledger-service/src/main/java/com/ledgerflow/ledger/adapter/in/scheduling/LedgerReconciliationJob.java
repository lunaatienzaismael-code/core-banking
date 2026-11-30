package com.ledgerflow.ledger.adapter.in.scheduling;

import com.ledgerflow.ledger.application.port.in.ReconcileLedgerUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Triggers the ledger reconciliation; the use case logs any finding. Off when {@code ledger.reconciliation.enabled} is false. */
@Component
@ConditionalOnProperty(name = "ledger.reconciliation.enabled", havingValue = "true", matchIfMissing = true)
class LedgerReconciliationJob {

    private final ReconcileLedgerUseCase reconciliation;

    LedgerReconciliationJob(ReconcileLedgerUseCase reconciliation) {
        this.reconciliation = reconciliation;
    }

    @Scheduled(cron = "${ledger.reconciliation.cron}")
    void run() {
        reconciliation.reconcile();
    }
}
