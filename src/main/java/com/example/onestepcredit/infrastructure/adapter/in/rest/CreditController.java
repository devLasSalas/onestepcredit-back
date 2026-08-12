package com.example.onestepcredit.infrastructure.adapter.in.rest;

import com.example.onestepcredit.application.port.in.GetCreditSummaryUseCase;
import com.example.onestepcredit.application.port.in.GetCreditUseCase;
import com.example.onestepcredit.application.port.in.ListCreditsUseCase;
import com.example.onestepcredit.application.port.in.RegisterCreditUseCase;
import com.example.onestepcredit.domain.model.Credit;
import com.example.onestepcredit.domain.model.CreditQuery;
import com.example.onestepcredit.domain.model.CreditSortField;
import com.example.onestepcredit.domain.model.SortDirection;
import com.example.onestepcredit.infrastructure.adapter.in.rest.dto.CreateCreditRequest;
import com.example.onestepcredit.infrastructure.adapter.in.rest.dto.CreditResponse;
import com.example.onestepcredit.infrastructure.adapter.in.rest.dto.CreditSummaryResponse;
import com.example.onestepcredit.infrastructure.adapter.in.rest.dto.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/credits")
@Tag(name = "Creditos", description = "Registro y consulta de creditos")
@SecurityRequirement(name = "bearerAuth")
public class CreditController {
    private final RegisterCreditUseCase registerCredit;
    private final ListCreditsUseCase listCredits;
    private final GetCreditUseCase getCredit;
    private final GetCreditSummaryUseCase getSummary;

    public CreditController(
            RegisterCreditUseCase registerCredit,
            ListCreditsUseCase listCredits,
            GetCreditUseCase getCredit,
            GetCreditSummaryUseCase getSummary
    ) {
        this.registerCredit = registerCredit;
        this.listCredits = listCredits;
        this.getCredit = getCredit;
        this.getSummary = getSummary;
    }

    @Operation(
            summary = "Registra un credito",
            description = """
                    Guarda el credito y deja el correo de notificacion en cola dentro de la
                    misma transaccion. La respuesta no espera al envio: el correo sale despues,
                    en segundo plano.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Credito registrado"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos"),
            @ApiResponse(responseCode = "409", description = "Registro duplicado reciente"),
            @ApiResponse(responseCode = "429", description = "Limite de peticiones excedido")
    })
    @PostMapping
    public ResponseEntity<CreditResponse> register(@Valid @RequestBody CreateCreditRequest request) {
        Credit credit = registerCredit.register(request.toCommand());
        URI location = UriComponentsBuilder.fromPath("/credits/{id}")
                .buildAndExpand(credit.id())
                .toUri();
        return ResponseEntity.created(location).body(CreditResponse.from(credit));
    }

    @Operation(
            summary = "Lista los creditos registrados",
            description = "Filtra por nombre del cliente, cedula o comercial y ordena por fecha o valor."
    )
    @GetMapping
    public PagedResponse<CreditResponse> list(
            @Parameter(description = "Texto libre: nombre del cliente, cedula o comercial")
            @RequestParam(required = false) String search,

            @Parameter(description = "Campo de orden: createdAt o amount")
            @RequestParam(required = false, defaultValue = "createdAt") String sortBy,

            @Parameter(description = "Direccion: asc o desc")
            @RequestParam(required = false, defaultValue = "desc") String sortDir,

            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "20") int pageSize
    ) {
        CreditQuery query = new CreditQuery(
                search,
                CreditSortField.from(sortBy),
                SortDirection.from(sortDir),
                page,
                pageSize
        );
        return PagedResponse.from(listCredits.list(query), CreditResponse::from);
    }

    @Operation(summary = "Metricas agregadas de la cartera")
    @GetMapping("/summary")
    public CreditSummaryResponse summary() {
        return CreditSummaryResponse.from(getSummary.summary());
    }

    @Operation(summary = "Detalle de un credito")
    @ApiResponse(responseCode = "404", description = "El credito no existe")
    @GetMapping("/{id}")
    public CreditResponse getById(@PathVariable UUID id) {
        return CreditResponse.from(getCredit.getById(id));
    }
}
