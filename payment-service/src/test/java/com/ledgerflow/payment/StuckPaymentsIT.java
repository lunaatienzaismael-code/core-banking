package com.ledgerflow.payment;

import static org.assertj.core.api.Assertions.assertThat;

import com.ledgerflow.payment.application.port.in.FindStuckPaymentsUseCase;
import com.ledgerflow.payment.application.port.out.StuckPaymentsQuery;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** UC6 AC6.2 against a real PostgreSQL. The job is off so only the test triggers the check. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "payment.reconciliation.enabled=false")
@Import(TestcontainersConfiguration.class)
class StuckPaymentsIT {

    private static final Duration THRESHOLD = Duration.ofHours(1);

    @Autowired
    private FindStuckPaymentsUseCase stuckPayments;

    @Autowired
    private StuckPaymentsQuery query;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from payments where currency = 'XTS'");
    }

    @Test
    @DisplayName("AC6.2 exactly the old non-terminal payments are reported")
    void onlyOldNonTerminalPaymentsAreReported() {
        var oldInitiated = insert("INITIATED", Duration.ofHours(3));
        var oldRiskApproved = insert("RISK_APPROVED", Duration.ofHours(2));
        var oldFundsReserved = insert("FUNDS_RESERVED", Duration.ofMinutes(61));
        insert("INITIATED", Duration.ofMinutes(5));
        insert("COMPLETED", Duration.ofHours(5));
        insert("REJECTED", Duration.ofHours(5));
        insert("FAILED", Duration.ofHours(5));

        var stuck = stuckPayments.findStuckPayments(THRESHOLD).stream()
                .filter(s -> ours(s.id().value()))
                .toList();

        assertThat(stuck)
                .extracting(s -> s.id().value())
                .containsExactly(oldInitiated, oldRiskApproved, oldFundsReserved);
        assertThat(stuck).allSatisfy(s -> assertThat(s.age()).isGreaterThan(THRESHOLD));
    }

    @Test
    @DisplayName("AC6.2 nothing is reported when no payment is stuck")
    void nothingIsReportedWhenNoneAreStuck() {
        insert("INITIATED", Duration.ofMinutes(5));
        insert("COMPLETED", Duration.ofDays(2));

        assertThat(stuckPayments.findStuckPayments(THRESHOLD).stream().filter(s -> ours(s.id().value())))
                .isEmpty();
    }

    @Test
    @DisplayName("AC6.2 a payment initiated exactly at the cutoff is not stuck, one microsecond earlier is")
    void paymentExactlyAtTheCutoffIsNotStuck() {
        var initiatedAt = OffsetDateTime.parse("2026-01-15T09:30:00.123456Z");
        var id = insertAt("INITIATED", initiatedAt);

        assertThat(query.nonTerminalInitiatedBefore(initiatedAt.toInstant()))
                .noneMatch(p -> p.id().value().equals(id));
        assertThat(query.nonTerminalInitiatedBefore(initiatedAt.toInstant().plusNanos(1_000)))
                .anyMatch(p -> p.id().value().equals(id));
    }

    private boolean ours(UUID id) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select exists (select 1 from payments where id = ? and currency = 'XTS')", Boolean.class, id));
    }

    private UUID insert(String status, Duration age) {
        return insertAt(status, OffsetDateTime.now().minus(age));
    }

    private UUID insertAt(String status, OffsetDateTime initiatedAt) {
        var id = UUID.randomUUID();
        jdbc.update(
                "insert into payments (id, debtor_account_id, creditor_account_id, amount, currency, status, reason,"
                        + " initiated_at, idempotency_key, request_hash, version)"
                        + " values (?, ?, ?, 100, 'XTS', ?, ?, ?, ?, ?, 0)",
                id,
                UUID.randomUUID(),
                UUID.randomUUID(),
                status,
                reasonFor(status),
                initiatedAt,
                UUID.randomUUID().toString(),
                "a".repeat(64));
        return id;
    }

    /** The schema requires a reason exactly for the statuses that carry one. */
    private static String reasonFor(String status) {
        return status.equals("REJECTED") || status.equals("FAILED") ? "test" : null;
    }
}
