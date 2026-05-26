package ru.parking.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CreateSessionRequest {
    private Long spotId;
    private Long carId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Double totalPrice;
    private String carNumber;
    private String carBrand;
    private String ownerName;
    private String phone;
    private String status;
    private Boolean isPaid;
}
