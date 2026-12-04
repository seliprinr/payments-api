package com.seliprin.payments.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(name = "ApiError", description = "Erro no formato Problem Details (RFC 9457)")
public record ApiError(
        @Schema(example = "about:blank") String type,
        @Schema(example = "Dados inválidos") String title,
        @Schema(example = "400") int status,
        @Schema(example = "Um ou mais campos são inválidos") String detail,
        @Schema(example = "/api/v1/payments") String instance,
        @Schema(description = "Erros por campo (só em falhas de validação)",
                example = "{\"amount\": \"deve ser maior que ou igual a 0.10\", \"customerDocument\": \"número do registro de contribuinte individual brasileiro (CPF) inválido\"}")
        Map<String, String> errors
) {}
