package com.ledgerflow.ledger.adapter.in.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.ledgerflow.ledger.application.port.in.ReconcileLedgerUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/** B2: the job is on by default and off when the property says so. */
class LedgerReconciliationJobTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner().withUserConfiguration(Config.class);

    @Test
    void jobExistsByDefault() {
        runner.run(context -> assertThat(context).hasSingleBean(LedgerReconciliationJob.class));
    }

    @Test
    void jobIsAbsentWhenDisabledByProperty() {
        runner.withPropertyValues("ledger.reconciliation.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(LedgerReconciliationJob.class));
    }

    @Import(LedgerReconciliationJob.class)
    static class Config {
        @Bean
        ReconcileLedgerUseCase useCase() {
            return mock(ReconcileLedgerUseCase.class);
        }
    }
}
