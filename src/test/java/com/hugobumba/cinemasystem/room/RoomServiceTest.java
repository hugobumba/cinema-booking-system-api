package com.hugobumba.cinemasystem.room;

import com.hugobumba.cinemasystem.cinema.Cinema;
import com.hugobumba.cinemasystem.cinema.CinemaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;
    @Mock
    private CinemaRepository cinemaRepository;

    @InjectMocks
    private RoomService roomService;

    @Test
    void createRoomShouldRequireCinema() {
        Room room = new Room();
        room.setNumber("1");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> roomService.createRoom(room));

        assertEquals("Cinema is required", ex.getMessage());
    }

    @Test
    void createRoomShouldResolveCinemaAndSave() {
        Cinema cinema = new Cinema();
        cinema.setId(5L);

        Room room = new Room();
        room.setNumber("2");
        room.setCinema(cinema);

        when(cinemaRepository.findById(5L)).thenReturn(Optional.of(cinema));
        when(roomRepository.save(room)).thenReturn(room);

        Room saved = roomService.createRoom(room);

        verify(roomRepository).save(room);
        assertEquals(5L, saved.getCinema().getId());
    }
}
