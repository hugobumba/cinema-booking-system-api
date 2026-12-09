package com.hugobumba.cinemasystem.showtime;

import com.hugobumba.cinemasystem.movie.Movie;
import com.hugobumba.cinemasystem.showtime.dtos.ShowtimeResponseDTO;
import com.hugobumba.cinemasystem.room.Room;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShowtimeControllerTest {

    @Mock
    private ShowtimeService showtimeService;

    @InjectMocks
    private ShowtimeController showtimeController;

    @Test
    void listShowtimesShouldPrioritizeMovieFilter() {
        Showtime showtime = buildShowtime();
        when(showtimeService.listShowtimesByMovie(3L)).thenReturn(List.of(showtime));

        List<ShowtimeResponseDTO> result = showtimeController.listShowtimes(3L, 9L);

        verify(showtimeService).listShowtimesByMovie(3L);
        assertEquals(1, result.size());
        assertEquals(3L, result.get(0).getMovieId());
        assertEquals(ZoneOffset.UTC, result.get(0).getStartTime().getOffset());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 0), result.get(0).getStartTime().toLocalDateTime());
    }

    private Showtime buildShowtime() {
        Room room = new Room();
        room.setId(9L);
        Movie movie = new Movie();
        movie.setId(3L);
        Showtime showtime = new Showtime();
        showtime.setId(1L);
        showtime.setRoom(room);
        showtime.setMovie(movie);
        showtime.setStartTime(LocalDateTime.of(2026, 1, 1, 12, 0));
        showtime.setPrice(BigDecimal.TEN);
        return showtime;
    }
}
