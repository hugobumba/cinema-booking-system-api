package com.hugobumba.cinemasystem.showtime;

import com.hugobumba.cinemasystem.movie.AgeRating;
import com.hugobumba.cinemasystem.movie.Movie;
import com.hugobumba.cinemasystem.movie.MovieGenre;
import com.hugobumba.cinemasystem.movie.MovieRepository;
import com.hugobumba.cinemasystem.room.Room;
import com.hugobumba.cinemasystem.room.RoomRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShowtimeServiceTest {

    @Mock
    private ShowtimeRepository showtimeRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private MovieRepository movieRepository;

    @InjectMocks
    private ShowtimeService showtimeService;

    @Test
    void createShowtimeShouldRejectOverlapInSameRoom() {
        Room room = new Room();
        room.setId(1L);
        Movie movie = buildMovie(1L, 120);

        Showtime existing = new Showtime();
        existing.setId(99L);
        existing.setRoom(room);
        existing.setMovie(buildMovie(2L, 90));
        existing.setStartTime(LocalDateTime.of(2026, 1, 1, 18, 0));

        Showtime request = new Showtime();
        request.setRoom(room);
        request.setMovie(movie);
        request.setStartTime(LocalDateTime.of(2026, 1, 1, 19, 0));
        request.setPrice(BigDecimal.TEN);

        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(showtimeRepository.findByRoomId(1L)).thenReturn(List.of(existing));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> showtimeService.createShowtime(request));

        assertEquals("Showtime overlaps with existing showtime 99 in room 1", ex.getMessage());
    }

    @Test
    void createShowtimeShouldSaveWhenNoConflict() {
        Room room = new Room();
        room.setId(1L);
        Movie movie = buildMovie(1L, 120);

        Showtime request = new Showtime();
        request.setRoom(room);
        request.setMovie(movie);
        request.setStartTime(LocalDateTime.of(2026, 1, 1, 12, 0));
        request.setPrice(BigDecimal.TEN);

        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(showtimeRepository.findByRoomId(1L)).thenReturn(List.of());
        when(showtimeRepository.save(request)).thenReturn(request);

        Showtime saved = showtimeService.createShowtime(request);

        verify(showtimeRepository).save(request);
        assertEquals(room, saved.getRoom());
        assertEquals(movie, saved.getMovie());
    }

    @Test
    void createShowtimeShouldAllowBoundaryWhenStartMatchesExistingEnd() {
        Room room = new Room();
        room.setId(1L);
        Movie movie = buildMovie(1L, 120);

        Showtime existing = new Showtime();
        existing.setId(99L);
        existing.setRoom(room);
        existing.setMovie(buildMovie(2L, 90));
        existing.setStartTime(LocalDateTime.of(2026, 1, 1, 18, 0)); // ends 19:30

        Showtime request = new Showtime();
        request.setRoom(room);
        request.setMovie(movie);
        request.setStartTime(LocalDateTime.of(2026, 1, 1, 19, 30)); // exact boundary
        request.setPrice(BigDecimal.TEN);

        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(showtimeRepository.findByRoomId(1L)).thenReturn(List.of(existing));
        when(showtimeRepository.save(request)).thenReturn(request);

        Showtime saved = showtimeService.createShowtime(request);

        verify(showtimeRepository).save(request);
        assertEquals(LocalDateTime.of(2026, 1, 1, 19, 30), saved.getStartTime());
    }

    @Test
    void createShowtimeShouldRejectOneMinuteBeforeExistingEnd() {
        Room room = new Room();
        room.setId(1L);
        Movie movie = buildMovie(1L, 120);

        Showtime existing = new Showtime();
        existing.setId(99L);
        existing.setRoom(room);
        existing.setMovie(buildMovie(2L, 90));
        existing.setStartTime(LocalDateTime.of(2026, 1, 1, 18, 0)); // ends 19:30

        Showtime request = new Showtime();
        request.setRoom(room);
        request.setMovie(movie);
        request.setStartTime(LocalDateTime.of(2026, 1, 1, 19, 29)); // overlaps by 1 minute
        request.setPrice(BigDecimal.TEN);

        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(showtimeRepository.findByRoomId(1L)).thenReturn(List.of(existing));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> showtimeService.createShowtime(request));

        assertEquals("Showtime overlaps with existing showtime 99 in room 1", ex.getMessage());
    }

    @Test
    void updateShowtimeShouldIgnoreOwnSessionWhenCheckingOverlap() {
        Room room = new Room();
        room.setId(1L);
        Movie movie = buildMovie(1L, 90);

        Showtime existing = new Showtime();
        existing.setId(50L);
        existing.setRoom(room);
        existing.setMovie(movie);
        existing.setStartTime(LocalDateTime.of(2026, 1, 1, 18, 0));
        existing.setPrice(BigDecimal.TEN);

        Showtime update = new Showtime();
        update.setId(50L);
        update.setRoom(room);
        update.setMovie(movie);
        update.setStartTime(LocalDateTime.of(2026, 1, 1, 18, 30)); // would overlap only with itself
        update.setPrice(new BigDecimal("11.00"));

        when(showtimeRepository.findById(50L)).thenReturn(Optional.of(existing));
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(showtimeRepository.findByRoomId(1L)).thenReturn(List.of(existing));
        when(showtimeRepository.save(existing)).thenReturn(existing);

        Showtime saved = showtimeService.updateShowtime(update);

        verify(showtimeRepository).save(existing);
        assertEquals(LocalDateTime.of(2026, 1, 1, 18, 30), saved.getStartTime());
        assertEquals(new BigDecimal("11.00"), saved.getPrice());
    }

    private Movie buildMovie(Long id, int durationMinutes) {
        Movie movie = new Movie();
        movie.setId(id);
        movie.setTitle("Movie");
        movie.setDescription("Desc");
        movie.setGenre(MovieGenre.ACTION);
        movie.setAgeRating(AgeRating.AGE_12);
        movie.setDurationInMinutes(durationMinutes);
        return movie;
    }
}
