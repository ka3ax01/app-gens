package org.appgens.booking.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class StockReplenishmentTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static StockReplenishment getStockReplenishmentSample1() {
        return new StockReplenishment().id(1L).quantity(1).idempotencyKey("idempotencyKey1");
    }

    public static StockReplenishment getStockReplenishmentSample2() {
        return new StockReplenishment().id(2L).quantity(2).idempotencyKey("idempotencyKey2");
    }

    public static StockReplenishment getStockReplenishmentRandomSampleGenerator() {
        return new StockReplenishment()
            .id(longCount.incrementAndGet())
            .quantity(intCount.incrementAndGet())
            .idempotencyKey(UUID.randomUUID().toString());
    }
}
