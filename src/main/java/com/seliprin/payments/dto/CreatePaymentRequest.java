package com.seliprin.payments.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.br.CPF;

import java.math.BigDecimal;

@Schema(description = "Dados para criar uma cobrança Pix de um produto digital")
public record CreatePaymentRequest(

        @Schema(description = "Produto ou motivo do pagamento", example = "E-book: Java para iniciantes")
        @NotBlank @Size(max = 128)
        String description,

        @Schema(description = "Valor em BRL (mín. 0.10, máx. 50000.00)", example = "39.90")
        @NotNull
        @DecimalMin(value = "0.10")
        @DecimalMax(value = "50000.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal amount,

        @Schema(description = "Nome do comprador", example = "Maria Silva")
        @NotBlank @Size(max = 120)
        String customerName,

        @Schema(description = "E-mail do comprador", example = "maria@example.com")
        @NotBlank @Email @Size(max = 160)
        String customerEmail,

        @Schema(description = "CPF do comprador, só números", example = "11032341882")
        @NotBlank @Pattern(regexp = "[0-9]{11}", message = "deve conter 11 dígitos numéricos") @CPF
        String customerDocument
) {}