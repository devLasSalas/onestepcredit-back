package com.example.onestepcredit.application.port.in;

import com.example.onestepcredit.domain.model.Credit;
import com.example.onestepcredit.domain.model.CreditQuery;
import com.example.onestepcredit.domain.model.PageResult;

public interface ListCreditsUseCase {
    PageResult<Credit> list(CreditQuery query);
}
