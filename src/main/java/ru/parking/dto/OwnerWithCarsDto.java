package ru.parking.dto;

import lombok.Data;
import ru.parking.model.Car;
import ru.parking.model.Owner;

import java.util.List;

@Data
public class OwnerWithCarsDto {
    private Owner owner;
    private List<Car> cars;
}