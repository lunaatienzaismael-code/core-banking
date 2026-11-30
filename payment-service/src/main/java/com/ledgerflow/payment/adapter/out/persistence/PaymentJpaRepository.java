package com.ledgerflow.payment.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PaymentJpaRepository extends JpaRepository<PaymentEntity, UUID> {

    Optional<PaymentEntity> findByIdempotencyKey(String idempotencyKey);

    List<PaymentEntity> findByStatusInAndInitiatedAtBeforeOrderByInitiatedAtAsc(
            Collection<String> statuses, OffsetDateTime cutoff);
}
