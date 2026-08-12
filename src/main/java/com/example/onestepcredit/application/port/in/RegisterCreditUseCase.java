package com.example.onestepcredit.application.port.in;

import com.example.onestepcredit.domain.model.Credit;

public interface RegisterCreditUseCase {
    Credit register(RegisterCreditCommand command);
}
