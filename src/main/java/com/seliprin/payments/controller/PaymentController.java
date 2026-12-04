package com.seliprin.payments.controller;

import com.seliprin.payments.domain.PaymentStatus;
import com.seliprin.payments.dto.ApiError;
import com.seliprin.payments.dto.CreatePaymentRequest;
import com.seliprin.payments.dto.PageResponse;
import com.seliprin.payments.dto.PaymentResponse;
import com.seliprin.payments.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api/v1/payments", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Payments", description = "Criação, consulta e histórico de pagamentos Pix")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Cria um pagamento Pix",
            description = "Registra o pagamento, cria a cobrança no Pagsmile e devolve o Pix copia e cola.")
    @ApiResponse(responseCode = "201", description = "Pagamento criado")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "422", description = "Recusado pelo gateway",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "502", description = "Gateway indisponível",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<PaymentResponse> create(@Valid @RequestBody CreatePaymentRequest request) {
        var payment = service.create(request);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(payment.getId()).toUri();
        return ResponseEntity.created(location).body(PaymentResponse.from(payment));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um pagamento pelo id")
    @ApiResponse(responseCode = "200", description = "Pagamento encontrado")
    @ApiResponse(responseCode = "400", description = "Id inválido (não é UUID)",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Pagamento não encontrado",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiError.class)))
    public PaymentResponse findById(@PathVariable UUID id) {
        return PaymentResponse.from(service.findById(id));
    }

    @PostMapping("/{id}/sync")
    @Operation(summary = "Sincroniza o status com o gateway",
            description = "Consulta o Pagsmile e atualiza o status local. Pagamentos em status final não são consultados.")
    @ApiResponse(responseCode = "200", description = "Status sincronizado")
    @ApiResponse(responseCode = "404", description = "Pagamento não encontrado",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "502", description = "Gateway indisponível",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiError.class)))
    public PaymentResponse sync(@PathVariable UUID id) {
        return PaymentResponse.from(service.syncStatus(id));
    }

    @GetMapping
    @Operation(summary = "Lista o histórico de pagamentos",
            description = "Paginado, do mais recente para o mais antigo, com filtros opcionais.")
    @ApiResponse(responseCode = "200", description = "Página de pagamentos")
    @ApiResponse(responseCode = "400", description = "Parâmetro inválido",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiError.class)))
    public PageResponse<PaymentResponse> list(
            @Parameter(description = "Filtra por status") @RequestParam(required = false) PaymentStatus status,
            @Parameter(description = "Criados a partir de (ISO-8601)", example = "2026-12-01T00:00:00Z")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @Parameter(description = "Criados antes de (ISO-8601)", example = "2026-12-31T23:59:59Z")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.from(service.list(status, from, to, page, size), PaymentResponse::from);
    }
}
