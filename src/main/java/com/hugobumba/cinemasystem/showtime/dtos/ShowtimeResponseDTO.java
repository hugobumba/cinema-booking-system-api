package com.hugobumba.cinemasystem.showtime.dtos;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
@Getter
@Setter
@NoArgsConstructor
public class ShowtimeResponseDTO {
    private Long id;
    private Long roomId;
    private Long movieId;
    private OffsetDateTime startTime;
    private BigDecimal price;
}
