package com.example.onestepcredit.application.port.in;

import com.example.onestepcredit.domain.model.Credit;

import java.util.UUID;

public interface GetCreditUseCase {
    Credit getById(UUID id);
}
