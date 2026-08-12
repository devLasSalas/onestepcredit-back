package com.example.onestepcredit.infrastructure.adapter.out.persistence;

import com.example.onestepcredit.application.port.out.CreditRepositoryPort;
import com.example.onestepcredit.domain.model.Credit;
import com.example.onestepcredit.domain.model.CreditQuery;
import com.example.onestepcredit.domain.model.CreditSummary;
import com.example.onestepcredit.domain.model.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class JpaCreditRepositoryAdapter implements CreditRepositoryPort {
    private final SpringDataCreditRepository repository;
    private final CreditPersistenceMapper mapper;

    public JpaCreditRepositoryAdapter(
            SpringDataCreditRepository repository,
            CreditPersistenceMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Credit save(Credit credit) {
        CreditJpaEntity saved = repository.save(mapper.toEntity(credit));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Credit> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public PageResult<Credit> search(CreditQuery query) {
        Sort sort = Sort.by(
                query.sortDirection().isAscending() ? Sort.Direction.ASC : Sort.Direction.DESC,
                query.sortBy().property()
        );
        Pageable pageable = PageRequest.of(query.zeroBasedPage(), query.pageSize(), sort);

        Page<CreditJpaEntity> page = query.hasSearch()
                ? repository.search(query.search(), pageable)
                : repository.findAll(pageable);

        List<Credit> items = page.getContent().stream().map(mapper::toDomain).toList();

        return PageResult.of(items, query.page(), query.pageSize(), page.getTotalElements());
    }

    @Override
    public CreditSummary summary() {
        CreditSummaryProjection row = repository.summaryRow();
        if (row == null || row.count() == null || row.count() == 0L) {
            return CreditSummary.empty();
        }

        return new CreditSummary(
                row.count(),
                row.totalAmount() == null ? BigDecimal.ZERO : row.totalAmount(),
                toBigDecimal(row.averageAmount()),
                toBigDecimal(row.averageTerm())
        );
    }

    @Override
    public boolean existsRecentDuplicate(String clientDocument, BigDecimal amount, Instant since) {
        return repository.existsByClientDocumentAndAmountAndCreatedAtAfter(
                clientDocument, amount, since);
    }

    private static BigDecimal toBigDecimal(Double value) {
        return value == null ? BigDecimal.ZERO : BigDecimal.valueOf(value);
    }
}
