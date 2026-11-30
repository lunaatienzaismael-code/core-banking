package com.ledgerflow.ledger.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ledgerflow.ledger.application.port.out.PostingTotals;
import com.ledgerflow.ledger.domain.Money;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReconcileLedgerServiceTest {

    private final PostingTotals totals = mock(PostingTotals.class);
    private final ReconcileLedgerService service = new ReconcileLedgerService(totals);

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
