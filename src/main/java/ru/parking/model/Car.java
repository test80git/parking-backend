package ru.parking.model;

import lombok.Data;

@Data
public class Car {
    private Long id;
    private String plateNumber;
    private String brand;
    private Long ownerId;
    private Boolean isDeleted;
}
