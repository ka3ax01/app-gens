package org.appgens.booking.domain;

import static org.appgens.booking.domain.ProductReturnTestSamples.*;
import static org.appgens.booking.domain.ReservationTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.appgens.booking.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class ProductReturnTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(ProductReturn.class);
        ProductReturn productReturn1 = getProductReturnSample1();
        ProductReturn productReturn2 = new ProductReturn();
        assertThat(productReturn1).isNotEqualTo(productReturn2);

        productReturn2.setId(productReturn1.getId());
        assertThat(productReturn1).isEqualTo(productReturn2);

        productReturn2 = getProductReturnSample2();
        assertThat(productReturn1).isNotEqualTo(productReturn2);
    }

    @Test
    void reservationTest() {
        ProductReturn productReturn = getProductReturnRandomSampleGenerator();
        Reservation reservationBack = getReservationRandomSampleGenerator();

        productReturn.setReservation(reservationBack);
        assertThat(productReturn.getReservation()).isEqualTo(reservationBack);

        productReturn.reservation(null);
        assertThat(productReturn.getReservation()).isNull();
    }
}
