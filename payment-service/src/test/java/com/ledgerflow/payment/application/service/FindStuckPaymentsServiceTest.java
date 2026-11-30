package com.ledgerflow.payment.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ledgerflow.payment.application.port.in.StuckPayment;
import com.ledgerflow.payment.application.port.out.StuckPaymentsQuery;
import com.ledgerflow.payment.domain.AccountId;
import com.ledgerflow.payment.domain.Money;
import com.ledgerflow.payment.domain.Payment;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UC6 AC6.2 and B1. The age boundary is tested with a fixed clock, never by sleeping. */
class FindStuckPaymentsServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-30T12:00:00Z");
    private static final Duration THRESHOLD = Duration.ofHours(1);

    private final StuckPaymentsQuery query = mock(StuckPaymentsQuery.class);
    private final FindStuckPaymentsService service =
            new FindStuckPaymentsService(query, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName(
            "AC6.2 asks for payments initiated strictly before now minus the threshold, so exactly at it is not stuck")
    void cutoffIsNowMinusThreshold() {
        when(query.nonTerminalInitiatedBefore(any())).thenReturn(List.of());

        service.findStuckPayments(THRESHOLD);

        verify(query).nonTerminalInitiatedBefore(NOW.minus(THRESHOLD));
    }

    @Test
    @DisplayName("B1 each reported payment carries id, status and age")
    void reportedPaymentCarriesIdStatusAndAge() {
        var payment = payment(NOW.minus(Duration.ofMinutes(90)));
        payment.approveRisk();
        when(query.nonTerminalInitiatedBefore(NOW.minus(THRESHOLD))).thenReturn(List.of(payment));

        var stuck = service.findStuckPayments(THRESHOLD);

        assertThat(stuck).containsExactly(new StuckPayment(payment.id(), payment.status(), Duration.ofMinutes(90)));
        assertThat(stuck.get(0).status().name()).isEqualTo("RISK_APPROVED");
    }

    @Test
    @DisplayName("AC6.2 nothing is reported when there are no old non-terminal payments")
    void nothingStuckReportsNothing() {
        when(query.nonTerminalInitiatedBefore(any())).thenReturn(List.of());

        assertThat(service.findStuckPayments(THRESHOLD)).isEmpty();
    }

    private static Payment payment(Instant initiatedAt) {
        return Payment.initiate(
                new AccountId(UUID.randomUUID()),
                new AccountId(UUID.randomUUID()),
                Money.of(1_000, "EUR"),
                initiatedAt);
    }
}
