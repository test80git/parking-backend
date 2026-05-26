package ru.parking.model;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ParkingSession {
    private Long id;
    private Long spotId;
    private Long carId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Double totalPrice;
    private Boolean isPaid;
    private Boolean isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private String spotNumber;
    private String carNumber;
    private String ownerName;

    private String carBrand;
    private String phone;
    private String status;  // free, booked, occupied
}