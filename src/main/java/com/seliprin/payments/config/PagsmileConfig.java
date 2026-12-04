package com.seliprin.payments.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(PagsmileProperties.class)
public class PagsmileConfig {

    @Bean
    public RestClient pagsmileRestClient(PagsmileProperties props) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(props.connectTimeout());
        requestFactory.setReadTimeout(props.readTimeout());

        return RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(requestFactory)
                .defaultHeaders(h -> {
                    h.setBasicAuth(props.appId(), props.securityKey()); // Basic base64(app_id:key)
                    h.setContentType(MediaType.APPLICATION_JSON);
                })
                .build();
    }
}