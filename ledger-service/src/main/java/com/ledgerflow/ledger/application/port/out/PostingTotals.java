package com.ledgerflow.ledger.application.port.out;

import com.ledgerflow.ledger.domain.Money;
import java.util.List;

public interface PostingTotals {

    /** The signed sum of every posting, one entry per currency that has postings (zero totals included). */
    List<Money> signedTotalsByCurrency();
}
