package com.hugobumba.cinemasystem.reservation.dtos;

import com.hugobumba.cinemasystem.reservation.ReservationStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ReservationResponseDTO {
    private Long id;
    private Long userId;
    private Long showtimeId;
    private ReservationStatus status;
    private BigDecimal totalPrice;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private List<Long> seatIds;
}
