package com.example.onestepcredit.infrastructure.adapter.out.persistence;

import com.example.onestepcredit.domain.model.Credit;
import org.springframework.stereotype.Component;

@Component
public class CreditPersistenceMapper {
    public CreditJpaEntity toEntity(Credit credit) {
        return new CreditJpaEntity(
                credit.id(),
                credit.clientName(),
                credit.clientDocument(),
                credit.amount(),
                credit.interestRate(),
                credit.termMonths(),
                credit.commercialName(),
                credit.status(),
                credit.notificationStatus(),
                credit.createdAt()
        );
    }

    public Credit toDomain(CreditJpaEntity entity) {
        return new Credit(
                entity.getId(),
                entity.getClientName(),
                entity.getClientDocument(),
                entity.getAmount(),
                entity.getInterestRate(),
                entity.getTermMonths(),
                entity.getCommercialName(),
                entity.getStatus(),
                entity.getNotificationStatus(),
                entity.getCreatedAt()
        );
    }
}
