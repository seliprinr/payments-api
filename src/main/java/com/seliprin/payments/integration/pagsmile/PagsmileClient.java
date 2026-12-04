package com.seliprin.payments.integration.pagsmile;

import com.seliprin.payments.config.PagsmileProperties;
import com.seliprin.payments.domain.Payment;
import com.seliprin.payments.integration.pagsmile.PagsmileDtos.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class PagsmileClient {

    private static final Logger log = LoggerFactory.getLogger(PagsmileClient.class);
    private static final String SUCCESS_CODE = "10000";
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final RestClient restClient;
    private final PagsmileProperties props;

    public PagsmileClient(RestClient pagsmileRestClient, PagsmileProperties props) {
        this.restClient = pagsmileRestClient;
        this.props = props;
    }

    public PayResponse createPixCharge(Payment payment) {
        var request = new PayRequest(
                props.appId(),
                "PIX",
                payment.getId().toString(),
                props.notifyUrl(),
                now(),
                payment.getDescription(),
                payment.getAmount().toPlainString(),
                payment.getCurrency(),
                payment.getCustomerDocument(),
                new Customer(payment.getCustomerName(), payment.getCustomerEmail(),
                        new Identify("CPF", payment.getCustomerDocument()))
        );

        PayResponse response = post("/trade/pay", request, PayResponse.class);
        ensureSuccess(response.code(), response.subCode(), response.subMsg());
        log.info("Pagsmile charge created paymentId={} tradeNo={} status={}",
                payment.getId(), response.tradeNo(), response.tradeStatus());
        return response;
    }

    public QueryResponse query(Payment payment) {
        var request = new QueryRequest(props.appId(), payment.getId().toString(), now());
        QueryResponse response = post("/trade/query", request, QueryResponse.class);
        ensureSuccess(response.code(), response.subCode(), response.subMsg());
        return response;
    }

    private <T> T post(String path, Object body, Class<T> type) {
        try {
            T response = restClient.post().uri(path).body(body).retrieve().body(type);
            if (response == null) {
                throw new PagsmileException("Resposta vazia do Pagsmile", true, null);
            }
            return response;
        } catch (ResourceAccessException e) {          // timeout, DNS, conexão recusada
            log.error("Pagsmile unreachable path={}", path, e);
            throw new PagsmileException("Gateway de pagamento indisponível", true, e);
        } catch (RestClientResponseException e) {      // HTTP 4xx/5xx
            log.error("Pagsmile HTTP error path={} status={} body={}",
                    path, e.getStatusCode(), e.getResponseBodyAsString());
            boolean unavailable = e.getStatusCode().is5xxServerError();
            throw new PagsmileException("Erro HTTP do gateway: " + e.getStatusCode(), unavailable, e);
        }
    }

    private void ensureSuccess(String code, String subCode, String subMsg) {
        if (!SUCCESS_CODE.equals(code)) {
            log.warn("Pagsmile business error code={} subCode={} subMsg={}", code, subCode, subMsg);
            throw new PagsmileException(
                    "Pagamento recusado pelo gateway: %s (%s)".formatted(subMsg, subCode), false, null);
        }
    }

    private static String now() {
        return ZonedDateTime.now(ZONE).format(TIMESTAMP);
    }
}