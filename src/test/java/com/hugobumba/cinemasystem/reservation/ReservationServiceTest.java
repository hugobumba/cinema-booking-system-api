package com.hugobumba.cinemasystem.reservation;

import com.hugobumba.cinemasystem.room.Room;
import com.hugobumba.cinemasystem.seat.Seat;
import com.hugobumba.cinemasystem.seat.SeatRepository;
import com.hugobumba.cinemasystem.showtime.Showtime;
import com.hugobumba.cinemasystem.showtime.ShowtimeRepository;
import com.hugobumba.cinemasystem.user.User;
import com.hugobumba.cinemasystem.user.UserRepository;
import com.hugobumba.cinemasystem.user.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private ReservationSeatRepository reservationSeatRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ShowtimeRepository showtimeRepository;
    @Mock
    private SeatRepository seatRepository;
    @Mock
    private ReservationExpirationProperties reservationExpirationProperties;

    @InjectMocks
    private ReservationService reservationService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createReservationShouldPriceAndPersistUniqueSeats() {
        User customer = authenticateCustomer(4L, "customer@mail.com");
        Showtime showtime = buildShowtime(12L, 3L, new BigDecimal("12.50"));
        Seat seatA = buildSeat(5L, 3L);
        Seat seatB = buildSeat(6L, 3L);
        List<Long> seatIds = List.of(5L, 6L);
        stubReservationCreation(customer, showtime, seatIds, List.of(seatA, seatB));
        when(reservationSeatRepository.countByIdShowtimeIdAndIdSeatIdIn(12L, new LinkedHashSet<>(seatIds)))
                .thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation reservation = invocation.getArgument(0);
            reservation.setId(50L);
            return reservation;
        });

        Reservation result = reservationService.createReservation(12L, seatIds);

        assertSame(customer, result.getUser());
        assertSame(showtime, result.getShowtime());
        assertEquals(ReservationStatus.PENDING, result.getStatus());
        assertEquals(new BigDecimal("25.00"), result.getTotalPrice());
        assertEquals(2, result.getReservationSeats().size());
        assertTrue(result.getReservationSeats().stream().allMatch(reservationSeat ->
                reservationSeat.getId().getReservationId().equals(50L)
                        && reservationSeat.getId().getShowtimeId().equals(12L)
                        && reservationSeat.getReservation() == result));
        verify(reservationSeatRepository).saveAll(result.getReservationSeats());
    }

    @Test
    void createReservationShouldRejectDuplicateSeatsWithoutPersisting() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> reservationService.createReservationForUser(4L, 12L, List.of(5L, 5L))
        );

        assertEquals("Duplicate seat ids are not allowed", exception.getMessage());
        verifyNoInteractions(reservationRepository, reservationSeatRepository);
    }

    @Test
    void createReservationShouldRejectMissingSeatsWithoutPersisting() {
        User customer = authenticateCustomer(4L, "customer@mail.com");
        Showtime showtime = buildShowtime(12L, 3L, BigDecimal.TEN);
        Seat seat = buildSeat(5L, 3L);
        stubReservationCreation(customer, showtime, List.of(5L, 6L), List.of(seat));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> reservationService.createReservationForUser(4L, 12L, List.of(5L, 6L))
        );

        assertEquals("One or more seats do not exist", exception.getMessage());
        verify(reservationRepository, never()).save(any(Reservation.class));
        verify(reservationSeatRepository, never()).saveAll(any());
    }

    @Test
    void createReservationShouldRejectSeatsOutsideShowtimeRoomWithoutPersisting() {
        User customer = authenticateCustomer(4L, "customer@mail.com");
        Showtime showtime = buildShowtime(12L, 3L, BigDecimal.TEN);
        stubReservationCreation(customer, showtime, List.of(5L), List.of(buildSeat(5L, 8L)));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> reservationService.createReservationForUser(4L, 12L, List.of(5L))
        );

        assertEquals("All seats must belong to the showtime room", exception.getMessage());
        verify(reservationRepository, never()).save(any(Reservation.class));
        verify(reservationSeatRepository, never()).saveAll(any());
    }

    @Test
    void createReservationShouldRejectOccupiedSeatsWithoutPersisting() {
        User customer = authenticateCustomer(4L, "customer@mail.com");
        Showtime showtime = buildShowtime(12L, 3L, BigDecimal.TEN);
        stubReservationCreation(customer, showtime, List.of(5L), List.of(buildSeat(5L, 3L)));
        when(reservationSeatRepository.countByIdShowtimeIdAndIdSeatIdIn(12L, Set.of(5L))).thenReturn(1L);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> reservationService.createReservationForUser(4L, 12L, List.of(5L))
        );

        assertEquals("One or more seats are already reserved for this showtime", exception.getMessage());
        verify(reservationRepository, never()).save(any(Reservation.class));
        verify(reservationSeatRepository, never()).saveAll(any());
    }

    @Test
    void createReservationShouldRejectPastShowtime() {
        User customer = authenticateCustomer(4L, "customer@mail.com");
        Showtime showtime = buildShowtime(12L, 3L, BigDecimal.TEN);
        showtime.setStartTime(LocalDateTime.now().minusMinutes(1));
        when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(showtimeRepository.findById(showtime.getId())).thenReturn(Optional.of(showtime));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> reservationService.createReservationForUser(4L, 12L, List.of(5L))
        );

        assertEquals("Cannot reserve seats for a session that already started", exception.getMessage());
        verify(reservationRepository, never()).save(any(Reservation.class));
        verify(reservationSeatRepository, never()).saveAll(any());
    }

    @Test
    void customerShouldOnlyCreateAndAccessTheirOwnReservations() {
        authenticateCustomer(4L, "customer@mail.com");
        User anotherCustomer = buildCustomer(8L, "another@mail.com");
        when(userRepository.findById(8L)).thenReturn(Optional.of(anotherCustomer));
        Reservation anotherUsersReservation = buildReservation(
                70L,
                anotherCustomer,
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.PENDING,
                List.of(buildSeat(5L, 3L))
        );
        when(reservationRepository.findById(70L)).thenReturn(Optional.of(anotherUsersReservation));
        when(reservationRepository.findByUserId(4L)).thenReturn(List.of());

        AccessDeniedException createException = assertThrows(
                AccessDeniedException.class,
                () -> reservationService.createReservationForUser(8L, 12L, List.of(5L))
        );
        assertEquals("Customers can only create reservations for themselves", createException.getMessage());

        AccessDeniedException readException = assertThrows(
                AccessDeniedException.class,
                () -> reservationService.getReservationById(70L)
        );
        assertEquals("Customers can only access their own reservations", readException.getMessage());

        assertEquals(List.of(), reservationService.listReservationsByUser(4L));
        AccessDeniedException listException = assertThrows(
                AccessDeniedException.class,
                () -> reservationService.listReservationsByUser(8L)
        );
        assertEquals("Customers can only access their own reservations", listException.getMessage());

        verify(reservationRepository, never()).save(any(Reservation.class));
        verify(reservationRepository, never()).findByUserId(8L);
    }

    @Test
    void listAllReservationsShouldReturnOnlyCurrentCustomerReservations() {
        User customer = authenticateCustomer(4L, "customer@mail.com");
        Reservation own = buildReservation(
                1L,
                customer,
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.PENDING,
                List.of()
        );
        when(reservationRepository.findByUserId(4L)).thenReturn(List.of(own));

        List<Reservation> result = reservationService.listAllReservations();

        verify(reservationRepository).findByUserId(4L);
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
    }

    @Test
    void listAllReservationsShouldReturnAllForAdmin() {
        authenticateAdmin(1L, "admin@mail.com");
        Reservation first = buildReservation(
                1L,
                buildCustomer(4L, "c1@mail.com"),
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.PENDING,
                List.of()
        );
        Reservation second = buildReservation(
                2L,
                buildCustomer(5L, "c2@mail.com"),
                buildShowtime(13L, 3L, BigDecimal.TEN),
                ReservationStatus.CONFIRMED,
                List.of()
        );
        when(reservationRepository.findAll()).thenReturn(List.of(first, second));

        List<Reservation> result = reservationService.listAllReservations();

        verify(reservationRepository).findAll();
        assertEquals(2, result.size());
    }

    @Test
    void adminShouldCreateReservationForAnotherUser() {
        authenticateAdmin(1L, "admin@mail.com");
        User targetUser = buildCustomer(8L, "another@mail.com");
        Showtime showtime = buildShowtime(12L, 3L, BigDecimal.TEN);
        Seat seat = buildSeat(5L, 3L);
        stubReservationCreation(targetUser, showtime, List.of(5L), List.of(seat));
        when(reservationSeatRepository.countByIdShowtimeIdAndIdSeatIdIn(12L, Set.of(5L))).thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation reservation = invocation.getArgument(0);
            reservation.setId(90L);
            return reservation;
        });

        Reservation result = reservationService.createReservationForUser(8L, 12L, List.of(5L));

        assertEquals(8L, result.getUser().getId());
        assertEquals(ReservationStatus.PENDING, result.getStatus());
        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    void adminShouldAccessAnotherUserReservation() {
        authenticateAdmin(1L, "admin@mail.com");
        User anotherCustomer = buildCustomer(8L, "another@mail.com");
        Reservation reservation = buildReservation(
                70L,
                anotherCustomer,
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.PENDING,
                List.of()
        );
        when(reservationRepository.findById(70L)).thenReturn(Optional.of(reservation));

        Reservation result = reservationService.getReservationById(70L);

        assertEquals(70L, result.getId());
        assertEquals(8L, result.getUser().getId());
    }

    @Test
    void confirmReservationShouldNotReleaseReservedSeats() {
        User customer = authenticateCustomer(4L, "customer@mail.com");
        Reservation reservation = buildReservation(
                70L,
                customer,
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.PENDING,
                List.of(buildSeat(5L, 3L))
        );
        when(reservationRepository.findById(70L)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        Reservation result = reservationService.confirmReservation(70L);

        assertEquals(ReservationStatus.CONFIRMED, result.getStatus());
        assertEquals(1, result.getReservationSeats().size());
        verify(reservationRepository).save(reservation);
        verifyNoInteractions(reservationSeatRepository);
    }

    @Test
    void confirmReservationShouldExpirePendingReservationWhenPastExpirationWindow() {
        User customer = authenticateCustomer(4L, "customer@mail.com");
        Reservation reservation = buildReservation(
                70L,
                customer,
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.PENDING,
                List.of(buildSeat(5L, 3L))
        );
        reservation.setCreatedAt(LocalDateTime.now().minusMinutes(30));
        when(reservationExpirationProperties.getMinutes()).thenReturn(10L);
        when(reservationRepository.findById(70L)).thenReturn(Optional.of(reservation));
        when(reservationSeatRepository.existsByIdShowtimeIdAndSeatId(12L, 5L)).thenReturn(true);
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> reservationService.confirmReservation(70L)
        );

        assertEquals("Reservation has expired and cannot be confirmed", exception.getMessage());
        assertEquals(ReservationStatus.EXPIRED, reservation.getStatus());
        verify(reservationSeatRepository).deleteByIdShowtimeIdAndSeatId(12L, 5L);
        verify(reservationRepository).save(reservation);
    }

    @Test
    void cancelConfirmedReservationShouldReleaseItsSeats() {
        User customer = authenticateCustomer(4L, "customer@mail.com");
        Reservation reservation = buildReservation(
                70L,
                customer,
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.CONFIRMED,
                List.of(buildSeat(5L, 3L))
        );
        when(reservationRepository.findById(70L)).thenReturn(Optional.of(reservation));
        when(reservationSeatRepository.existsByIdShowtimeIdAndSeatId(12L, 5L)).thenReturn(true);
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        Reservation result = reservationService.cancelReservation(70L);

        assertEquals(ReservationStatus.CANCELLED, result.getStatus());
        assertTrue(result.getReservationSeats().isEmpty());
        verify(reservationSeatRepository).deleteByIdShowtimeIdAndSeatId(12L, 5L);
        verify(reservationRepository).save(reservation);
    }

    @Test
    void confirmReservationShouldDenyAnotherCustomer() {
        authenticateCustomer(4L, "customer@mail.com");
        User anotherCustomer = buildCustomer(8L, "another@mail.com");
        Reservation reservation = buildReservation(
                70L,
                anotherCustomer,
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.PENDING,
                List.of(buildSeat(5L, 3L))
        );
        when(reservationRepository.findById(70L)).thenReturn(Optional.of(reservation));

        AccessDeniedException exception = assertThrows(
                AccessDeniedException.class,
                () -> reservationService.confirmReservation(70L)
        );

        assertEquals("Customers can only access their own reservations", exception.getMessage());
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void cancelReservationShouldDenyAnotherCustomer() {
        authenticateCustomer(4L, "customer@mail.com");
        User anotherCustomer = buildCustomer(8L, "another@mail.com");
        Reservation reservation = buildReservation(
                70L,
                anotherCustomer,
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.CONFIRMED,
                List.of(buildSeat(5L, 3L))
        );
        when(reservationRepository.findById(70L)).thenReturn(Optional.of(reservation));

        AccessDeniedException exception = assertThrows(
                AccessDeniedException.class,
                () -> reservationService.cancelReservation(70L)
        );

        assertEquals("Customers can only access their own reservations", exception.getMessage());
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void shouldRejectInvalidReservationTransitionWithoutReleasingSeats() {
        User customer = authenticateCustomer(4L, "customer@mail.com");
        Reservation reservation = buildReservation(
                70L,
                customer,
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.CANCELLED,
                List.of(buildSeat(5L, 3L))
        );
        when(reservationRepository.findById(70L)).thenReturn(Optional.of(reservation));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> reservationService.confirmReservation(70L)
        );

        assertEquals("Invalid reservation transition: CANCELLED -> CONFIRMED", exception.getMessage());
        verify(reservationRepository, never()).save(any(Reservation.class));
        verifyNoInteractions(reservationSeatRepository);
    }

    @Test
    void updateReservationStatusShouldBlockManualExpiredTransition() {
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> reservationService.updateReservationStatus(70L, ReservationStatus.EXPIRED)
        );

        assertEquals("Reservations can only be expired by the expiration flow", exception.getMessage());
        verifyNoInteractions(reservationRepository, reservationSeatRepository);
    }

    @Test
    void expireReservationShouldExpireAndReleaseReservedSeats() {
        Reservation reservation = buildReservation(
                70L,
                buildCustomer(4L, "customer@mail.com"),
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.PENDING,
                List.of(buildSeat(5L, 3L))
        );
        when(reservationRepository.findById(70L)).thenReturn(Optional.of(reservation));
        when(reservationSeatRepository.existsByIdShowtimeIdAndSeatId(12L, 5L)).thenReturn(true);
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        Reservation result = reservationService.expireReservation(70L);

        assertEquals(ReservationStatus.EXPIRED, result.getStatus());
        assertTrue(result.getReservationSeats().isEmpty());
        verify(reservationSeatRepository).deleteByIdShowtimeIdAndSeatId(12L, 5L);
        verify(reservationRepository).save(reservation);
    }

    @Test
    void expirePendingReservationsBeforeShouldExpireReservationsOlderThanFixedCutoffWithoutSeats() {
        LocalDateTime cutoff = LocalDateTime.of(2026, 1, 1, 10, 0);
        Reservation reservation = buildReservation(
                70L,
                buildCustomer(4L, "customer@mail.com"),
                buildShowtime(12L, 3L, BigDecimal.TEN),
                ReservationStatus.PENDING,
                List.of()
        );
        reservation.setCreatedAt(cutoff.minusMinutes(1));
        when(reservationRepository.findByStatusAndCreatedAtBefore(ReservationStatus.PENDING, cutoff))
                .thenReturn(List.of(reservation));
        when(reservationRepository.findById(70L)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        reservationService.expirePendingReservationsBefore(cutoff);

        assertEquals(ReservationStatus.EXPIRED, reservation.getStatus());
        verify(reservationRepository).save(reservation);
        verifyNoInteractions(reservationSeatRepository);
    }

    private void stubReservationCreation(User customer, Showtime showtime, List<Long> seatIds, List<Seat> seats) {
        when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(showtimeRepository.findById(showtime.getId())).thenReturn(Optional.of(showtime));
        when(seatRepository.findAllById(new LinkedHashSet<>(seatIds))).thenReturn(seats);
    }

    private User authenticateCustomer(Long id, String email) {
        User customer = buildCustomer(id, email);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password", List.of())
        );
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(customer));
        return customer;
    }

    private User buildCustomer(Long id, String email) {
        User customer = new User();
        customer.setId(id);
        customer.setEmail(email);
        customer.setRole(UserRole.CUSTOMER);
        return customer;
    }

    private User authenticateAdmin(Long id, String email) {
        User admin = new User();
        admin.setId(id);
        admin.setEmail(email);
        admin.setRole(UserRole.ADMIN);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password", List.of())
        );
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(admin));
        return admin;
    }

    private Showtime buildShowtime(Long id, Long roomId, BigDecimal price) {
        Room room = new Room();
        room.setId(roomId);
        Showtime showtime = new Showtime();
        showtime.setId(id);
        showtime.setRoom(room);
        showtime.setPrice(price);
        return showtime;
    }

    private Seat buildSeat(Long id, Long roomId) {
        Room room = new Room();
        room.setId(roomId);
        Seat seat = new Seat();
        seat.setId(id);
        seat.setRoom(room);
        return seat;
    }

    private Reservation buildReservation(
            Long id,
            User customer,
            Showtime showtime,
            ReservationStatus status,
            List<Seat> seats
    ) {
        Reservation reservation = new Reservation();
        reservation.setId(id);
        reservation.setUser(customer);
        reservation.setShowtime(showtime);
        reservation.setStatus(status);
        reservation.setReservationSeats(new LinkedHashSet<>());
        for (Seat seat : seats) {
            ReservationSeat reservationSeat = new ReservationSeat();
            reservationSeat.setId(new ReservationSeatId(id, seat.getId(), showtime.getId()));
            reservationSeat.setReservation(reservation);
            reservationSeat.setSeat(seat);
            reservationSeat.setShowtime(showtime);
            reservation.getReservationSeats().add(reservationSeat);
        }
        return reservation;
    }
}
