package com.ledgerflow.payment.application.port.in;

import com.ledgerflow.payment.domain.PaymentId;
import com.ledgerflow.payment.domain.PaymentStatus;
import java.time.Duration;

/** A payment left in a non-terminal state, with how long it has been since it was initiated. */
public record StuckPayment(PaymentId id, PaymentStatus status, Duration age) {}
