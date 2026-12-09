package com.hugobumba.cinemasystem.reservation;

import com.hugobumba.cinemasystem.reservation.dtos.ReservationCreationRequestDTO;
import com.hugobumba.cinemasystem.reservation.dtos.ReservationResponseDTO;
import com.hugobumba.cinemasystem.seat.Seat;
import com.hugobumba.cinemasystem.showtime.Showtime;
import com.hugobumba.cinemasystem.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationControllerTest {

    @Mock
    private ReservationService reservationService;

    @InjectMocks
    private ReservationController reservationController;

    @Test
    void createReservationShouldDelegateWithAuthenticatedUserFlowAndSortSeatIdsInResponse() {
        ReservationCreationRequestDTO request = new ReservationCreationRequestDTO();
        request.setShowtimeId(22L);
        request.setSeatIds(List.of(7L, 3L));

        Reservation reservation = buildReservation();
        when(reservationService.createReservation(22L, List.of(7L, 3L))).thenReturn(reservation);

        ReservationResponseDTO response = reservationController.createReservation(request);

        verify(reservationService).createReservation(22L, List.of(7L, 3L));
        assertEquals(List.of(3L, 7L), response.getSeatIds());
        assertEquals(9L, response.getUserId());
        assertEquals(ZoneOffset.UTC, response.getCreatedAt().getOffset());
    }

    @Test
    void listReservationsShouldUseUserFilterWhenProvided() {
        Reservation reservation = buildReservation();
        when(reservationService.listReservationsByUser(9L)).thenReturn(List.of(reservation));

        List<ReservationResponseDTO> result = reservationController.listReservations(9L);

        verify(reservationService).listReservationsByUser(9L);
        assertEquals(1, result.size());
    }

    private Reservation buildReservation() {
        User user = new User();
        user.setId(9L);

        Showtime showtime = new Showtime();
        showtime.setId(22L);

        Seat seatA = new Seat();
        seatA.setId(7L);
        Seat seatB = new Seat();
        seatB.setId(3L);

        ReservationSeat rsA = new ReservationSeat();
        rsA.setId(new ReservationSeatId(100L, 7L, 22L));
        rsA.setSeat(seatA);
        rsA.setShowtime(showtime);
        ReservationSeat rsB = new ReservationSeat();
        rsB.setId(new ReservationSeatId(100L, 3L, 22L));
        rsB.setSeat(seatB);
        rsB.setShowtime(showtime);

        Reservation reservation = new Reservation();
        reservation.setId(100L);
        reservation.setUser(user);
        reservation.setShowtime(showtime);
        reservation.setStatus(ReservationStatus.PENDING);
        reservation.setTotalPrice(BigDecimal.valueOf(20));
        reservation.setCreatedAt(LocalDateTime.now().minusMinutes(1));
        reservation.setUpdatedAt(LocalDateTime.now());
        reservation.setReservationSeats(new LinkedHashSet<>(List.of(rsA, rsB)));
        return reservation;
    }
}
