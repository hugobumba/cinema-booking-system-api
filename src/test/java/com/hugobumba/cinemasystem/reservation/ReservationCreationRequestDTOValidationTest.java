package com.hugobumba.cinemasystem.reservation;

import com.hugobumba.cinemasystem.reservation.dtos.ReservationCreationRequestDTO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationCreationRequestDTOValidationTest {
    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    void shouldRequireShowtimeAndSeatList() {
        ReservationCreationRequestDTO dto = new ReservationCreationRequestDTO();
        dto.setSeatIds(List.of());

        Set<ConstraintViolation<ReservationCreationRequestDTO>> violations = validator.validate(dto);

        assertTrue(violations.stream().anyMatch(v -> "Showtime id is required".equals(v.getMessage())));
        assertTrue(violations.stream().anyMatch(v -> "At least one seat is required".equals(v.getMessage())));
    }
}
