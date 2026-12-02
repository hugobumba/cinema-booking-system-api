package com.hugobumba.cinemasystem.reservation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ReservationSeatIdTest {

    @Test
    void equalsAndHashCodeShouldMatchForSameCompositeKey() {
        ReservationSeatId left = new ReservationSeatId(1L, 2L, 3L);
        ReservationSeatId right = new ReservationSeatId(1L, 2L, 3L);

        assertEquals(left, right);
        assertEquals(left.hashCode(), right.hashCode());
    }

    @Test
    void equalityShouldIncludeEveryCompositeKeyComponent() {
        ReservationSeatId key = new ReservationSeatId(1L, 2L, 3L);

        assertNotEquals(new ReservationSeatId(9L, 2L, 3L), key);
        assertNotEquals(new ReservationSeatId(1L, 9L, 3L), key);
        assertNotEquals(new ReservationSeatId(1L, 2L, 9L), key);
    }
}
