package com.ledgerflow.payment.adapter.in.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ledgerflow.payment.application.port.in.FindStuckPaymentsUseCase;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.convert.ConversionService;

/** B2: the job is on by default, takes its threshold from configuration, and is off when the property says so. */
class StuckPaymentsJobTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Config.class)
            .withPropertyValues("payment.reconciliation.stuck-after=2h");

    @Test
    void jobExistsByDefault() {
        runner.run(context -> assertThat(context).hasSingleBean(StuckPaymentsJob.class));
    }

    @Test
    void runChecksWithTheConfiguredThreshold() {
        runner.run(context -> {
            context.getBean(StuckPaymentsJob.class).run();

            verify(context.getBean(FindStuckPaymentsUseCase.class)).findStuckPayments(Duration.ofHours(2));
        });
    }

    @Test
    void jobIsAbsentWhenDisabledByProperty() {
        runner.withPropertyValues("payment.reconciliation.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(StuckPaymentsJob.class));
    }

    @Import(StuckPaymentsJob.class)
    static class Config {
        /** What Spring Boot registers in the application: lets {@code @Value} read {@code 2h} as a Duration. */
        @Bean
        ConversionService conversionService() {
            return ApplicationConversionService.getSharedInstance();
        }

        @Bean
        FindStuckPaymentsUseCase useCase() {
            return mock(FindStuckPaymentsUseCase.class);
        }
    }
}
