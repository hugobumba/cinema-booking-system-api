package com.hugobumba.cinemasystem.cinema;

import com.hugobumba.cinemasystem.cinema.dtos.CinemaResponseDTO;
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
class CinemaControllerTest {

    @Mock
    private CinemaService cinemaService;

    @InjectMocks
    private CinemaController cinemaController;

    @Test
    void getAllCinemasShouldCallListAllWhenLocationMissing() {
        Cinema cinema = new Cinema();
        cinema.setId(1L);
        cinema.setName("Cinema A");
        cinema.setLocation("Lisbon");
        when(cinemaService.listAllCinemas()).thenReturn(List.of(cinema));

        List<CinemaResponseDTO> result = cinemaController.getAllCinemas(null);

        verify(cinemaService).listAllCinemas();
        assertEquals(1, result.size());
        assertEquals("Cinema A", result.get(0).getName());
    }
}
