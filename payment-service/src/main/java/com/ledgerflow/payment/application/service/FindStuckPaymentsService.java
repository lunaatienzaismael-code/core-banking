package com.ledgerflow.payment.application.service;

import com.ledgerflow.payment.application.port.in.FindStuckPaymentsUseCase;
import com.ledgerflow.payment.application.port.in.StuckPayment;
import com.ledgerflow.payment.application.port.out.StuckPaymentsQuery;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class FindStuckPaymentsService implements FindStuckPaymentsUseCase {

    private static final Logger log = LoggerFactory.getLogger(FindStuckPaymentsService.class);

    private final StuckPaymentsQuery query;
    private final Clock clock;

    FindStuckPaymentsService(StuckPaymentsQuery query, Clock clock) {
        this.query = query;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StuckPayment> findStuckPayments(Duration threshold) {
        var now = clock.instant();
        var stuck = query.nonTerminalInitiatedBefore(now.minus(threshold)).stream()
                .map(p -> new StuckPayment(p.id(), p.status(), Duration.between(p.initiatedAt(), now)))
                .toList();
        if (!stuck.isEmpty()) {
            log.warn("payment.reconciliation.stuck count={} threshold={}", stuck.size(), threshold);
            stuck.forEach(s -> log.warn(
                    "payment.reconciliation.stuck.payment id={} status={} age={}", s.id(), s.status(), s.age()));
        }
        return stuck;
    }
}
