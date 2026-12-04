package com.seliprin.payments.integration.pagsmile;

import com.seliprin.payments.domain.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class PagsmileStatusMapperTest {

    @ParameterizedTest
    @CsvSource({
            "PROCESSING, PENDING",
            "RISK_CONTROLLING, PENDING",
            "SUCCESS, PAID",
            "success, PAID",
            "REFUSED, FAILED",
            "EXPIRED, EXPIRED",
            "CANCEL, CANCELED"
    })
    void mapsGatewayStatusToPaymentStatus(String gatewayStatus, PaymentStatus expected) {
        assertThat(PagsmileStatusMapper.toPaymentStatus(gatewayStatus)).contains(expected);
    }

    @Test
    void returnsEmptyForUnknownOrNullStatus() {
        assertThat(PagsmileStatusMapper.toPaymentStatus("SOMETHING_NEW")).isEmpty();
        assertThat(PagsmileStatusMapper.toPaymentStatus(null)).isEmpty();
    }
}
