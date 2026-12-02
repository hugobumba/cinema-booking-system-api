package com.hugobumba.cinemasystem.movie;

import com.hugobumba.cinemasystem.movie.dtos.MovieResponseDTO;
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
class MovieControllerTest {

    @Mock
    private MovieService movieService;

    @InjectMocks
    private MovieController movieController;

    @Test
    void listMoviesShouldCallListByGenreWhenGenreProvided() {
        Movie movie = new Movie();
        movie.setId(1L);
        movie.setTitle("Avatar");
        movie.setDescription("Desc");
        movie.setGenre(MovieGenre.ACTION);
        movie.setAgeRating(AgeRating.AGE_12);
        movie.setDurationInMinutes(120);
        when(movieService.listMoviesByGenre("ACTION")).thenReturn(List.of(movie));

        List<MovieResponseDTO> result = movieController.listMovies("ACTION");

        verify(movieService).listMoviesByGenre("ACTION");
        assertEquals(1, result.size());
        assertEquals("Avatar", result.get(0).getTitle());
    }
}
