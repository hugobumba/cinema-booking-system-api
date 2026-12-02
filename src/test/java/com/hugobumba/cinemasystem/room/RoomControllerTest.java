package com.hugobumba.cinemasystem.room;

import com.hugobumba.cinemasystem.cinema.Cinema;
import com.hugobumba.cinemasystem.room.dtos.RoomResponseDTO;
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
class RoomControllerTest {

    @Mock
    private RoomService roomService;

    @InjectMocks
    private RoomController roomController;

    @Test
    void listRoomsShouldFilterByCinemaWhenCinemaIdProvided() {
        Room room = new Room();
        room.setId(8L);
        room.setNumber("1");
        Cinema cinema = new Cinema();
        cinema.setId(2L);
        room.setCinema(cinema);
        when(roomService.listRoomsByCinemaId(2L)).thenReturn(List.of(room));

        List<RoomResponseDTO> result = roomController.listRooms(2L);

        verify(roomService).listRoomsByCinemaId(2L);
        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).getCinemaId());
    }
}
