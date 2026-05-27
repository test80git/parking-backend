package ru.parking.model;

import lombok.Data;

@Data
public class Spot {
    private Long id;
    private Long lotId;
    private String spotNumber;
    private String status; // free, booked, occupied
    private Boolean isDeleted;
}