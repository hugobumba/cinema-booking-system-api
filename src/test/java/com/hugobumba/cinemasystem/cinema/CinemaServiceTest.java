package com.hugobumba.cinemasystem.cinema;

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
class CinemaServiceTest {

    @Mock
    private CinemaRepository cinemaRepository;

    @InjectMocks
    private CinemaService cinemaService;

    @Test
    void createCinemaShouldValidateName() {
        Cinema cinema = new Cinema();
        cinema.setName(" ");
        cinema.setLocation("Lisbon");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> cinemaService.createCinema(cinema));

        assertEquals("Cinema name is required", ex.getMessage());
    }

    @Test
    void updateCinemaShouldPersistUpdatedFields() {
        Cinema existing = new Cinema();
        existing.setId(1L);
        existing.setName("Old");
        existing.setLocation("Old city");

        Cinema update = new Cinema();
        update.setId(1L);
        update.setName("New");
        update.setLocation("New city");

        when(cinemaRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(cinemaRepository.save(existing)).thenReturn(existing);

        Cinema result = cinemaService.updateCinema(update);

        verify(cinemaRepository).save(existing);
        assertEquals("New", result.getName());
        assertEquals("New city", result.getLocation());
    }
}
