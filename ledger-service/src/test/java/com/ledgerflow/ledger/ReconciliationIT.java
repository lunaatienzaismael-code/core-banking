package com.ledgerflow.ledger;

import static org.assertj.core.api.Assertions.assertThat;

import com.ledgerflow.ledger.application.port.in.ReconcileLedgerUseCase;
import com.ledgerflow.ledger.domain.Money;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** UC6 (AC6.1, B1). Integration tests share one database, so each one cleans up what it inserts. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "ledger.reconciliation.enabled=false")
@Import(TestcontainersConfiguration.class)
class ReconciliationIT {

    /** A test currency, so the imbalance cannot collide with the transfers other tests make. */
    private static final String ODD = "XTS";

    @Autowired
    private ReconcileLedgerUseCase reconciliation;

    @Autowired
    private JdbcTemplate jdbc;

    private LedgerFixture ledger;
    private UUID oddTransaction;

    @BeforeEach
    void setUp() {
        ledger = new LedgerFixture(jdbc);
    }

    @AfterEach
    void removeOddPostings() {
        jdbc.update("delete from postings where currency = ?", ODD);
        if (oddTransaction != null) {
            jdbc.update("delete from transactions where id = ?", oddTransaction);
            oddTransaction = null;
        }
        jdbc.update("delete from accounts where currency = ?", ODD);
    }

    @Test
    void ledgerSumsToZeroPerCurrency() {
        transferIn("EUR", 12_000);
        transferIn("EUR", 340);
        transferIn("USD", 99);
        transferIn("GBP", 5_000_000);

        var result = reconciliation.reconcile();

        assertThat(result.balanced()).isTrue();
        assertThat(result.imbalances()).isEmpty();
    }

    @Test
    void reportsCurrencyWithImbalance() {
        transferIn("EUR", 1_000);
        var account = ledger.account(ODD, "ASSET");
        var transaction = UUID.randomUUID();
        oddTransaction = transaction;
        jdbc.update("insert into transactions (id, occurred_at) values (?, now())", transaction);
        // Bypasses the domain: a single posting, so ODD sums to 700 instead of zero.
        jdbc.update(
                "insert into postings (id, transaction_id, account_id, amount, currency) values (?, ?, ?, 700, ?)",
                UUID.randomUUID(),
                transaction,
                account,
                ODD);

        var result = reconciliation.reconcile();

        assertThat(result.balanced()).isFalse();
        assertThat(result.imbalances()).containsExactly(Money.of(700, ODD));
    }

    private void transferIn(String currency, long amount) {
        ledger.transfer(ledger.account(currency, "ASSET"), ledger.account(currency, "LIABILITY"), amount, currency);
    }
}
