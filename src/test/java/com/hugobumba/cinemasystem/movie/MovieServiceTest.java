package com.hugobumba.cinemasystem.movie;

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
class MovieServiceTest {

    @Mock
    private MovieRepository movieRepository;

    @InjectMocks
    private MovieService movieService;

    @Test
    void listMoviesByGenreShouldRequireGenre() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> movieService.listMoviesByGenre(" "));

        assertEquals("Genre is required", ex.getMessage());
    }

    @Test
    void updateMovieShouldOverwriteAllMutableFields() {
        Movie existing = buildMovie(1L, "Old", "Old desc");
        Movie update = buildMovie(1L, "New", "New desc");
        update.setPosterUrl("new-url");
        update.setDurationInMinutes(120);
        update.setGenre(MovieGenre.ACTION);
        update.setAgeRating(AgeRating.AGE_12);

        when(movieRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(movieRepository.save(existing)).thenReturn(existing);

        Movie result = movieService.updateMovie(update);

        verify(movieRepository).save(existing);
        assertEquals("New", result.getTitle());
        assertEquals("New desc", result.getDescription());
        assertEquals("new-url", result.getPosterUrl());
        assertEquals(120, result.getDurationInMinutes());
        assertEquals(MovieGenre.ACTION, result.getGenre());
        assertEquals(AgeRating.AGE_12, result.getAgeRating());
    }

    private Movie buildMovie(Long id, String title, String description) {
        Movie movie = new Movie();
        movie.setId(id);
        movie.setTitle(title);
        movie.setDescription(description);
        movie.setGenre(MovieGenre.ACTION);
        movie.setAgeRating(AgeRating.AGE_12);
        movie.setDurationInMinutes(90);
        return movie;
    }
}
