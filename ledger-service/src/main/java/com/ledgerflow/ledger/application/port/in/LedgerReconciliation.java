package com.ledgerflow.ledger.application.port.in;

import com.ledgerflow.ledger.domain.Money;
import java.util.List;

/**
 * Outcome of one ledger reconciliation.
 *
 * @param imbalances one entry per currency whose postings do not sum to zero, in minor units; empty when balanced
 */
public record LedgerReconciliation(List<Money> imbalances) {

    public LedgerReconciliation {
        imbalances = List.copyOf(imbalances);
        if (imbalances.stream().anyMatch(Money::isZero)) {
            throw new IllegalArgumentException("a zero total is not an imbalance");
        }
    }

    public boolean balanced() {
        return imbalances.isEmpty();
    }
}
