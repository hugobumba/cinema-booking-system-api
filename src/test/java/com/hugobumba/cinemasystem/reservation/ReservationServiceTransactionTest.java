package com.hugobumba.cinemasystem.reservation;

import com.hugobumba.cinemasystem.cinema.Cinema;
import com.hugobumba.cinemasystem.cinema.CinemaRepository;
import com.hugobumba.cinemasystem.movie.AgeRating;
import com.hugobumba.cinemasystem.movie.Movie;
import com.hugobumba.cinemasystem.movie.MovieGenre;
import com.hugobumba.cinemasystem.movie.MovieRepository;
import com.hugobumba.cinemasystem.room.Room;
import com.hugobumba.cinemasystem.room.RoomRepository;
import com.hugobumba.cinemasystem.seat.Seat;
import com.hugobumba.cinemasystem.seat.SeatRepository;
import com.hugobumba.cinemasystem.seat.SeatRow;
import com.hugobumba.cinemasystem.showtime.Showtime;
import com.hugobumba.cinemasystem.showtime.ShowtimeRepository;
import com.hugobumba.cinemasystem.user.User;
import com.hugobumba.cinemasystem.user.UserRepository;
import com.hugobumba.cinemasystem.user.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "security.jwt.secret=test-secret-for-ci-only",
        "security.jwt.expiration-ms=3600000"
})
class ReservationServiceTransactionTest {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ReservationSeatRepository reservationSeatRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @Autowired
    private SeatRepository seatRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private CinemaRepository cinemaRepository;

    @Autowired
    private MovieRepository movieRepository;

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
        reservationSeatRepository.deleteAll();
        reservationRepository.deleteAll();
        seatRepository.deleteAll();
        showtimeRepository.deleteAll();
        roomRepository.deleteAll();
        movieRepository.deleteAll();
        cinemaRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void confirmReservationShouldPersistExpirationAndSeatReleaseBeforeConflictResponse() {
        User customer = createAndAuthenticateCustomer();
        Showtime showtime = createShowtime();
        Seat seat = createSeat(showtime.getRoom());
        Reservation reservation = createPendingReservation(customer, showtime, seat);

        ReservationConfirmationExpiredException exception = assertThrows(
                ReservationConfirmationExpiredException.class,
                () -> reservationService.confirmReservation(reservation.getId())
        );

        assertEquals("Reservation has expired and cannot be confirmed", exception.getMessage());

        Optional<Reservation> persistedReservation = reservationRepository.findById(reservation.getId());
        assertTrue(persistedReservation.isPresent());
        assertEquals(ReservationStatus.EXPIRED, persistedReservation.get().getStatus());
        assertFalse(
                reservationSeatRepository.existsByIdShowtimeIdAndSeatId(showtime.getId(), seat.getId())
        );
    }

    @Test
    void updateReservationStatusConfirmShouldPersistExpirationAndSeatReleaseBeforeConflictResponse() {
        User customer = createUser("Customer Two", "customer.transaction.2@test.com", UserRole.CUSTOMER);
        authenticateAs(createUser("Admin", "admin.transaction@test.com", UserRole.ADMIN));

        Showtime showtime = createShowtime();
        Seat seat = createSeat(showtime.getRoom());
        Reservation reservation = createPendingReservation(customer, showtime, seat);

        ReservationConfirmationExpiredException exception = assertThrows(
                ReservationConfirmationExpiredException.class,
                () -> reservationService.updateReservationStatus(reservation.getId(), ReservationStatus.CONFIRMED)
        );

        assertEquals("Reservation has expired and cannot be confirmed", exception.getMessage());

        Optional<Reservation> persistedReservation = reservationRepository.findById(reservation.getId());
        assertTrue(persistedReservation.isPresent());
        assertEquals(ReservationStatus.EXPIRED, persistedReservation.get().getStatus());
        assertFalse(
                reservationSeatRepository.existsByIdShowtimeIdAndSeatId(showtime.getId(), seat.getId())
        );
    }

    private User createAndAuthenticateCustomer() {
        User persistedCustomer = createUser("Customer", "customer.transaction@test.com", UserRole.CUSTOMER);
        authenticateAs(persistedCustomer);
        return persistedCustomer;
    }

    private User createUser(String name, String email, UserRole role) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword("irrelevant");
        user.setRole(role);
        return userRepository.save(user);
    }

    private void authenticateAs(User user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getEmail(), "password", List.of())
        );
    }

    private Showtime createShowtime() {
        Cinema cinema = new Cinema();
        cinema.setName("Cinema TX");
        cinema.setLocation("Lisbon");
        Cinema persistedCinema = cinemaRepository.save(cinema);

        Room room = new Room();
        room.setNumber("1");
        room.setCinema(persistedCinema);
        Room persistedRoom = roomRepository.save(room);

        Movie movie = new Movie();
        movie.setTitle("TX Movie");
        movie.setDescription("Test movie");
        movie.setPosterUrl("https://example.com/poster.jpg");
        movie.setGenre(MovieGenre.ACTION);
        movie.setDurationInMinutes(120);
        movie.setAgeRating(AgeRating.AGE_12);
        Movie persistedMovie = movieRepository.save(movie);

        Showtime showtime = new Showtime();
        showtime.setRoom(persistedRoom);
        showtime.setMovie(persistedMovie);
        showtime.setStartTime(LocalDateTime.now().plusHours(1));
        showtime.setPrice(new BigDecimal("10.00"));
        return showtimeRepository.save(showtime);
    }

    private Seat createSeat(Room room) {
        Seat seat = new Seat();
        seat.setRoom(room);
        seat.setSeatRow(SeatRow.A);
        seat.setSeatNumber("5");
        return seatRepository.save(seat);
    }

    private Reservation createPendingReservation(User customer, Showtime showtime, Seat seat) {
        Reservation reservation = new Reservation();
        reservation.setUser(customer);
        reservation.setShowtime(showtime);
        reservation.setStatus(ReservationStatus.PENDING);
        reservation.setTotalPrice(new BigDecimal("10.00"));
        reservation.setCreatedAt(LocalDateTime.now().minusMinutes(30));
        reservation.setUpdatedAt(LocalDateTime.now().minusMinutes(30));
        Reservation persistedReservation = reservationRepository.save(reservation);

        ReservationSeat reservationSeat = new ReservationSeat();
        reservationSeat.setId(new ReservationSeatId(persistedReservation.getId(), seat.getId(), showtime.getId()));
        reservationSeat.setReservation(persistedReservation);
        reservationSeat.setSeat(seat);
        reservationSeat.setShowtime(showtime);
        reservationSeatRepository.save(reservationSeat);
        persistedReservation.getReservationSeats().add(reservationSeat);

        return persistedReservation;
    }
}




