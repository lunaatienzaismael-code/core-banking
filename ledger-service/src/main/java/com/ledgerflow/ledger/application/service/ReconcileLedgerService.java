package com.ledgerflow.ledger.application.service;

import com.ledgerflow.ledger.application.port.in.LedgerReconciliation;
import com.ledgerflow.ledger.application.port.in.ReconcileLedgerUseCase;
import com.ledgerflow.ledger.application.port.out.PostingTotals;
import com.ledgerflow.ledger.domain.Money;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ReconcileLedgerService implements ReconcileLedgerUseCase {

    private static final Logger log = LoggerFactory.getLogger(ReconcileLedgerService.class);

    private final PostingTotals totals;

    ReconcileLedgerService(PostingTotals totals) {
        this.totals = totals;
    }

    // One statement, so one snapshot: a transaction committing meanwhile cannot show up half-counted.
    @Override
    @Transactional(readOnly = true)
    public LedgerReconciliation reconcile() {
        var imbalances = totals.signedTotalsByCurrency().stream()
                .filter(total -> !total.isZero())
                .toList();
        imbalances.forEach(this::report);
        return new LedgerReconciliation(imbalances);
    }

    private void report(Money imbalance) {
        log.warn(
                "ledger.reconciliation.imbalance currency={} amountMinor={}",
                imbalance.currency().getCurrencyCode(),
                imbalance.amount());
    }
}
