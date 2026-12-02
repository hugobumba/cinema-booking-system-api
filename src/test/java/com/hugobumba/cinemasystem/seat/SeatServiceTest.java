package com.hugobumba.cinemasystem.seat;

import com.hugobumba.cinemasystem.room.Room;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SeatServiceTest {

    @Mock
    private SeatRepository seatRepository;

    @InjectMocks
    private SeatService seatService;

    @Test
    void createSeatShouldFailWhenDuplicateExists() {
        Room room = new Room();
        room.setId(1L);
        Seat seat = new Seat();
        seat.setRoom(room);
        seat.setSeatRow(SeatRow.A);
        seat.setSeatNumber("1");

        when(seatRepository.findByRoomIdAndSeatRowAndSeatNumber(1L, SeatRow.A, "1"))
                .thenReturn(Optional.of(new Seat()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> seatService.createSeat(seat));

        assertEquals("Seat already exists in room for row/number", ex.getMessage());
    }
}
