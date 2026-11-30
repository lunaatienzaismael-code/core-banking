package com.ledgerflow.ledger.adapter.out.persistence;

import com.ledgerflow.ledger.application.port.out.PostingTotals;
import com.ledgerflow.ledger.domain.Money;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Sums postings per currency in SQL: the check reads the source of truth, not the account counters (ADR 0009). */
@Component
class PostingTotalsAdapter implements PostingTotals {

    private static final String TOTALS_SQL =
            "select currency, sum(amount) as total from postings group by currency order by currency";

    private final JdbcClient jdbc;

    PostingTotalsAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Money> signedTotalsByCurrency() {
        return jdbc.sql(TOTALS_SQL)
                .query((row, rowNum) -> Money.of(row.getLong("total"), row.getString("currency")))
                .list();
    }
}
