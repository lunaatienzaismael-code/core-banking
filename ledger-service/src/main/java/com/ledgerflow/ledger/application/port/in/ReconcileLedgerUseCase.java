package com.ledgerflow.ledger.application.port.in;

public interface ReconcileLedgerUseCase {

    /** Checks that all postings sum to zero in every currency (UC6); reports any currency that does not, repairs nothing. */
    LedgerReconciliation reconcile();
}
