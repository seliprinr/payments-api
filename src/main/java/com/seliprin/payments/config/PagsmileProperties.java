package com.seliprin.payments.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "pagsmile")
public record PagsmileProperties(
        @NotBlank String baseUrl,
        @NotBlank String appId,
        @NotBlank String securityKey,
        @NotBlank String notifyUrl,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout
) {}