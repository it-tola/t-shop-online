package com.it_tola.tola_store.common.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentMethodTest {

    @ParameterizedTest
    @ValueSource(strings = {"BAKONG", "bakong", "Bakong", "KHQR", "khqr", "BAKONG_KHQR"})
    @DisplayName("fromString resolves Bakong variants to BAKONG")
    void fromString_resolvesBakongVariants(String input) {
        assertThat(PaymentMethod.fromString(input)).isEqualTo(PaymentMethod.BAKONG);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABA", "aba", "Aba", "ABA PayWay", "payway", "abapay_khqr"})
    @DisplayName("fromString resolves ABA variants to ABA")
    void fromString_resolvesAbaVariants(String input) {
        assertThat(PaymentMethod.fromString(input)).isEqualTo(PaymentMethod.ABA);
    }

    @Test
    @DisplayName("fromString returns null for null or blank input")
    void fromString_returnsNull_forBlankOrNull() {
        assertThat(PaymentMethod.fromString(null)).isNull();
        assertThat(PaymentMethod.fromString("")).isNull();
        assertThat(PaymentMethod.fromString("   ")).isNull();
    }

    @Test
    @DisplayName("fromString returns null for unknown payment methods")
    void fromString_returnsNull_forUnknown() {
        assertThat(PaymentMethod.fromString("PAYPAL")).isNull();
        assertThat(PaymentMethod.fromString("UNKNOWN")).isNull();
    }
}
