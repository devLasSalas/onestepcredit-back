package com.example.onestepcredit.application.service;

import com.example.onestepcredit.application.port.in.AuthenticateUseCase;
import com.example.onestepcredit.application.port.out.PasswordHasherPort;
import com.example.onestepcredit.application.port.out.TokenProviderPort;
import com.example.onestepcredit.application.port.out.UserRepositoryPort;
import com.example.onestepcredit.domain.exception.InvalidCredentialsException;
import com.example.onestepcredit.domain.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService implements AuthenticateUseCase {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private static final String DUMMY_HASH =
            "$2a$10$7EqJtq98hPqEX7fNZaFWoOa8Nx.aQ8ZQ8bqTQGqvYQnKQ2qLzq3Qy";

    private final UserRepositoryPort userRepository;
    private final PasswordHasherPort passwordHasher;
    private final TokenProviderPort tokenProvider;

    public AuthService(
            UserRepositoryPort userRepository,
            PasswordHasherPort passwordHasher,
            TokenProviderPort tokenProvider
    ) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.tokenProvider = tokenProvider;
    }

    @Override
    @Transactional(readOnly = true)
    public AuthSession authenticate(String email, String rawPassword) {
        String normalizedEmail = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        Optional<User> found = userRepository.findByEmail(normalizedEmail);

        String hashToCheck = found.map(User::passwordHash).orElse(DUMMY_HASH);
        boolean passwordMatches = passwordHasher.matches(
                rawPassword == null ? "" : rawPassword, hashToCheck);

        User user = found.orElseThrow(InvalidCredentialsException::new);
        if (!passwordMatches || user.isDisabled()) {
            log.warn("Intento de acceso fallido para {}", normalizedEmail);
            throw new InvalidCredentialsException();
        }

        TokenProviderPort.IssuedToken token = tokenProvider.issue(user);
        log.info("Sesion iniciada por {}", user.email());

        return new AuthSession(token.value(), token.expiresAt(), user);
    }
}
