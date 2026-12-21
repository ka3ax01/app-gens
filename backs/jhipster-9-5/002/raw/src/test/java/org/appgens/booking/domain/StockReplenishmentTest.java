package org.appgens.booking.domain;

import static org.appgens.booking.domain.ProductTestSamples.*;
import static org.appgens.booking.domain.StockReplenishmentTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.appgens.booking.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class StockReplenishmentTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(StockReplenishment.class);
        StockReplenishment stockReplenishment1 = getStockReplenishmentSample1();
        StockReplenishment stockReplenishment2 = new StockReplenishment();
        assertThat(stockReplenishment1).isNotEqualTo(stockReplenishment2);

        stockReplenishment2.setId(stockReplenishment1.getId());
        assertThat(stockReplenishment1).isEqualTo(stockReplenishment2);

        stockReplenishment2 = getStockReplenishmentSample2();
        assertThat(stockReplenishment1).isNotEqualTo(stockReplenishment2);
    }

    @Test
    void productTest() {
        StockReplenishment stockReplenishment = getStockReplenishmentRandomSampleGenerator();
        Product productBack = getProductRandomSampleGenerator();

        stockReplenishment.setProduct(productBack);
        assertThat(stockReplenishment.getProduct()).isEqualTo(productBack);

        stockReplenishment.product(null);
        assertThat(stockReplenishment.getProduct()).isNull();
    }
}
