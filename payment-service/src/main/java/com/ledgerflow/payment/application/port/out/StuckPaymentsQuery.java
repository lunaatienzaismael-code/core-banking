package com.ledgerflow.payment.application.port.out;

import com.ledgerflow.payment.domain.Payment;
import java.time.Instant;
import java.util.List;

public interface StuckPaymentsQuery {

    /** Payments in a non-terminal status initiated strictly before {@code cutoff}, oldest first. */
    List<Payment> nonTerminalInitiatedBefore(Instant cutoff);
}
