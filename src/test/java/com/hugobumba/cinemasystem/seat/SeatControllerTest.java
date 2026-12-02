package com.hugobumba.cinemasystem.seat;

import com.hugobumba.cinemasystem.room.Room;
import com.hugobumba.cinemasystem.seat.dtos.SeatResponseDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SeatControllerTest {

    @Mock
    private SeatService seatService;

    @InjectMocks
    private SeatController seatController;

    @Test
    void listSeatsShouldUseRoomFilterWhenProvided() {
        Room room = new Room();
        room.setId(5L);
        Seat seat = new Seat();
        seat.setId(7L);
        seat.setRoom(room);
        seat.setSeatRow(SeatRow.B);
        seat.setSeatNumber("4");
        when(seatService.listSeatsByRoom(5L)).thenReturn(List.of(seat));

        List<SeatResponseDTO> result = seatController.listSeats(5L);

        verify(seatService).listSeatsByRoom(5L);
        assertEquals(1, result.size());
        assertEquals(7L, result.get(0).getId());
    }
}
