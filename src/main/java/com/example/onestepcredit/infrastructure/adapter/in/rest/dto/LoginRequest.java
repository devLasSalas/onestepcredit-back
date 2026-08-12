package com.example.onestepcredit.infrastructure.adapter.in.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Credenciales de acceso")
public record LoginRequest(

        @Schema(example = "comercial@fya.com")
        @NotBlank(message = "Debe indicarse el correo")
        @Email(message = "El correo no tiene un formato valido")
        @Size(max = 120)
        String email,

        @Schema(example = "Fya2025*")
        @NotBlank(message = "Debe indicarse la contrasena")
        @Size(min = 6, max = 100, message = "La contrasena debe tener al menos 6 caracteres")
        String password
) {
}
