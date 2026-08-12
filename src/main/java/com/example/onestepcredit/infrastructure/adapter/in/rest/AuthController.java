package com.example.onestepcredit.infrastructure.adapter.in.rest;

import com.example.onestepcredit.application.port.in.AuthenticateUseCase;
import com.example.onestepcredit.infrastructure.adapter.in.rest.dto.LoginRequest;
import com.example.onestepcredit.infrastructure.adapter.in.rest.dto.LoginResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticacion", description = "Emision de tokens de sesion")
public class AuthController {
    private final AuthenticateUseCase authenticate;

    public AuthController(AuthenticateUseCase authenticate) {
        this.authenticate = authenticate;
    }

    @Operation(
            summary = "Inicia sesion",
            description = "Devuelve el JWT que debe viajar en la cabecera Authorization: Bearer <token>."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesion iniciada"),
            @ApiResponse(responseCode = "401", description = "Credenciales invalidas"),
            @ApiResponse(responseCode = "429", description = "Demasiados intentos de acceso")
    })
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return LoginResponse.from(authenticate.authenticate(request.email(), request.password()));
    }

    @Operation(
            summary = "Cierra sesion",
            description = """
                    Los JWT son sin estado: el servidor no guarda la sesion, de modo que este
                    endpoint solo confirma la operacion y es el cliente quien descarta el token.
                    Se expone para que la app tenga un punto unico de cierre y para dejar sitio
                    a una lista de revocacion si mas adelante hiciera falta.
                    """
    )
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().build();
    }
}
