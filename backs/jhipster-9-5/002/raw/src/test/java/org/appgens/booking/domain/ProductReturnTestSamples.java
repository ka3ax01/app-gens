package org.appgens.booking.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class ProductReturnTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static ProductReturn getProductReturnSample1() {
        return new ProductReturn().id(1L).quantity(1).idempotencyKey("idempotencyKey1");
    }

    public static ProductReturn getProductReturnSample2() {
        return new ProductReturn().id(2L).quantity(2).idempotencyKey("idempotencyKey2");
    }

    public static ProductReturn getProductReturnRandomSampleGenerator() {
        return new ProductReturn()
            .id(longCount.incrementAndGet())
            .quantity(intCount.incrementAndGet())
            .idempotencyKey(UUID.randomUUID().toString());
    }
}
