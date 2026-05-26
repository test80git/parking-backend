package ru.parking.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.parking.model.Car;
import ru.parking.repository.CarRepository;
import ru.parking.service.CarService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CarServiceImpl implements CarService {

    private final CarRepository carRepository;

    @Override
    public List<Car> findAll() {
        log.info("Start Find all cars");
        return carRepository.findAll();
    }

    @Override
    public Car findByPlateNumber(String plateNumber) {
        log.info("Start Find car by plate number");
        return carRepository.findByPlateNumber(plateNumber);
    }

    @Override
    public Car saveOrUpdate(String plateNumber, String brand, Long ownerId) {
        log.info("Start save or update car : {}", plateNumber);
        Car existing = carRepository.findByPlateNumber(plateNumber);

        if (existing != null) {
            // Обновляем существующую
            carRepository.update(plateNumber, brand, ownerId);
            existing.setBrand(brand);
            existing.setOwnerId(ownerId);
            return existing;
        } else {
            // Создаём новую
            return carRepository.insert(plateNumber, brand, ownerId);
        }
    }

    @Override
    public List<Car> findByOwnerId(Long ownerId) {
        return carRepository.findByOwnerId(ownerId);
    }

    @Override
    public void softDelete(Long id) {
        carRepository.softDelete(id);
    }

    @Override
    public void update(Car car) {
        carRepository.update(car);
    }

    @Override
    public Car insert(Car car) {
        return carRepository.insert(car);
    }

}
