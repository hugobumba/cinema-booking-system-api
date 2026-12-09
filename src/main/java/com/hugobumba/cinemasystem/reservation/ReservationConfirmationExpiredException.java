package com.hugobumba.cinemasystem.reservation;

public class ReservationConfirmationExpiredException extends IllegalStateException {
    public ReservationConfirmationExpiredException(String message) {
        super(message);
    }
}

