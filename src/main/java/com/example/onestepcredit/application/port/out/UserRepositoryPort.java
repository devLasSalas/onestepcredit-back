package com.example.onestepcredit.application.port.out;

import com.example.onestepcredit.domain.model.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepositoryPort {
    Optional<User> findByEmail(String email);

    Optional<User> findById(UUID id);
}
