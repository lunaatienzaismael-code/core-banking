package com.ledgerflow.payment.application.port.in;

import java.time.Duration;
import java.util.List;

public interface FindStuckPaymentsUseCase {

    /**
     * Finds the payments still non-terminal after more than {@code threshold} since initiation (UC6); a payment exactly
     * at the threshold is not stuck. Reports them and repairs nothing.
     */
    List<StuckPayment> findStuckPayments(Duration threshold);
}
