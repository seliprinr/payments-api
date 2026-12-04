package com.seliprin.payments.integration.pagsmile;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class PagsmileDtos {

    private PagsmileDtos() {}

    public record PayRequest(
            @JsonProperty("app_id") String appId,
            @JsonProperty("method") String method,
            @JsonProperty("out_trade_no") String outTradeNo,
            @JsonProperty("notify_url") String notifyUrl,
            @JsonProperty("timestamp") String timestamp,
            @JsonProperty("subject") String subject,
            @JsonProperty("order_amount") String orderAmount,
            @JsonProperty("order_currency") String orderCurrency,
            @JsonProperty("buyer_id") String buyerId,
            @JsonProperty("customer") Customer customer
    ) {}

    public record Customer(
            @JsonProperty("name") String name,
            @JsonProperty("email") String email,
            @JsonProperty("identify") Identify identify
    ) {}

    public record Identify(
            @JsonProperty("type") String type,
            @JsonProperty("number") String number
    ) {}

    public record QueryRequest(
            @JsonProperty("app_id") String appId,
            @JsonProperty("out_trade_no") String outTradeNo,
            @JsonProperty("timestamp") String timestamp
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PayResponse(
            @JsonProperty("code") String code,
            @JsonProperty("msg") String msg,
            @JsonProperty("sub_code") String subCode,
            @JsonProperty("sub_msg") String subMsg,
            @JsonProperty("trade_no") String tradeNo,
            @JsonProperty("out_trade_no") String outTradeNo,
            @JsonProperty("trade_status") String tradeStatus,
            @JsonProperty("qr_code") String qrCode,
            @JsonProperty("pay_url") String payUrl,
            @JsonProperty("expired") Long expiredSeconds
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record QueryResponse(
            @JsonProperty("code") String code,
            @JsonProperty("msg") String msg,
            @JsonProperty("sub_code") String subCode,
            @JsonProperty("sub_msg") String subMsg,
            @JsonProperty("trade_no") String tradeNo,
            @JsonProperty("out_trade_no") String outTradeNo,
            @JsonProperty("trade_status") String tradeStatus
    ) {}
}