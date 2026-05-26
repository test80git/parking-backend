package ru.parking.dto;

import lombok.Data;
import ru.parking.model.Car;
import ru.parking.model.Owner;

import java.util.List;

@Data
public class OwnerRequest {
    private Owner owner;
    private List<Car> cars;
}