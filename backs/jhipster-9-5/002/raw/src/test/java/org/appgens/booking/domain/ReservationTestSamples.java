package org.appgens.booking.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class ReservationTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static Reservation getReservationSample1() {
        return new Reservation().id(1L).quantity(1).idempotencyKey("idempotencyKey1");
    }

    public static Reservation getReservationSample2() {
        return new Reservation().id(2L).quantity(2).idempotencyKey("idempotencyKey2");
    }

    public static Reservation getReservationRandomSampleGenerator() {
        return new Reservation()
            .id(longCount.incrementAndGet())
            .quantity(intCount.incrementAndGet())
            .idempotencyKey(UUID.randomUUID().toString());
    }
}
