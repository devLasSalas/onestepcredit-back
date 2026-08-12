package com.example.onestepcredit.infrastructure.adapter.in.rest.dto;

import com.example.onestepcredit.application.port.in.RegisterCreditCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Datos para registrar un credito")
public record CreateCreditRequest(

        @Schema(example = "Pepito Perez")
        @NotBlank(message = "Debe indicarse el nombre del cliente")
        @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
        @Pattern(
                regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ]+(?:[ '-][a-zA-ZáéíóúÁÉÍÓÚñÑüÜ]+)*$",
                message = "El nombre solo admite letras, espacios y guiones"
        )
        String clientName,

        @Schema(example = "1032456789")
        @NotBlank(message = "Debe indicarse la cedula o ID")
        @Pattern(regexp = "^\\d{6,15}$",
                message = "La cedula debe tener entre 6 y 15 digitos, sin puntos ni espacios")
        String clientDocument,

        @Schema(example = "7800000")
        @NotNull(message = "Debe indicarse el valor del credito")
        @DecimalMin(value = "100000", message = "El monto minimo es de 100000")
        @DecimalMax(value = "500000000", message = "El monto maximo es de 500000000")
        @Digits(integer = 13, fraction = 2, message = "El monto admite maximo 2 decimales")
        BigDecimal amount,

        @Schema(example = "2", description = "Tasa mensual en porcentaje")
        @NotNull(message = "Debe indicarse la tasa de interes")
        @DecimalMin(value = "0.1", message = "La tasa minima es 0.1 %")
        @DecimalMax(value = "100", message = "La tasa maxima es 100 %")
        @Digits(integer = 3, fraction = 2, message = "La tasa admite maximo 2 decimales")
        BigDecimal interestRate,

        @Schema(example = "10")
        @NotNull(message = "Debe indicarse el plazo en meses")
        @Min(value = 1, message = "El plazo minimo es de 1 mes")
        @Max(value = 120, message = "El plazo maximo es de 120 meses")
        Integer termMonths,

        @Schema(example = "Carolina Mesa")
        @NotBlank(message = "Debe indicarse el comercial que registra el credito")
        @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
        @Pattern(
                regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ]+(?:[ '-][a-zA-ZáéíóúÁÉÍÓÚñÑüÜ]+)*$",
                message = "El nombre solo admite letras, espacios y guiones"
        )
        String commercialName
) {
    public RegisterCreditCommand toCommand() {
        return new RegisterCreditCommand(
                clientName,
                clientDocument,
                amount,
                interestRate,
                termMonths,
                commercialName
        );
    }
}
