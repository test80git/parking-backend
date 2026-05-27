package ru.parking.service;

import ru.parking.model.Car;

import java.util.List;

public interface CarService {

    List<Car> findAll();

    Car findById(Long id);

    /**
     * Обновить или создать машину
     */
    Car saveOrUpdate(String plateNumber, String brand, Long ownerId);

    List<Car> findByOwnerId(Long ownerId);

    void softDelete(Long id);

    void update(Car car);

    Car insert(Car car);

    List<Car> findByOwnerIds(List<Long> ownerIds);

}
