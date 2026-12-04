package com.seliprin.payments.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI paymentsOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Payments API")
                .version("1.0.0")
                .description("""
                        API de pagamentos de uma loja de produtos digitais.
                        Cria cobranças Pix no gateway Pagsmile (sandbox), persiste as transações \
                        e controla o ciclo de status: PENDING → PAID | FAILED | EXPIRED | CANCELED."""));
    }
}
