package com.ledgerflow.ledger.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.ledgerflow.ledger.application.port.out.PostingTotals;
import com.ledgerflow.ledger.domain.Money;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class ReconcileLedgerServiceTest {

    private final PostingTotals totals = mock(PostingTotals.class);
    private final ReconcileLedgerService service = new ReconcileLedgerService(totals);

    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final Logger logger = (Logger) LoggerFactory.getLogger(ReconcileLedgerService.class);

    @BeforeEach
    void captureLogs() {
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void releaseLogs() {
        logger.detachAppender(logs);
    }

    @Test
    void warnsForEachImbalancedCurrency() {
        when(totals.signedTotalsByCurrency()).thenReturn(List.of(Money.of(0, "EUR"), Money.of(-250, "USD")));

        service.reconcile();

        assertThat(logs.list).hasSize(1);
        assertThat(logs.list.get(0).getLevel()).isEqualTo(Level.WARN);
        assertThat(logs.list.get(0).getFormattedMessage())
                .contains("currency=USD")
                .contains("amountMinor=-250");
    }

    @Test
    void doesNotWarnWhenBalanced() {
        when(totals.signedTotalsByCurrency()).thenReturn(List.of(Money.of(0, "EUR")));

        service.reconcile();

        assertThat(logs.list).isEmpty();
    }

    @Test
    void ledgerSumsToZeroPerCurrency() {
        when(totals.signedTotalsByCurrency()).thenReturn(List.of(Money.of(0, "EUR"), Money.of(0, "USD")));

        var result = service.reconcile();

        assertThat(result.balanced()).isTrue();
        assertThat(result.imbalances()).isEmpty();
    }

    @Test
    void noPostingsIsBalanced() {
        when(totals.signedTotalsByCurrency()).thenReturn(List.of());

        assertThat(service.reconcile().balanced()).isTrue();
    }

    @Test
    void reportsCurrencyWithImbalance() {
        when(totals.signedTotalsByCurrency())
                .thenReturn(List.of(Money.of(0, "EUR"), Money.of(-250, "USD"), Money.of(40, "GBP")));

        var result = service.reconcile();

        assertThat(result.balanced()).isFalse();
        assertThat(result.imbalances()).containsExactly(Money.of(-250, "USD"), Money.of(40, "GBP"));
    }
}
