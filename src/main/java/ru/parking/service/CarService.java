package ru.parking.service;

import ru.parking.model.Car;

import java.util.List;

public interface CarService {

    List<Car> findAll();

    Car findByPlateNumber(String plateNumber);

    /**
     *  Обновить или создать машину
     */
    Car saveOrUpdate(String plateNumber, String brand, Long ownerId);

}
