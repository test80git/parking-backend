package ru.parking.model;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ParkingLot {
    private Long id;
    private String name;
    private Integer rowsCount;
    private Integer colsCount;
    private Double pricePerDay;
    private LocalDateTime createdAt;
    private Boolean isCurrent;
    private Boolean isDeleted;
}