package org.appgens.booking.domain;

import static org.appgens.booking.domain.ProductTestSamples.*;
import static org.appgens.booking.domain.ReservationTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.appgens.booking.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class ReservationTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Reservation.class);
        Reservation reservation1 = getReservationSample1();
        Reservation reservation2 = new Reservation();
        assertThat(reservation1).isNotEqualTo(reservation2);

        reservation2.setId(reservation1.getId());
        assertThat(reservation1).isEqualTo(reservation2);

        reservation2 = getReservationSample2();
        assertThat(reservation1).isNotEqualTo(reservation2);
    }

    @Test
    void productTest() {
        Reservation reservation = getReservationRandomSampleGenerator();
        Product productBack = getProductRandomSampleGenerator();

        reservation.setProduct(productBack);
        assertThat(reservation.getProduct()).isEqualTo(productBack);

        reservation.product(null);
        assertThat(reservation.getProduct()).isNull();
    }
}
