package com.example.onestepcredit.infrastructure.adapter.out.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface SpringDataCreditRepository extends JpaRepository<CreditJpaEntity, UUID> {
    @Query("""
            SELECT c FROM CreditJpaEntity c
            WHERE LOWER(c.clientName) LIKE LOWER(CONCAT('%', :term, '%'))
               OR LOWER(c.commercialName) LIKE LOWER(CONCAT('%', :term, '%'))
               OR c.clientDocument LIKE CONCAT('%', :term, '%')
            """)
    Page<CreditJpaEntity> search(@Param("term") String term, Pageable pageable);

    boolean existsByClientDocumentAndAmountAndCreatedAtAfter(
            String clientDocument, BigDecimal amount, Instant since);

    @Query("""
            SELECT new com.example.onestepcredit.infrastructure.adapter.out.persistence
                        .CreditSummaryProjection(
                    COUNT(c), SUM(c.amount), AVG(c.amount), AVG(c.termMonths))
            FROM CreditJpaEntity c
            """)
    CreditSummaryProjection summaryRow();
}
