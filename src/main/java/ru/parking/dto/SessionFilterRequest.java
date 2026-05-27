package ru.parking.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
public class SessionFilterRequest {
    private Long spotId;
    private String carNumber;
    private String ownerName;
    private Boolean isPaid;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startDateFrom;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startDateTo;

    private String sortField = "startTime";
    private String sortOrder = "desc";

    private int page = 1;
    private int size = 10;
}